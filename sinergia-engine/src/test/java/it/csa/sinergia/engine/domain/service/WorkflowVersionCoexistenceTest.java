package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.*;
import it.csa.sinergia.engine.application.service.GroupServiceTXFacade;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.NodeDefinitionMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaNodeToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.TaskSummaryMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.instance.TaskSummary;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Future;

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

    @Test
    @SuppressWarnings("unchecked")
    void callback_recovers_on_a_later_delivery_after_correlation_variables_are_missing() {
        String tenant = "tenant-owner";
        String container = "container-owner";
        String collection = "sharedEntityInstances";
        Long processInstanceId = 73L;
        ObjectId entityId = new ObjectId();
        ItemDocument persisted = workflowItem(entityId, tenant, container, "same-process");
        persisted.getTaskSummary().setProcessInstanceId(processInstanceId);

        SinergiaWorkflowUseCase workflow = mock(SinergiaWorkflowUseCase.class);
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        MongoDbOutputPort<ItemDocument> itemMongo = mock(MongoDbOutputPort.class);
        WorkflowEngineOutputPort kie = mock(WorkflowEngineOutputPort.class);
        when(kie.getProcessVariables(processInstanceId, tenant))
                .thenReturn(null)
                .thenReturn(callbackVariables(itemId, tenant, collection));
        when(itemMongo.findById(itemId, tenant, collection, ItemDocument.class)).thenReturn(Optional.of(persisted));
        when(entities.getEntityNameById(entityId, tenant)).thenReturn("sharedEntity");
        when(entities.findByNameLastVersion("sharedEntity", tenant))
                .thenReturn(tenantWorkflowEntity(container, "_owner_review", new ObjectId()));
        when(workflow.reconcile(eq(itemId), eq(tenant), eq(collection), anyList(), isNull())).thenReturn(true);
        ItemWorkflowReconciler reconciler = new ItemWorkflowReconciler(workflow, entities, kie, itemMongo);

        assertThat(reconciler.reconcileFromEvent(tenant, container, processInstanceId)).isFalse();
        assertThat(reconciler.reconcileFromEvent(tenant, container, processInstanceId)).isTrue();

        verify(itemMongo, times(2)).findById(itemId, tenant, collection, ItemDocument.class);
        verify(workflow).reconcile(itemId, tenant, collection,
                entities.findByNameLastVersion("sharedEntity", tenant).getWorkflows().get(0).getProcess().getNodes(),
                null);
        verify(itemMongo, never()).findById(any(), eq("different-tenant"), anyString(), eq(ItemDocument.class));
    }

    @Test
    void callback_rejects_invalid_item_ids_without_looking_up_or_changing_an_item() {
        String tenant = "tenant-owner";
        Long processInstanceId = 74L;
        SinergiaWorkflowUseCase workflow = mock(SinergiaWorkflowUseCase.class);
        WorkflowEngineOutputPort kie = mock(WorkflowEngineOutputPort.class);
        MongoDbOutputPort<ItemDocument> itemMongo = mock(MongoDbOutputPort.class);
        when(kie.getProcessVariables(processInstanceId, tenant)).thenReturn(Map.of(
                WorkflowVariables.ITEM_ID, "not-an-object-id",
                WorkflowVariables.COLLECTION, "sharedEntityInstances",
                WorkflowVariables.TENANT_ID, tenant));
        ItemWorkflowReconciler reconciler = new ItemWorkflowReconciler(
                workflow, mock(SinergiaEntityUseCase.class), kie, itemMongo);

        assertThat(reconciler.reconcileFromEvent(tenant, "container-owner", processInstanceId)).isFalse();

        verifyNoInteractions(workflow, itemMongo);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void item_read_recovers_after_transient_callback_lookup_failure_using_only_the_owner_tenant() {
        String tenantA = "tenant-a";
        String tenantB = "tenant-b";
        String collection = "sharedEntityInstances";
        String processId = "same-process";
        String containerA = "container-a";
        Long processInstanceId = 75L;
        ObjectId sharedItemId = new ObjectId("507f1f77bcf86cd799439011");
        ObjectId entityIdA = new ObjectId();
        ObjectId entityIdB = new ObjectId();
        ItemDocument itemA = workflowItem(entityIdA, tenantA, containerA, processId);
        ItemDocument itemB = workflowItem(entityIdB, tenantB, "container-b", processId);
        itemA.getTaskSummary().setProcessInstanceId(processInstanceId);
        itemB.getTaskSummary().setProcessInstanceId(processInstanceId);

        SinergiaEntity entityA = tenantWorkflowEntity(containerA, "_tenant_a_review", new ObjectId());
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        when(entities.getEntityNameById(entityIdA, tenantA)).thenReturn("sharedEntity");
        when(entities.findByNameLastVersion("sharedEntity", tenantA)).thenReturn(entityA);

        MongoDbOutputPort<ItemDocument> itemMongo = mock(MongoDbOutputPort.class);
        when(itemMongo.findById(sharedItemId, tenantA, collection, ItemDocument.class)).thenReturn(Optional.of(itemA));
        when(itemMongo.findById(sharedItemId, tenantB, collection, ItemDocument.class)).thenReturn(Optional.of(itemB));
        MongoDbOutputPort<TaskSummaryDocument> taskMongo = mock(MongoDbOutputPort.class);

        WorkflowEngineOutputPort kie = mock(WorkflowEngineOutputPort.class);
        when(kie.getProcessVariables(processInstanceId, tenantA)).thenThrow(new IllegalStateException("temporary KIE lookup failure"));
        TaskSummary currentTask = activeTask(901L, containerA, processId, processInstanceId);
        when(kie.findActiveTasks(processInstanceId, tenantA)).thenReturn(List.of(currentTask));
        NodeDefinition definition = new NodeDefinition();
        definition.setUniqueId("_tenant_a_review");
        when(kie.findNodeDefinitionByTaskId(901L, tenantA)).thenReturn(Optional.of(definition));

        SinergiaWorkflowService workflowService = new SinergiaWorkflowService(
                kie, taskMongo, itemMongo, new NodeDefinitionMapper(), new TaskSummaryMapper(),
                new SinergiaNodeToDocumentMapper(), mock(BpmnProcessRepository.class));
        ItemWorkflowReconciler reconciler = new ItemWorkflowReconciler(workflowService, entities, kie, itemMongo);

        assertThatThrownBy(() -> reconciler.reconcileFromEvent(tenantA, containerA, processInstanceId))
                .isInstanceOf(IllegalStateException.class);
        reconciler.reconcileOnRead(sharedItemId, "sharedEntity", tenantA);

        verify(kie).findActiveTasks(processInstanceId, tenantA);
        verify(kie, never()).findActiveTasks(processInstanceId, tenantB);
        verify(itemMongo, atLeastOnce()).findById(sharedItemId, tenantA, collection, ItemDocument.class);
        verify(itemMongo, never()).replaceFieldValue(eq(sharedItemId), eq("taskSummary"), any(),
                isNull(), isNull(), eq(tenantB), eq(collection), anyString());
        ArgumentCaptor<TaskSummaryDocument> savedSummary = ArgumentCaptor.forClass(TaskSummaryDocument.class);
        verify(taskMongo).save(savedSummary.capture(), eq(tenantA), eq("TaskSummaryDocument"));
        assertThat(savedSummary.getValue().getTaskId()).isEqualTo(901L);
        assertThat(savedSummary.getValue().getTenantId()).isEqualTo(tenantA);
        verify(itemMongo).replaceFieldValue(eq(sharedItemId), eq("taskSummary"),
                argThat(value -> ((TaskSummaryDocument) value).getTaskId().equals(901L)
                        && tenantA.equals(((TaskSummaryDocument) value).getTenantId())),
                isNull(), isNull(), eq(tenantA), eq(collection), anyString());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void reconciliation_keeps_same_item_id_and_shared_process_names_inside_each_tenant() {
        String tenantA = "tenant-a";
        String tenantB = "tenant-b";
        String collection = "sharedEntityInstances";
        String processId = "same-process";
        ObjectId sharedItemId = new ObjectId("507f1f77bcf86cd799439011");
        ObjectId entityIdA = new ObjectId();
        ObjectId entityIdB = new ObjectId();
        ObjectId policyA = new ObjectId();
        ObjectId policyB = new ObjectId();
        SinergiaEntity entityA = tenantWorkflowEntity("container-a", "_tenant_a_review", policyA);
        SinergiaEntity entityB = tenantWorkflowEntity("container-b", "_tenant_b_review", policyB);
        ItemDocument itemA = workflowItem(entityIdA, tenantA, "container-a", processId);
        ItemDocument itemB = workflowItem(entityIdB, tenantB, "container-b", processId);

        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        when(entities.getEntityNameById(entityIdA, tenantA)).thenReturn("sharedEntity");
        when(entities.getEntityNameById(entityIdB, tenantB)).thenReturn("sharedEntity");
        when(entities.findByNameLastVersion("sharedEntity", tenantA)).thenReturn(entityA);
        when(entities.findByNameLastVersion("sharedEntity", tenantB)).thenReturn(entityB);

        MongoDbOutputPort<ItemDocument> itemMongo = mock(MongoDbOutputPort.class);
        when(itemMongo.findById(sharedItemId, tenantA, collection, ItemDocument.class)).thenReturn(Optional.of(itemA));
        when(itemMongo.findById(sharedItemId, tenantB, collection, ItemDocument.class)).thenReturn(Optional.of(itemB));
        MongoDbOutputPort<TaskSummaryDocument> taskMongo = mock(MongoDbOutputPort.class);

        WorkflowEngineOutputPort kie = mock(WorkflowEngineOutputPort.class);
        TaskSummary taskA = activeTask(101L, "container-a", processId, 42L);
        TaskSummary taskB = activeTask(202L, "container-b", processId, 42L);
        when(kie.findActiveTasks(42L, tenantA)).thenReturn(List.of(taskA));
        when(kie.findActiveTasks(42L, tenantB)).thenReturn(List.of(taskB));
        NodeDefinition definitionA = new NodeDefinition();
        definitionA.setUniqueId("_tenant_a_review");
        NodeDefinition definitionB = new NodeDefinition();
        definitionB.setUniqueId("_tenant_b_review");
        when(kie.findNodeDefinitionByTaskId(101L, tenantA)).thenReturn(Optional.of(definitionA));
        when(kie.findNodeDefinitionByTaskId(202L, tenantB)).thenReturn(Optional.of(definitionB));

        SinergiaWorkflowService workflowService = new SinergiaWorkflowService(
                kie, taskMongo, itemMongo, new NodeDefinitionMapper(), new TaskSummaryMapper(),
                new SinergiaNodeToDocumentMapper(), mock(BpmnProcessRepository.class));
        ItemWorkflowReconciler reconciler = new ItemWorkflowReconciler(
                workflowService, entities, kie, itemMongo);

        assertThat(reconciler.reconcileItem(sharedItemId, "sharedEntity", tenantA)).isTrue();
        assertThat(reconciler.reconcileItem(sharedItemId, "sharedEntity", tenantB)).isTrue();

        verify(itemMongo, times(2)).findById(sharedItemId, tenantA, collection, ItemDocument.class);
        verify(itemMongo, times(2)).findById(sharedItemId, tenantB, collection, ItemDocument.class);
        verify(entities).findByNameLastVersion("sharedEntity", tenantA);
        verify(entities).findByNameLastVersion("sharedEntity", tenantB);
        verify(kie).findActiveTasks(42L, tenantA);
        verify(kie).findActiveTasks(42L, tenantB);
        verify(kie).findNodeDefinitionByTaskId(101L, tenantA);
        verify(kie).findNodeDefinitionByTaskId(202L, tenantB);
        verify(kie).isProcessInstanceCompleted("container-a", 42L, tenantA);
        verify(kie).isProcessInstanceAborted("container-a", 42L, tenantA);
        verify(kie).isProcessInstanceCompleted("container-b", 42L, tenantB);
        verify(kie).isProcessInstanceAborted("container-b", 42L, tenantB);

        ArgumentCaptor<TaskSummaryDocument> savedSummaries = ArgumentCaptor.forClass(TaskSummaryDocument.class);
        ArgumentCaptor<String> summaryDatabases = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> summaryCollections = ArgumentCaptor.forClass(String.class);
        verify(taskMongo, times(2)).save(savedSummaries.capture(), summaryDatabases.capture(), summaryCollections.capture());
        assertThat(summaryDatabases.getAllValues()).containsExactly(tenantA, tenantB);
        assertThat(summaryCollections.getAllValues()).containsOnly("TaskSummaryDocument");
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getTenantId)
                .containsExactly(tenantA, tenantB);
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getContainerId)
                .containsExactly("container-a", "container-b");
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getProcessId)
                .containsOnly(processId);
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getZoonWorkflowNode)
                .extracting(SinergiaNodeDocument::getUniqueId)
                .containsExactly("_tenant_a_review", "_tenant_b_review");
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getZoonWorkflowNode)
                .extracting(SinergiaNodeDocument::getPolicyId)
                .containsExactly(policyA, policyB);

        verify(itemMongo).replaceFieldValue(sharedItemId, "taskSummary",
                savedSummaries.getAllValues().get(0), null, null, tenantA, collection, "owner-tenant-a");
        verify(itemMongo).replaceFieldValue(sharedItemId, "taskSummary",
                savedSummaries.getAllValues().get(1), null, null, tenantB, collection, "owner-tenant-b");
    }

    @Test
    void reconciliation_locks_are_isolated_between_tenants_with_the_same_instance_id() throws Exception {
        String tenantA = "tenant-a";
        String tenantB = "tenant-b";
        String collection = "sharedEntityInstances";
        ObjectId sharedItemId = new ObjectId("507f1f77bcf86cd799439011");
        MongoDbOutputPort<TaskSummaryDocument> taskMongo = mock(MongoDbOutputPort.class);
        MongoDbOutputPort<ItemDocument> itemMongo = mock(MongoDbOutputPort.class);
        ItemDocument itemA = workflowItem(new ObjectId(), tenantA, "container-a", "same-process");
        ItemDocument itemB = workflowItem(new ObjectId(), tenantB, "container-b", "same-process");
        when(itemMongo.findById(sharedItemId, tenantA, collection, ItemDocument.class)).thenReturn(Optional.of(itemA));
        when(itemMongo.findById(sharedItemId, tenantB, collection, ItemDocument.class)).thenReturn(Optional.of(itemB));

        CountDownLatch tenantAEnteredReconciliation = new CountDownLatch(1);
        CountDownLatch tenantBEnteredReconciliation = new CountDownLatch(1);
        CountDownLatch releaseTenantA = new CountDownLatch(1);
        WorkflowEngineOutputPort kie = mock(WorkflowEngineOutputPort.class);
        when(kie.isProcessInstanceCompleted(anyString(), eq(42L), anyString())).thenAnswer(invocation -> {
            String tenantId = invocation.getArgument(2);
            if (tenantA.equals(tenantId)) {
                tenantAEnteredReconciliation.countDown();
                if (!releaseTenantA.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting to release tenant A reconciliation");
                }
            } else if (tenantB.equals(tenantId)) {
                tenantBEnteredReconciliation.countDown();
            }
            return false;
        });

        SinergiaWorkflowService service = new SinergiaWorkflowService(
                kie, taskMongo, itemMongo, new NodeDefinitionMapper(), new TaskSummaryMapper(),
                new SinergiaNodeToDocumentMapper(), mock(BpmnProcessRepository.class));
        var executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> reconciliationA = executor.submit(
                    () -> service.reconcile(sharedItemId, tenantA, collection, List.of(), null));
            assertThat(tenantAEnteredReconciliation.await(5, TimeUnit.SECONDS)).isTrue();

            Future<Boolean> reconciliationB = executor.submit(
                    () -> service.reconcile(sharedItemId, tenantB, collection, List.of(), null));
            assertThat(tenantBEnteredReconciliation.await(2, TimeUnit.SECONDS))
                    .as("tenant B should enter reconciliation while tenant A is still holding its lock")
                    .isTrue();
            releaseTenantA.countDown();

            assertThat(reconciliationA.get(5, TimeUnit.SECONDS)).isFalse();
            assertThat(reconciliationB.get(5, TimeUnit.SECONDS)).isFalse();
        } finally {
            releaseTenantA.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void reconciliation_closes_each_tenant_with_its_own_end_policy_and_persists_local_outcome() {
        String tenantA = "tenant-a";
        String tenantB = "tenant-b";
        String collection = "sharedEntityInstances";
        String processId = "same-process";
        Long processInstanceId = 42L;
        ObjectId sharedItemId = new ObjectId("507f1f77bcf86cd799439011");
        ObjectId entityIdA = new ObjectId();
        ObjectId entityIdB = new ObjectId();
        ObjectId endPolicyA = new ObjectId();
        ObjectId endPolicyB = new ObjectId();
        SinergiaEntity entityA = terminalTenantEntity("container-a", "_tenant_a_end", endPolicyA);
        SinergiaEntity entityB = terminalTenantEntity("container-b", "_tenant_b_end", endPolicyB);
        ItemDocument itemA = workflowItem(entityIdA, tenantA, "container-a", processId);
        ItemDocument itemB = workflowItem(entityIdB, tenantB, "container-b", processId);

        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        when(entities.getEntityNameById(entityIdA, tenantA)).thenReturn("sharedEntity");
        when(entities.getEntityNameById(entityIdB, tenantB)).thenReturn("sharedEntity");
        when(entities.findByNameLastVersion("sharedEntity", tenantA)).thenReturn(entityA);
        when(entities.findByNameLastVersion("sharedEntity", tenantB)).thenReturn(entityB);

        MongoDbOutputPort<ItemDocument> itemMongo = mock(MongoDbOutputPort.class);
        when(itemMongo.findById(sharedItemId, tenantA, collection, ItemDocument.class)).thenReturn(Optional.of(itemA));
        when(itemMongo.findById(sharedItemId, tenantB, collection, ItemDocument.class)).thenReturn(Optional.of(itemB));
        MongoDbOutputPort<TaskSummaryDocument> taskMongo = mock(MongoDbOutputPort.class);

        WorkflowEngineOutputPort kie = mock(WorkflowEngineOutputPort.class);
        when(kie.isProcessInstanceCompleted("container-a", processInstanceId, tenantA)).thenReturn(true);
        when(kie.isProcessInstanceAborted("container-a", processInstanceId, tenantA)).thenReturn(false);
        when(kie.isProcessInstanceCompleted("container-b", processInstanceId, tenantB)).thenReturn(false);
        when(kie.isProcessInstanceAborted("container-b", processInstanceId, tenantB)).thenReturn(true);
        org.kie.server.api.model.instance.NodeInstance reachedEnd = mock(
                org.kie.server.api.model.instance.NodeInstance.class);
        when(reachedEnd.getName()).thenReturn("Tenant A End");
        when(kie.findCompletedEndNodeInstance(processInstanceId, tenantA)).thenReturn(Optional.of(reachedEnd));
        when(kie.findCompletedEndNodeInstance(processInstanceId, tenantB)).thenReturn(Optional.empty());
        NodeDefinition endDefinitionA = new NodeDefinition();
        endDefinitionA.setUniqueId("_tenant_a_end");
        endDefinitionA.setName("Tenant A End");
        when(kie.findCompletedEndNodeDefinition("container-a", processInstanceId, tenantA))
                .thenReturn(Optional.of(endDefinitionA));

        SinergiaWorkflowService workflowService = new SinergiaWorkflowService(
                kie, taskMongo, itemMongo, new NodeDefinitionMapper(), new TaskSummaryMapper(),
                new SinergiaNodeToDocumentMapper(), mock(BpmnProcessRepository.class));
        ItemWorkflowReconciler reconciler = new ItemWorkflowReconciler(workflowService, entities, kie, itemMongo);

        assertThat(reconciler.reconcileItem(sharedItemId, "sharedEntity", tenantA)).isTrue();
        assertThat(reconciler.reconcileItem(sharedItemId, "sharedEntity", tenantB)).isTrue();

        verify(kie).isProcessInstanceCompleted("container-a", processInstanceId, tenantA);
        verify(kie).isProcessInstanceAborted("container-a", processInstanceId, tenantA);
        verify(kie).isProcessInstanceCompleted("container-b", processInstanceId, tenantB);
        verify(kie).isProcessInstanceAborted("container-b", processInstanceId, tenantB);
        verify(kie).findCompletedEndNodeInstance(processInstanceId, tenantA);
        verify(kie).findCompletedEndNodeInstance(processInstanceId, tenantB);
        verify(kie).findCompletedEndNodeDefinition("container-a", processInstanceId, tenantA);
        verify(kie, never()).findCompletedEndNodeDefinition(anyString(), anyLong(), eq(tenantB));

        ArgumentCaptor<TaskSummaryDocument> savedSummaries = ArgumentCaptor.forClass(TaskSummaryDocument.class);
        ArgumentCaptor<String> summaryDatabases = ArgumentCaptor.forClass(String.class);
        verify(taskMongo, times(2)).save(savedSummaries.capture(), summaryDatabases.capture(), eq("TaskSummaryDocument"));
        assertThat(summaryDatabases.getAllValues()).containsExactly(tenantA, tenantB);
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getTenantId)
                .containsExactly(tenantA, tenantB);
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getStatus)
                .containsExactly("Completed", "Aborted");
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getName)
                .containsExactly("Tenant A End", "Process Aborted");
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getZoonWorkflowNode)
                .extracting(SinergiaNodeDocument::getPolicyId)
                .containsExactly(endPolicyA, endPolicyB);
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getZoonWorkflowNode)
                .extracting(SinergiaNodeDocument::getUniqueId)
                .containsExactly("_tenant_a_end", null);

        ArgumentCaptor<String> updatedFields = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object> updatedValues = ArgumentCaptor.forClass(Object.class);
        ArgumentCaptor<String> itemDatabases = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> actors = ArgumentCaptor.forClass(String.class);
        verify(itemMongo, times(4)).replaceFieldValue(eq(sharedItemId), updatedFields.capture(),
                updatedValues.capture(), isNull(), isNull(), itemDatabases.capture(), eq(collection), actors.capture());
        assertThat(updatedFields.getAllValues()).containsExactly(
                "taskSummary", "data.workflowOutcome", "taskSummary", "data.workflowOutcome");
        assertThat(itemDatabases.getAllValues()).containsExactly(tenantA, tenantA, tenantB, tenantB);
        assertThat(actors.getAllValues()).containsExactly(
                "owner-tenant-a", "owner-tenant-a", "owner-tenant-b", "owner-tenant-b");
        assertThat(updatedValues.getAllValues().get(1)).isEqualTo("Tenant A End");
        assertThat(updatedValues.getAllValues().get(3)).isEqualTo("Aborted");
    }

    private record ClosureFixture(SinergiaWorkflowService service, WorkflowEngineOutputPort kie,
                                  MongoDbOutputPort<TaskSummaryDocument> taskMongo, ItemDocument item) {}

    @SuppressWarnings("unchecked")
    private ClosureFixture closureFixture(String tenant, String collection, boolean completed) {
        ItemDocument item = workflowItem(new ObjectId(), tenant, "master.wfGatewayTest_1.0.7", "wfGatewayTest");
        MongoDbOutputPort<ItemDocument> itemMongo = mock(MongoDbOutputPort.class);
        when(itemMongo.findById(itemId, tenant, collection, ItemDocument.class)).thenReturn(Optional.of(item));
        MongoDbOutputPort<TaskSummaryDocument> taskMongo = mock(MongoDbOutputPort.class);
        WorkflowEngineOutputPort kie = mock(WorkflowEngineOutputPort.class);
        when(kie.isProcessInstanceCompleted("master.wfGatewayTest_1.0.7", 42L, tenant)).thenReturn(completed);
        when(kie.isProcessInstanceAborted("master.wfGatewayTest_1.0.7", 42L, tenant)).thenReturn(!completed);
        SinergiaWorkflowService service = new SinergiaWorkflowService(
                kie, taskMongo, itemMongo, new NodeDefinitionMapper(), new TaskSummaryMapper(),
                new SinergiaNodeToDocumentMapper(), mock(BpmnProcessRepository.class));
        org.springframework.test.util.ReflectionTestUtils.setField(service, "endNodeLookupRetryDelaysMs", new long[]{1L, 1L});
        return new ClosureFixture(service, kie, taskMongo, item);
    }

    private static List<SinergiaNode> gatewayNodes(ObjectId approvedPolicy, ObjectId rejectedPolicy) {
        SinergiaNode start = new SinergiaNode();
        start.setUniqueId("_start");
        start.setType("StartNode");
        start.setPolicyId(new ObjectId());
        SinergiaNode approved = new SinergiaNode();
        approved.setUniqueId("_end_ok");
        approved.setType("EndNode");
        approved.setPolicyId(approvedPolicy);
        approved.setPolicyName(approvedPolicy == null ? null : "policy-ok");
        SinergiaNode rejected = new SinergiaNode();
        rejected.setUniqueId("_end_ko");
        rejected.setType("EndNode");
        rejected.setPolicyId(rejectedPolicy);
        rejected.setPolicyName(rejectedPolicy == null ? null : "policy-ko");
        return List.of(start, approved, rejected);
    }

    private static TaskSummaryDocument savedCard(ClosureFixture f, String tenant) {
        ArgumentCaptor<TaskSummaryDocument> saved = ArgumentCaptor.forClass(TaskSummaryDocument.class);
        verify(f.taskMongo()).save(saved.capture(), eq(tenant), eq("TaskSummaryDocument"));
        return saved.getValue();
    }

    @Test
    void new_closure_waits_for_delayed_end_history_and_uses_history_uniqueId_when_definition_is_missing() {
        String tenant = "tenant-a";
        String collection = "projectInstances";
        ObjectId approved = new ObjectId();
        ObjectId rejected = new ObjectId();
        ClosureFixture f = closureFixture(tenant, collection, true);
        org.kie.server.api.model.instance.NodeInstance end = org.kie.server.api.model.instance.NodeInstance.builder()
                .nodeId("_end_ko").name("Respinto").nodeType("EndNode").build();
        when(f.kie().findCompletedEndNodeInstance(42L, tenant))
                .thenReturn(Optional.empty(), Optional.empty(), Optional.of(end));
        when(f.kie().findCompletedEndNodeDefinition("master.wfGatewayTest_1.0.7", 42L, tenant)).thenReturn(Optional.empty());

        assertThat(f.service().reconcile(itemId, tenant, collection, gatewayNodes(approved, rejected), null)).isTrue();

        verify(f.kie(), times(3)).findCompletedEndNodeInstance(42L, tenant);
        TaskSummaryDocument card = savedCard(f, tenant);
        assertThat(TaskSummaryDocument.isEndCard(card)).isTrue();
        assertThat(card.getName()).isEqualTo("Respinto");
        assertThat(card.getZoonWorkflowNode().getUniqueId()).isEqualTo("_end_ko");
        assertThat(card.getZoonWorkflowNode().getPolicyId()).isEqualTo(rejected);
        assertThat(card.getZoonWorkflowNode().getPolicyName()).isEqualTo("policy-ko");
    }

    @Test
    void new_closure_without_end_history_after_retries_is_denied_and_does_not_borrow_other_policies() {
        String tenant = "tenant-a";
        String collection = "projectInstances";
        ClosureFixture f = closureFixture(tenant, collection, true);
        when(f.kie().findCompletedEndNodeInstance(42L, tenant)).thenReturn(Optional.empty());

        assertThat(f.service().reconcile(itemId, tenant, collection, gatewayNodes(new ObjectId(), new ObjectId()), null)).isTrue();

        verify(f.kie(), times(3)).findCompletedEndNodeInstance(42L, tenant);
        verify(f.kie(), never()).findCompletedEndNodeDefinition(anyString(), anyLong(), anyString());
        TaskSummaryDocument card = savedCard(f, tenant);
        assertThat(card.getStatus()).isEqualTo("Completed");
        assertThat(card.getZoonWorkflowNode().getPolicyId()).isNull();
        assertThat(card.getZoonWorkflowNode().getUniqueId()).isNull();
    }

    @Test
    void reached_end_configured_without_policy_stays_denied() {
        String tenant = "tenant-a";
        String collection = "projectInstances";
        ClosureFixture f = closureFixture(tenant, collection, true);
        org.kie.server.api.model.instance.NodeInstance end = org.kie.server.api.model.instance.NodeInstance.builder()
                .nodeId("_end_ok").name("Approvato").nodeType("EndNode").build();
        when(f.kie().findCompletedEndNodeInstance(42L, tenant)).thenReturn(Optional.of(end));
        when(f.kie().findCompletedEndNodeDefinition("master.wfGatewayTest_1.0.7", 42L, tenant))
                .thenReturn(Optional.of(NodeDefinition.builder().id(3L).uniqueId("_end_ok").name("Approvato").type("EndNode").build()));

        f.service().reconcile(itemId, tenant, collection, gatewayNodes(null, new ObjectId()), null);

        verify(f.kie(), times(1)).findCompletedEndNodeInstance(42L, tenant);
        TaskSummaryDocument card = savedCard(f, tenant);
        assertThat(card.getZoonWorkflowNode().getUniqueId()).isEqualTo("_end_ok");
        assertThat(card.getZoonWorkflowNode().getJbpmId()).isEqualTo(3);
        assertThat(card.getZoonWorkflowNode().getPolicyId()).isNull();
    }

    @Test
    void aborted_closure_does_not_wait_for_end_history() {
        String tenant = "tenant-a";
        String collection = "projectInstances";
        ObjectId shared = new ObjectId();
        ClosureFixture f = closureFixture(tenant, collection, false);
        when(f.kie().findCompletedEndNodeInstance(42L, tenant)).thenReturn(Optional.empty());

        f.service().reconcile(itemId, tenant, collection, gatewayNodes(shared, shared), null);

        verify(f.kie(), times(1)).findCompletedEndNodeInstance(42L, tenant);
        TaskSummaryDocument card = savedCard(f, tenant);
        assertThat(card.getStatus()).isEqualTo("Aborted");
        assertThat(card.getZoonWorkflowNode().getPolicyId()).isEqualTo(shared);
    }

    @Test
    void existing_end_card_without_policy_is_never_reprocessed() {
        String tenant = "tenant-a";
        String collection = "projectInstances";
        ClosureFixture f = closureFixture(tenant, collection, true);
        f.item().getTaskSummary().asEndCard(f.item().getTaskSummary(), "Completed", null, null, "owner", null);

        assertThat(f.service().reconcile(itemId, tenant, collection, gatewayNodes(new ObjectId(), new ObjectId()), null)).isFalse();

        verifyNoInteractions(f.kie(), f.taskMongo());
        assertThat(f.item().getTaskSummary().getZoonWorkflowNode().getPolicyId()).isNull();
    }

    private static SinergiaEntity terminalTenantEntity(String container, String endNodeId, ObjectId endPolicy) {
        SinergiaNode task = new SinergiaNode();
        task.setUniqueId("_review");
        task.setType("HumanTaskNode");
        task.setPolicyId(new ObjectId());
        SinergiaNode end = new SinergiaNode();
        end.setUniqueId(endNodeId);
        end.setType("EndNode");
        end.setPolicyId(endPolicy);
        end.setPolicyName("policy-" + endNodeId);
        SinergiaProcess process = new SinergiaProcess();
        process.setContainer(container);
        process.setJbpmId("same-process");
        process.setNodes(List.of(task, end));
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(new ObjectId());
        workflow.setProcess(process);
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName("sharedEntity");
        entity.setWorkflows(new ArrayList<>(List.of(workflow)));
        return entity;
    }

    private static SinergiaEntity tenantWorkflowEntity(String container, String nodeId, ObjectId policyId) {
        SinergiaNode node = new SinergiaNode();
        node.setUniqueId(nodeId);
        node.setLabel(new Multilingual(nodeId, nodeId));
        node.setPolicyId(policyId);
        SinergiaProcess process = new SinergiaProcess();
        process.setContainer(container);
        process.setJbpmId("same-process");
        process.setNodes(List.of(node));
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(new ObjectId());
        workflow.setProcess(process);
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName("sharedEntity");
        entity.setWorkflows(new ArrayList<>(List.of(workflow)));
        return entity;
    }

    private static ItemDocument workflowItem(ObjectId entityId, String tenant, String container, String processId) {
        ItemDocument item = new ItemDocument();
        item.setSinergiaEntityModelId(entityId);
        TaskSummaryDocument summary = new TaskSummaryDocument();
        summary.setId(new ObjectId());
        summary.setTenantId(tenant);
        summary.setTaskId(1L);
        summary.setProcessInstanceId(42L);
        summary.setContainerId(container);
        summary.setProcessId(processId);
        summary.setActualOwner("owner-" + tenant);
        item.setTaskSummary(summary);
        return item;
    }

    private static TaskSummary activeTask(Long taskId, String container, String processId, Long instanceId) {
        TaskSummary task = mock(TaskSummary.class);
        when(task.getId()).thenReturn(taskId);
        when(task.getContainerId()).thenReturn(container);
        when(task.getProcessId()).thenReturn(processId);
        when(task.getProcessInstanceId()).thenReturn(instanceId);
        when(task.getName()).thenReturn("Review");
        when(task.getSubject()).thenReturn("Review");
        when(task.getStatus()).thenReturn("Ready");
        when(task.getActualOwner()).thenReturn("owner-" + (container.endsWith("a") ? "tenant-a" : "tenant-b"));
        return task;
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void simultaneous_callbacks_with_colliding_ids_keep_each_tenant_item_and_policy_isolated() throws Exception {
        String tenantA = "tenant-a";
        String tenantB = "tenant-b";
        String collection = "sharedEntityInstances";
        String processId = "same-process";
        String container = "shared-container";
        Long processInstanceId = 42L;
        Long taskId = 18L;
        ObjectId sharedItemId = new ObjectId("507f1f77bcf86cd799439011");
        ObjectId entityIdA = new ObjectId();
        ObjectId entityIdB = new ObjectId();
        ObjectId policyA = new ObjectId();
        ObjectId policyB = new ObjectId();
        SinergiaEntity entityA = tenantWorkflowEntity(container, "_tenant_a_review", policyA);
        SinergiaEntity entityB = tenantWorkflowEntity(container, "_tenant_b_review", policyB);
        ItemDocument itemA = workflowItem(entityIdA, tenantA, container, processId);
        ItemDocument itemB = workflowItem(entityIdB, tenantB, container, processId);

        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        when(entities.getEntityNameById(entityIdA, tenantA)).thenReturn("sharedEntity");
        when(entities.getEntityNameById(entityIdB, tenantB)).thenReturn("sharedEntity");
        when(entities.findByNameLastVersion("sharedEntity", tenantA)).thenReturn(entityA);
        when(entities.findByNameLastVersion("sharedEntity", tenantB)).thenReturn(entityB);

        MongoDbOutputPort<ItemDocument> itemMongo = mock(MongoDbOutputPort.class);
        when(itemMongo.findById(sharedItemId, tenantA, collection, ItemDocument.class)).thenReturn(Optional.of(itemA));
        when(itemMongo.findById(sharedItemId, tenantB, collection, ItemDocument.class)).thenReturn(Optional.of(itemB));
        MongoDbOutputPort<TaskSummaryDocument> taskMongo = mock(MongoDbOutputPort.class);

        WorkflowEngineOutputPort kie = mock(WorkflowEngineOutputPort.class);
        when(kie.getProcessVariables(processInstanceId, tenantA)).thenReturn(callbackVariables(sharedItemId, tenantA, collection));
        when(kie.getProcessVariables(processInstanceId, tenantB)).thenReturn(callbackVariables(sharedItemId, tenantB, collection));
        TaskSummary taskA = activeTask(taskId, container, processId, processInstanceId);
        TaskSummary taskB = activeTask(taskId, container, processId, processInstanceId);
        when(kie.findActiveTasks(processInstanceId, tenantA)).thenReturn(List.of(taskA));
        when(kie.findActiveTasks(processInstanceId, tenantB)).thenReturn(List.of(taskB));
        NodeDefinition definitionA = new NodeDefinition();
        definitionA.setUniqueId("_tenant_a_review");
        NodeDefinition definitionB = new NodeDefinition();
        definitionB.setUniqueId("_tenant_b_review");
        when(kie.findNodeDefinitionByTaskId(taskId, tenantA)).thenReturn(Optional.of(definitionA));
        when(kie.findNodeDefinitionByTaskId(taskId, tenantB)).thenReturn(Optional.of(definitionB));

        SinergiaWorkflowService workflowService = new SinergiaWorkflowService(
                kie, taskMongo, itemMongo, new NodeDefinitionMapper(), new TaskSummaryMapper(),
                new SinergiaNodeToDocumentMapper(), mock(BpmnProcessRepository.class));
        ItemWorkflowReconciler reconciler = new ItemWorkflowReconciler(workflowService, entities, kie, itemMongo);

        var executor = Executors.newFixedThreadPool(2);
        try {
            var callbackA = executor.submit(() -> reconciler.reconcileFromEvent(tenantA, container, processInstanceId));
            var callbackB = executor.submit(() -> reconciler.reconcileFromEvent(tenantB, container, processInstanceId));
            assertThat(callbackA.get(10, TimeUnit.SECONDS)).isTrue();
            assertThat(callbackB.get(10, TimeUnit.SECONDS)).isTrue();
        } finally {
            executor.shutdownNow();
        }

        when(kie.getProcessVariables(processInstanceId, tenantA))
                .thenReturn(callbackVariables(sharedItemId, tenantB, collection));
        assertThat(reconciler.reconcileFromEvent(tenantA, container, processInstanceId)).isFalse();
        when(kie.getProcessVariables(processInstanceId, tenantA)).thenReturn(Map.of(
                WorkflowVariables.ITEM_ID, sharedItemId.toHexString(),
                WorkflowVariables.COLLECTION, collection));
        assertThat(reconciler.reconcileFromEvent(tenantA, container, processInstanceId)).isFalse();

        verify(itemMongo, times(3)).findById(sharedItemId, tenantA, collection, ItemDocument.class);
        verify(itemMongo, times(3)).findById(sharedItemId, tenantB, collection, ItemDocument.class);
        verify(entities).findByNameLastVersion("sharedEntity", tenantA);
        verify(entities).findByNameLastVersion("sharedEntity", tenantB);
        verify(kie, times(3)).getProcessVariables(processInstanceId, tenantA);
        verify(kie).getProcessVariables(processInstanceId, tenantB);
        verify(kie).findActiveTasks(processInstanceId, tenantA);
        verify(kie).findActiveTasks(processInstanceId, tenantB);
        verify(kie).findNodeDefinitionByTaskId(taskId, tenantA);
        verify(kie).findNodeDefinitionByTaskId(taskId, tenantB);

        ArgumentCaptor<TaskSummaryDocument> savedSummaries = ArgumentCaptor.forClass(TaskSummaryDocument.class);
        ArgumentCaptor<String> summaryTenants = ArgumentCaptor.forClass(String.class);
        verify(taskMongo, times(2)).save(savedSummaries.capture(), summaryTenants.capture(), anyString());
        assertThat(summaryTenants.getAllValues()).containsExactlyInAnyOrder(tenantA, tenantB);
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getTenantId)
                .containsExactlyInAnyOrder(tenantA, tenantB);
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getContainerId)
                .containsOnly(container);
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getProcessId)
                .containsOnly(processId);
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getZoonWorkflowNode)
                .extracting(SinergiaNodeDocument::getUniqueId)
                .containsExactlyInAnyOrder("_tenant_a_review", "_tenant_b_review");
        assertThat(savedSummaries.getAllValues()).extracting(TaskSummaryDocument::getZoonWorkflowNode)
                .extracting(SinergiaNodeDocument::getPolicyId)
                .containsExactlyInAnyOrder(policyA, policyB);

        verify(itemMongo).replaceFieldValue(eq(sharedItemId), eq("taskSummary"),
                argThat(value -> tenantA.equals(((TaskSummaryDocument) value).getTenantId())
                        && policyA.equals(((TaskSummaryDocument) value).getZoonWorkflowNode().getPolicyId())),
                isNull(), isNull(), eq(tenantA), eq(collection), eq("owner-tenant-a"));
        verify(itemMongo).replaceFieldValue(eq(sharedItemId), eq("taskSummary"),
                argThat(value -> tenantB.equals(((TaskSummaryDocument) value).getTenantId())
                        && policyB.equals(((TaskSummaryDocument) value).getZoonWorkflowNode().getPolicyId())),
                isNull(), isNull(), eq(tenantB), eq(collection), eq("owner-tenant-b"));
    }

    private static Map<String, String> callbackVariables(ObjectId itemId, String tenant, String collection) {
        return Map.of(WorkflowVariables.ITEM_ID, itemId.toHexString(),
                WorkflowVariables.COLLECTION, collection,
                WorkflowVariables.TENANT_ID, tenant);
    }
}
