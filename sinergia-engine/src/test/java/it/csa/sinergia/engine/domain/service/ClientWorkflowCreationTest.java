package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.*;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ClientWorkflowCreationTest {
    private final ObjectId id = new ObjectId();
    private final SinergiaEntity entity = mock(SinergiaEntity.class);
    private final SinergiaProcess process = new SinergiaProcess();
    private final SinergiaWorkflow workflow = new SinergiaWorkflow();

    ClientWorkflowCreationTest() {
        SinergiaNode start = new SinergiaNode();
        start.setType("StartNode");
        start.setPolicyId(new ObjectId());
        process.setNodes(List.of(start));
        SinergiaPolicy startPolicy = new SinergiaPolicy();
        startPolicy.setId(start.getPolicyId());
        process.setContainer("configured-container");
        process.setJbpmId("configured-process");
        workflow.setProcess(process);
        when(entity.getId()).thenReturn(new ObjectId());
        when(entity.getEntityName()).thenReturn("protocol");
        when(entity.getDefaultWorkflow()).thenReturn(Optional.of(workflow));
        when(entity.getPolicies()).thenReturn(new java.util.ArrayList<>(List.of(startPolicy)));
    }

    private Item item(boolean persisted) {
        ItemDTO dto = new ItemDTO();
        dto.setData(new LinkedHashMap<>());
        dto.getData().put("entityName", "protocol");
        if (persisted) {
            dto.getData().put("itemId", id.toHexString());
            dto.getData().put("jcrUUID", id.toHexString());
        }
        Item item = new Item(dto);
        item.setContexVariable("tenant", "untrusted-container", "untrusted-process",
                Map.of("currentProfile", "profile", "currentUser", "user"));
        return item;
    }

    @Test
    @SuppressWarnings("unchecked")
    void starts_the_configured_process_and_returns_its_real_node() {
        SinergiaWorkflowUseCase engine = mock(SinergiaWorkflowUseCase.class);
        MongoDbOutputPort<ItemDocument> mongo = mock(MongoDbOutputPort.class);
        ItemDocument document = new ItemDocument();
        document.setId(id);
        document.getData().put("entityName", "protocol");
        TaskSummaryDocument summary = new TaskSummaryDocument();
        summary.setName("Verifica protocollo");
        summary.setProcessInstanceId(42L);
        summary.setTaskId(7L);
        document.setTaskSummary(summary);
        when(mongo.findById(id, "tenant", "protocolInstances", ItemDocument.class))
                .thenReturn(Optional.of(document));

        Item result = new ItemWorkflowStartService(engine, mongo, new ItemDocumentMapper())
                .startCreatedItem(entity, item(true));

        verify(engine).signal(eq(id), eq("tenant"), eq("protocolInstances"),
                eq("configured-container"), eq("configured-process"), isNull(), isNull(),
                eq(process.getNodes()), eq("profile"), eq(Map.of()),
                eq(WorkflowVariables.correlation(id, "protocol", "protocolInstances", "tenant")));
        assertThat(result.getWorkflowInstanceId()).isEqualTo(42L);
        assertThat(result.getData().get("workflow")).isEqualTo(
                List.of(Map.of("state", "Verifica protocollo", "instanceId", 42L, "taskId", 7L,
                        "status", "")));
        assertThat(result.getContainerId()).isEqualTo("configured-container");
        assertThat(result.getData().get("jcrUUID")).isEqualTo(id.toHexString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void startup_errors_are_not_reported_as_success() {
        SinergiaWorkflowUseCase engine = mock(SinergiaWorkflowUseCase.class);
        doThrow(new IllegalStateException("KIE unavailable")).when(engine).signal(
                any(), anyString(), anyString(), anyString(), anyString(), isNull(), isNull(),
                anyList(), anyString(), anyMap(), anyMap());
        MongoDbOutputPort<ItemDocument> mongo = mock(MongoDbOutputPort.class);
        assertThatThrownBy(() -> new ItemWorkflowStartService(engine, mongo, new ItemDocumentMapper())
                .startCreatedItem(entity, item(true))).hasMessage("KIE unavailable");
        verifyNoInteractions(mongo);
    }

    @Test
    @SuppressWarnings("unchecked")
    void prepares_server_owned_context_before_persisting() {
        Item input = item(false);
        ItemWorkflowStartService starter = new ItemWorkflowStartService(
                mock(SinergiaWorkflowUseCase.class), mock(MongoDbOutputPort.class), new ItemDocumentMapper());
        starter.prepareCreatedItem(entity, input);
        assertThat(input.getContainerId()).isEqualTo("configured-container");
        assertThat(input.getProcessId()).isEqualTo("configured-process");
    }

    @Test
    @SuppressWarnings("unchecked")
    void incomplete_configuration_is_rejected_before_persisting() {
        ItemWorkflowStartService starter = new ItemWorkflowStartService(
                mock(SinergiaWorkflowUseCase.class), mock(MongoDbOutputPort.class), new ItemDocumentMapper());
        process.setContainer("");
        assertThatThrownBy(() -> starter.prepareCreatedItem(entity, item(false)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void first_builtin_save_starts_the_workflow() throws Exception {
        verifyAction(true);
    }

    @Test
    void saving_an_existing_item_never_restarts_or_enrols_it() throws Exception {
        verifyAction(false);
    }

    @Test
    @SuppressWarnings("unchecked")
    void advancing_uses_the_persisted_version_not_empty_headers_or_the_latest_configuration() throws Exception {
        for (String suppliedContainer : List.of("", "untrusted-container")) {
            MongoDbOutputPort<ItemDocument> mongo = mock(MongoDbOutputPort.class);
            SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
            SinergiaActionUseCase actions = mock(SinergiaActionUseCase.class);
            SinergiaPolicyUseCase policies = mock(SinergiaPolicyUseCase.class);
            RuleUseCase rules = mock(RuleUseCase.class);
            CodeEngineOutPort code = mock(CodeEngineOutPort.class);
            SinergiaAction advance = new SinergiaAction();
            advance.setName("advance");
            advance.setType(SinergiaAction.ZoonActionType.CUSTOM);
            advance.setRuleId(new ObjectId());
            Rule rule = new Rule();
            rule.setName("AdvanceRule");
            rule.setCode("test-code");
            when(entities.findByNameLastVersion("protocol", "tenant")).thenReturn(entity);
            when(actions.findByName("advance", entity.getId(), "tenant")).thenReturn(advance);
                when(policies.getActionListFromJobList(any())).thenReturn(List.of(advance));
            when(rules.findById(advance.getRuleId(), "tenant")).thenReturn(rule);
            ItemDocument persisted = new ItemDocument();
            persisted.setContainerId("original-container-v1");
            persisted.setProcessId("original-process");
            TaskSummaryDocument summary = new TaskSummaryDocument();
            var node = new it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument();
            node.setPolicyId(new ObjectId());
            summary.setZoonWorkflowNode(node);
            persisted.setTaskSummary(summary);
            // La policy del nodo si risolve sulla definizione corrente dell'entità.
            SinergiaPolicy nodePolicy = new SinergiaPolicy();
            nodePolicy.setId(node.getPolicyId());
            nodePolicy.setName("node-policy");
            when(entity.getPolicies()).thenReturn(new java.util.ArrayList<>(List.of(nodePolicy)));
            when(mongo.findByIdNotDeleted(id, "tenant", "protocolInstances", ItemDocument.class))
                    .thenReturn(Optional.of(persisted));
            Item input = item(true);
            input.setContainerId(suppliedContainer);
            input.setProcessId(suppliedContainer.isEmpty() ? "" : "untrusted-process");
            when(code.executeRule(eq("AdvanceRule"), eq("test-code"), anyMap())).thenAnswer(call -> {
                Map<String, Object> parameters = call.getArgument(2);
                assertThat(parameters.get("containerId")).isEqualTo("original-container-v1");
                assertThat(parameters.get("processId")).isEqualTo("original-process");
                Item ruleItem = ((List<Item>) parameters.get("itemList")).get(0);
                assertThat(ruleItem.getContainerId()).isEqualTo("original-container-v1");
                assertThat(ruleItem.getProcessId()).isEqualTo("original-process");
                return null;
            });
            ActionService service = new ActionService(code, mongo, new ItemDocumentMapper(),
                    rules, actions, entities, policies, mock(ItemSaveUseCase.class),
                    mock(ItemDeleteUseCase.class), mock(ItemWorkflowStartService.class));

            service.executeSingleAction("advance", input);

            verify(policies).getJobListFromAceList(eq(nodePolicy.getAces()), any(), eq("tenant"));
            verify(code).executeRule(eq("AdvanceRule"), eq("test-code"), anyMap());
        }
    }

    @SuppressWarnings("unchecked")
    private void verifyAction(boolean creation) throws Exception {
        MongoDbOutputPort<ItemDocument> mongo = mock(MongoDbOutputPort.class);
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        SinergiaActionUseCase actions = mock(SinergiaActionUseCase.class);
        SinergiaPolicyUseCase policies = mock(SinergiaPolicyUseCase.class);
        ItemSaveUseCase saves = mock(ItemSaveUseCase.class);
        ItemWorkflowStartService starter = mock(ItemWorkflowStartService.class);
        SinergiaAction save = new SinergiaAction();
        save.setName("save");
        save.setType(SinergiaAction.ZoonActionType.SALVA);
        when(entities.findByNameLastVersion("protocol", "tenant")).thenReturn(entity);
        when(actions.findByName("save", entity.getId(), "tenant")).thenReturn(save);
        when(policies.getActionListFromJobList(any())).thenReturn(List.of(save));
        Item input = item(!creation);
        Item saved = item(true);
        when(saves.save(entity, input)).thenAnswer(call -> {
            // Il save reale assegna l'id anche all'input: la decisione di avviare deve precederlo.
            input.setId(id);
            return saved;
        });
        when(starter.startCreatedItem(entity, saved)).thenReturn(saved);
        when(mongo.findByIdNotDeleted(id, "tenant", "protocolInstances", ItemDocument.class))
                .thenReturn(Optional.of(new ItemDocument()));
        ActionService service = new ActionService(mock(CodeEngineOutPort.class), mongo,
                new ItemDocumentMapper(), mock(RuleUseCase.class), actions, entities, policies,
                saves, mock(ItemDeleteUseCase.class), starter);
        service.executeSingleAction("save", input);
        verify(saves).save(entity, input);
        if (creation) {
            var order = inOrder(starter, saves);
            order.verify(starter).prepareCreatedItem(entity, input);
            order.verify(saves).save(entity, input);
            order.verify(starter).startCreatedItem(entity, saved);
            verify(starter).startCreatedItem(entity, saved);
        } else {
            verifyNoInteractions(starter);
        }
    }
}
