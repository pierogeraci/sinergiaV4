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
import org.kie.server.api.model.definition.NodeDefinition;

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
        node.setPolicyId(new ObjectId());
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
    void sdk_manual_commands_keep_each_items_nodes_and_policy_after_default_change() {
        SinergiaWorkflowUseCase engine = mock(SinergiaWorkflowUseCase.class);
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        when(entities.findByNameLastVersion("owned", "tenant")).thenReturn(entity);
        SinergiaSDKService sdk = new SinergiaSDKService(engine, mock(MongoDbOutputPort.class),
                new ItemDocumentMapper(), mock(CommunicationOutputPort.class), mock(UserManagementInterface.class),
                mock(GroupServiceTXFacade.class), mock(RoleManagementInterface.class),
                mock(SinergiaApplicationRoleUseCase.class), mock(RuleUseCase.class), entities,
                mock(ProfileManagementInterface.class), mock(SinergiaPolicyUseCase.class),
                mock(ItemValidationUseCase.class), mock(ItemUseCase.class));
        assertThat(first.getProcess().getNodes().get(0).getPolicyId())
                .isNotEqualTo(second.getProcess().getNodes().get(0).getPolicyId());
        long taskId = 17L;
        for (SinergiaWorkflow version : List.of(first, second)) {
            ObjectId id = new ObjectId();
            Item item = manualItem(id, version.getProcess().getContainer(), "same-process", taskId);
            SinergiaNode node = version.getProcess().getNodes().get(0);
            NodeDefinition definition = new NodeDefinition();
            definition.setUniqueId(node.getUniqueId());
            when(engine.getNodeDefinitionsByTaskId("tenant", taskId)).thenReturn(definition);

            sdk.assignTask(item, "new-assignee", "tenant");
            sdk.sendSignal(item, "profile", "manual.continue", Map.of("result", "ok"));
            sdk.sendSignal(item, "profile", "manual.empty", Map.of());

            verify(engine).getNodeDefinitionsByTaskId("tenant", taskId);
            verify(engine).assignTask(eq(id), eq("ownedInstances"), eq(version.getProcess().getContainer()),
                    eq(taskId), same(node), eq("new-assignee"), eq("tenant"));
            verify(engine).sendSignal(eq(id), eq("tenant"), eq("ownedInstances"), eq("manual.continue"),
                    eq(Map.of("result", "ok")), same(version.getProcess().getNodes()), eq("profile"));
            verify(engine).sendSignal(eq(id), eq("tenant"), eq("ownedInstances"), eq("manual.empty"),
                    isNull(), same(version.getProcess().getNodes()), eq("profile"));
            verifyNoMoreInteractions(engine);
            clearInvocations(engine);
            taskId++;
        }
        // Even if KIE reports the V2 node, assigning a V1 item must not select it.
        NodeDefinition wrongNode = new NodeDefinition();
        wrongNode.setUniqueId("_v2_review");
        when(engine.getNodeDefinitionsByTaskId("tenant", 17L)).thenReturn(wrongNode);
        assertThatThrownBy(() -> sdk.assignTask(manualItem(itemId, "container-v1", "same-process", 17L),
                "profile", "tenant")).isInstanceOf(RuntimeException.class);
        verify(engine).getNodeDefinitionsByTaskId("tenant", 17L);
        verifyNoMoreInteractions(engine);
        clearInvocations(engine);

        for (String container : List.of("missing", "")) {
            assertManualCommandsDenied(sdk, manualItem(itemId, container, "same-process", 17L));
        }
        assertManualCommandsDenied(sdk, manualItem(itemId, "container-v1", "wrong-process", 17L));
        entity.setWorkflows(new ArrayList<>(List.of(second)));
        assertManualCommandsDenied(sdk, manualItem(itemId, "container-v1", "same-process", 17L));
        entity.getWorkflows().addAll(List.of(first, first));
        assertManualCommandsDenied(sdk, manualItem(itemId, "container-v1", "same-process", 17L));
        verifyNoInteractions(engine);
    }

    @Test
    void sdk_manual_commands_isolate_tenants_with_the_same_process_and_signal_names() {
        SinergiaWorkflowUseCase engine = mock(SinergiaWorkflowUseCase.class);
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        SinergiaEntity tenantAEntity = tenantEntity("_tenant_a_review");
        SinergiaEntity tenantBEntity = tenantEntity("_tenant_b_review");
        when(entities.findByNameLastVersion("owned", "tenant-a")).thenReturn(tenantAEntity);
        when(entities.findByNameLastVersion("owned", "tenant-b")).thenReturn(tenantBEntity);
        SinergiaSDKService sdk = new SinergiaSDKService(engine, mock(MongoDbOutputPort.class),
                new ItemDocumentMapper(), mock(CommunicationOutputPort.class), mock(UserManagementInterface.class),
                mock(GroupServiceTXFacade.class), mock(RoleManagementInterface.class),
                mock(SinergiaApplicationRoleUseCase.class), mock(RuleUseCase.class), entities,
                mock(ProfileManagementInterface.class), mock(SinergiaPolicyUseCase.class),
                mock(ItemValidationUseCase.class), mock(ItemUseCase.class));

        SinergiaNode tenantANode = tenantAEntity.getWorkflows().get(0).getProcess().getNodes().get(0);
        SinergiaNode tenantBNode = tenantBEntity.getWorkflows().get(0).getProcess().getNodes().get(0);
        assertThat(tenantANode.getUniqueId()).isNotEqualTo(tenantBNode.getUniqueId());
        assertThat(tenantANode.getPolicyId()).isNotEqualTo(tenantBNode.getPolicyId());

        for (String tenant : List.of("tenant-a", "tenant-b")) {
            boolean isTenantA = tenant.equals("tenant-a");
            SinergiaNode expectedNode = isTenantA ? tenantANode : tenantBNode;
            List<SinergiaNode> expectedNodes = (isTenantA ? tenantAEntity : tenantBEntity)
                    .getWorkflows().get(0).getProcess().getNodes();
            ObjectId id = new ObjectId();
            long taskId = 17L;
            Item item = manualItem(id, tenant, "shared-container", "same-process", taskId);
            NodeDefinition definition = new NodeDefinition();
            definition.setUniqueId(expectedNode.getUniqueId());
            when(engine.getNodeDefinitionsByTaskId(tenant, taskId)).thenReturn(definition);

            sdk.assignTask(item, "assignee-" + tenant, tenant);
            sdk.sendSignal(item, "profile-" + tenant, "manual.shared-signal", Map.of("tenant", tenant));

            verify(entities, times(2)).findByNameLastVersion("owned", tenant);
            verify(engine).getNodeDefinitionsByTaskId(tenant, taskId);
            verify(engine).assignTask(eq(id), eq(item.getCollectionName()), eq("shared-container"),
                    eq(taskId), same(expectedNode), eq("assignee-" + tenant), eq(tenant));
            verify(engine).sendSignal(eq(id), eq(tenant), eq(item.getCollectionName()),
                    eq("manual.shared-signal"), eq(Map.of("tenant", tenant)), same(expectedNodes),
                    eq("profile-" + tenant));
            verifyNoMoreInteractions(engine, entities);
            clearInvocations(engine, entities);
        }
    }

    private SinergiaEntity tenantEntity(String nodeId) {
        SinergiaEntity tenantEntity = new SinergiaEntity();
        tenantEntity.setEntityName("owned");
        tenantEntity.setWorkflows(new ArrayList<>(List.of(workflow("shared-container", nodeId))));
        return tenantEntity;
    }

    private Item manualItem(ObjectId id, String container, String process, long taskId) {
        return manualItem(id, "tenant", container, process, taskId);
    }

    private Item manualItem(ObjectId id, String tenant, String container, String process, long taskId) {
        ItemDTO dto = new ItemDTO();
        dto.setData(new LinkedHashMap<>(Map.of("entityName", "owned", "itemId", id.toHexString(),
                "workflow", List.of(Map.of("taskId", taskId, "instanceId", taskId + 100)))));
        Item item = new Item(dto);
        item.setContexVariable(tenant, container, process, Map.of());
        return item;
    }

    private void assertManualCommandsDenied(SinergiaSDKService sdk, Item item) {
        assertThatThrownBy(() -> sdk.assignTask(item, "profile", "tenant"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> sdk.sendSignal(item, "profile", "manual.continue", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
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
