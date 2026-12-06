package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaWorkflowUseCase;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.domain.model.SinergiaDataBinding;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.domain.model.SinergiaProcess;
import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.instance.NodeInstance;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Business rule task: le proprietà legate scritte dalla regola arrivano al processo prima del completamento. */
class WorkflowRuleTaskServiceTest {

    private static final String TENANT = "master";
    private static final String CONTAINER = "master.wfGatewayTest_1.0.9";
    private static final String PROCESS = "wfGatewayTest";
    private static final String COLLECTION = "projectInstances";
    private static final long PID = 45L, WORK_ITEM = 7L;

    private final ObjectId itemId = new ObjectId();
    private WorkflowEngineOutputPort engine;
    private SinergiaEntityUseCase entityUseCase;
    private SinergiaWorkflowUseCase workflowUseCase;
    private CodeEngineOutPort codeEngine;
    private RuleUseCase ruleUseCase;
    private MongoDbOutputPort<ItemDocument> itemPort;
    private WorkflowRuleTaskService service;
    private SinergiaWorkflow workflow;
    private ItemDocument before;
    private ItemDocument after;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception {
        engine = mock(WorkflowEngineOutputPort.class);
        entityUseCase = mock(SinergiaEntityUseCase.class);
        workflowUseCase = mock(SinergiaWorkflowUseCase.class);
        ruleUseCase = mock(RuleUseCase.class);
        codeEngine = mock(CodeEngineOutPort.class);
        SinergiaSDKUseCase sdk = mock(SinergiaSDKUseCase.class);
        itemPort = mock(MongoDbOutputPort.class);
        service = new WorkflowRuleTaskService(engine, entityUseCase, workflowUseCase, ruleUseCase, codeEngine, sdk, itemPort);
        ReflectionTestUtils.setField(service, "technicalUserId", "tech");
        ReflectionTestUtils.setField(service, "technicalProfileId", "techProfile");

        Map<String, String> vars = new HashMap<>();
        vars.put(WorkflowVariables.ITEM_ID, itemId.toHexString());
        vars.put(WorkflowVariables.COLLECTION, "project");
        vars.put(WorkflowVariables.TENANT_ID, TENANT);
        when(engine.getProcessVariables(PID, TENANT)).thenReturn(vars);

        NodeInstance nodeInstance = NodeInstance.builder().workItemId(WORK_ITEM).build();
        when(engine.findActiveNodeInstances(PID, TENANT)).thenReturn(List.of(nodeInstance));
        NodeDefinition definition = new NodeDefinition();
        definition.setUniqueId("_rule");
        when(engine.findNodeDefinition(eq(CONTAINER), eq(PROCESS), any(), eq(TENANT))).thenReturn(Optional.of(definition));

        TaskSummaryDocument summary = new TaskSummaryDocument();
        summary.setProcessInstanceId(PID);
        summary.setContainerId(CONTAINER);
        summary.setProcessId(PROCESS);
        before = item(summary, null);
        after = item(summary, "TASK2");
        // La prima lettura (prima della regola) vede il valore vecchio, le successive quello scritto dalla regola.
        when(itemPort.findById(itemId, TENANT, COLLECTION, ItemDocument.class))
                .thenReturn(Optional.of(before), Optional.of(before), Optional.of(after));

        SinergiaNode node = new SinergiaNode();
        node.setUniqueId("_rule");
        node.setRuleId(new ObjectId());
        node.setRuleName("TestSetGatewayProp");
        SinergiaProcess process = new SinergiaProcess();
        process.setContainer(CONTAINER);
        process.setJbpmId(PROCESS);
        process.setNodes(List.of(node));
        workflow = new SinergiaWorkflow();
        workflow.setId(new ObjectId());
        workflow.setProcess(process);
        workflow.setDataBindings(List.of(new SinergiaDataBinding("azione", "azione")));
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName("project");
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        entity.setDefaultWorkflowId(workflow.getId());
        entity.setWorkflows(new ArrayList<>(List.of(workflow)));
        when(entityUseCase.findByNameLastVersion("project", TENANT)).thenReturn(entity);

        Rule rule = new Rule();
        rule.setName("TestSetGatewayProp");
        rule.setCode("code");
        when(ruleUseCase.findById(any(), eq(TENANT))).thenReturn(rule);
        when(sdk.getItemById(itemId, COLLECTION, TENANT)).thenReturn(mock(Item.class));
        when(codeEngine.executeRule(eq("TestSetGatewayProp"), eq("code"), anyMap())).thenReturn("TASK2");
    }

    private ItemDocument item(TaskSummaryDocument summary, String azione) {
        ItemDocument d = new ItemDocument();
        d.setTaskSummary(summary);
        d.getData().put("entityName", "project");
        if (azione != null) d.getData().put("azione", azione);
        return d;
    }

    @Test
    void boundPropertyWrittenByRuleReachesProcessBeforeCompletion() {
        service.run("k", TENANT, CONTAINER, PID, WORK_ITEM);

        InOrder order = inOrder(codeEngine, engine);
        try {
            order.verify(codeEngine).executeRule(anyString(), anyString(), anyMap());
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        order.verify(engine).setProcessVariables(CONTAINER, PID, Map.of("azione", "TASK2"), TENANT);
        order.verify(engine).completeWorkItem(CONTAINER, PID, WORK_ITEM, Map.of("esito", "TASK2"), TENANT);
        verify(workflowUseCase, never()).markRuleTaskFailure(any(), any(), any(), any());
    }

    @Test
    void withoutBindingsOnlyCompletes() {
        workflow.setDataBindings(List.of());
        service.run("k", TENANT, CONTAINER, PID, WORK_ITEM);

        verify(engine, never()).setProcessVariables(any(), any(), any(), any());
        verify(engine).completeWorkItem(CONTAINER, PID, WORK_ITEM, Map.of("esito", "TASK2"), TENANT);
    }

    @Test
    void afterDefaultChangeOldInstanceRunsItsOwnRule() throws Exception {
        // Nuova versione con lo stesso nodo ma regola diversa, diventata default.
        SinergiaNode newNode = new SinergiaNode();
        newNode.setUniqueId("_rule");
        newNode.setRuleId(new ObjectId());
        newNode.setRuleName("NewVersionRule");
        SinergiaProcess newProcess = new SinergiaProcess();
        newProcess.setContainer("master.wfGatewayTest_2.0.0");
        newProcess.setJbpmId(PROCESS);
        newProcess.setNodes(List.of(newNode));
        SinergiaWorkflow newWorkflow = new SinergiaWorkflow();
        newWorkflow.setId(new ObjectId());
        newWorkflow.setProcess(newProcess);
        SinergiaEntity entity = entityUseCase.findByNameLastVersion("project", TENANT);
        entity.getWorkflows().add(newWorkflow);
        entity.setDefaultWorkflowId(newWorkflow.getId());
        ObjectId oldRuleId = workflow.getProcess().getNodes().get(0).getRuleId();

        service.run("k", TENANT, CONTAINER, PID, WORK_ITEM);

        verify(ruleUseCase).findById(oldRuleId, TENANT);
        verify(ruleUseCase, never()).findById(newNode.getRuleId(), TENANT);
        verify(engine).completeWorkItem(CONTAINER, PID, WORK_ITEM, Map.of("esito", "TASK2"), TENANT);
        verify(workflowUseCase, never()).markRuleTaskFailure(any(), any(), any(), any());
    }

    @Test
    void nodeMissingFromNewDefaultDoesNotBreakOldInstance() {
        SinergiaProcess newProcess = new SinergiaProcess();
        newProcess.setContainer("master.wfGatewayTest_2.0.0");
        newProcess.setJbpmId(PROCESS);
        newProcess.setNodes(List.of());
        SinergiaWorkflow newWorkflow = new SinergiaWorkflow();
        newWorkflow.setId(new ObjectId());
        newWorkflow.setProcess(newProcess);
        SinergiaEntity entity = entityUseCase.findByNameLastVersion("project", TENANT);
        entity.getWorkflows().add(newWorkflow);
        entity.setDefaultWorkflowId(newWorkflow.getId());

        service.run("k", TENANT, CONTAINER, PID, WORK_ITEM);

        verify(engine).completeWorkItem(CONTAINER, PID, WORK_ITEM, Map.of("esito", "TASK2"), TENANT);
        verify(workflowUseCase, never()).markRuleTaskFailure(any(), any(), any(), any());
    }

    @Test
    void unresolvableInstanceWorkflowStopsBeforeRunningTheRule() throws Exception {
        workflow.getProcess().setContainer("master.wfGatewayTest_1.0.8");
        service.run("k", TENANT, CONTAINER, PID, WORK_ITEM);

        verify(codeEngine, never()).executeRule(any(), any(), any());
        verify(engine, never()).completeWorkItem(any(), any(), any(), any(), any());
        verify(workflowUseCase).markRuleTaskFailure(eq(itemId), eq(TENANT), eq(COLLECTION), anyString());
    }
}
