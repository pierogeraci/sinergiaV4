package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.*;
import it.csa.sinergia.engine.application.service.GroupServiceTXFacade;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WorkflowVersionCoexistenceTest {
    private final ObjectId itemId = new ObjectId();
    private final SinergiaWorkflow first = workflow("container-v1", "_review");
    private final SinergiaWorkflow second = workflow("container-v2", "_v2_review");
    private final SinergiaEntity entity = new SinergiaEntity();

    WorkflowVersionCoexistenceTest() {
        entity.setEntityName("owned");
        entity.setWorkflows(new ArrayList<>(List.of(first, second)));
        entity.setDefaultWorkflowId(second.getId());
        first.setDataBindings(List.of(new SinergiaDataBinding("titolo", "titleV1")));
        second.setDataBindings(List.of(new SinergiaDataBinding("titolo", "titleV2")));
    }

    private static SinergiaWorkflow workflow(String container, String nodeId) {
        SinergiaNode node = new SinergiaNode();
        node.setUniqueId(nodeId);
        SinergiaProcess process = new SinergiaProcess();
        process.setContainer(container);
        process.setJbpmId("same-process");
        process.setNodes(List.of(node));
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(new ObjectId());
        workflow.setProcess(process);
        return workflow;
    }

    @Test
    void resolves_by_both_container_and_process_not_default_or_list_order() {
        assertThat(WorkflowVersionResolver.forInstance(entity, "container-v1", "same-process")).isSameAs(first);
        assertThat(WorkflowVersionResolver.forInstance(entity, "container-v2", "same-process")).isSameAs(second);
        for (String wrong : List.of("", "another-process")) {
            assertThatThrownBy(() -> WorkflowVersionResolver.forInstance(entity, "container-v1", wrong))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> WorkflowVersionResolver.forInstance(entity, "missing-container", "same-process"))
                .isInstanceOf(IllegalArgumentException.class);
        entity.getWorkflows().add(first);
        assertThatThrownBy(() -> WorkflowVersionResolver.forInstance(entity, "container-v1", "same-process"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void sdk_advances_each_instance_with_its_own_nodes_and_bindings_after_default_change() {
        SinergiaWorkflowUseCase engine = mock(SinergiaWorkflowUseCase.class);
        MongoDbOutputPort<ItemDocument> mongo = mock(MongoDbOutputPort.class);
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        when(entities.findByNameLastVersion("owned", "tenant")).thenReturn(entity);
        ItemDocument persisted = new ItemDocument();
        persisted.getData().put("titolo", "Owned title");
        when(mongo.findById(itemId, "tenant", "ownedInstances", ItemDocument.class)).thenReturn(Optional.of(persisted));
        SinergiaSDKService sdk = new SinergiaSDKService(engine, mongo, new ItemDocumentMapper(),
                mock(CommunicationOutputPort.class), mock(UserManagementInterface.class),
                mock(GroupServiceTXFacade.class), mock(RoleManagementInterface.class),
                mock(SinergiaApplicationRoleUseCase.class), mock(RuleUseCase.class), entities,
                mock(ProfileManagementInterface.class), mock(SinergiaPolicyUseCase.class),
                mock(ItemValidationUseCase.class), mock(ItemUseCase.class));
        for (SinergiaWorkflow version : List.of(first, second)) {
            ItemDTO dto = new ItemDTO();
            dto.setData(new LinkedHashMap<>(Map.of("entityName", "owned", "itemId", itemId.toHexString())));
            dto.getData().put("workflow", List.of(Map.of("taskId", 17L, "instanceId", 42L)));
            Item item = new Item(dto);
            item.setContexVariable("tenant", version.getProcess().getContainer(), "same-process", Map.of());

            sdk.signal(item, "profile", Map.of());

            verify(engine).signal(eq(itemId), eq("tenant"), eq("ownedInstances"),
                    eq(version.getProcess().getContainer()), eq("same-process"), eq(42L), eq(17L),
                    same(version.getProcess().getNodes()), eq("profile"), eq(Map.of()),
                    argThat(vars -> vars.containsKey(version == first ? "titleV1" : "titleV2")
                            && !vars.containsKey(version == first ? "titleV2" : "titleV1")));
        }
        entity.setWorkflows(new ArrayList<>(List.of(second)));
        ItemDTO dto = new ItemDTO();
        dto.setData(new LinkedHashMap<>(Map.of("entityName", "owned", "itemId", itemId.toHexString())));
        dto.getData().put("workflow", List.of(Map.of("taskId", 17L, "instanceId", 42L)));
        Item item = new Item(dto);
        item.setContexVariable("tenant", "container-v1", "same-process", Map.of());
        clearInvocations(engine);
        assertThatThrownBy(() -> sdk.signal(item, "profile", Map.of())).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(engine);
    }

    @Test
    @SuppressWarnings("unchecked")
    void read_reconciliation_uses_saved_instance_version_even_after_new_default() {
        SinergiaWorkflowUseCase engine = mock(SinergiaWorkflowUseCase.class);
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        MongoDbOutputPort<ItemDocument> mongo = mock(MongoDbOutputPort.class);
        ItemDocument persisted = new ItemDocument();
        persisted.setSinergiaEntityModelId(new ObjectId());
        TaskSummaryDocument summary = new TaskSummaryDocument();
        summary.setProcessInstanceId(42L);
        summary.setContainerId("container-v1");
        summary.setProcessId("same-process");
        persisted.setTaskSummary(summary);
        when(mongo.findById(itemId, "tenant", "ownedInstances", ItemDocument.class)).thenReturn(Optional.of(persisted));
        when(entities.getEntityNameById(persisted.getSinergiaEntityModelId(), "tenant")).thenReturn("owned");
        when(entities.findByNameLastVersion("owned", "tenant")).thenReturn(entity);
        ItemWorkflowReconciler reconciler = new ItemWorkflowReconciler(
                engine, entities, mock(WorkflowEngineOutputPort.class), mongo);

        reconciler.reconcileItem(itemId, "owned", "tenant");

        verify(engine).reconcile(itemId, "tenant", "ownedInstances", first.getProcess().getNodes(), null);
    }
}
