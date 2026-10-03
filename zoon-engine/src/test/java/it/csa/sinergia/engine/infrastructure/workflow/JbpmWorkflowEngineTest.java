package it.csa.sinergia.engine.infrastructure.workflow;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.ProcessDefinitionModel;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kie.api.KieServices;
import org.kie.api.builder.ReleaseId;
import org.kie.server.api.marshalling.MarshallingFormat;
import org.kie.server.api.model.KieContainerResource;
import org.kie.server.api.model.ServiceResponse;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.instance.ProcessInstance;
import org.kie.server.api.model.instance.TaskSummary;
import org.kie.server.client.KieServicesClient;
import org.kie.server.client.KieServicesConfiguration;
import org.kie.server.client.KieServicesFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.KIE_SERVER_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

class JbpmWorkflowEngineTest extends TestContainersManager {

    private static final String CONTAINER_ID = "holiday_1.0";
    private static final String PROCESS_ID   = "SinergiaPOC.HolidayReq";   // Fixture BPMN dei test legacy

    private static final String TENANT = "SinergiaTenantTest";

    KieServicesClient kieClient;

    @BeforeAll
    void initWorkflow() {

        System.setProperty("mvel2.disable.jit", "true");

        String restUrl = "http://" + kieServer.getHost() + ":" +
                kieServer.getMappedPort(8080) +
                "/kie-server/services/rest/server";

        KieServicesConfiguration conf =
                KieServicesFactory.newRestConfiguration(restUrl, "admin", "admin");
        conf.setMarshallingFormat(MarshallingFormat.JSON);
        conf.setTimeout(120_000);                 // 120 s read-timeout

        kieClient = KieServicesFactory.newKieServicesClient(conf);   // << nuovo client

        Awaitility.await()
                .pollInterval(Duration.ofSeconds(3))
                .atMost(Duration.ofMinutes(2))
                .until(() -> kieClient.getServerInfo()
                        .getType() == ServiceResponse.ResponseType.SUCCESS);


        ReleaseId rel = KieServices.Factory.get()
                .newReleaseId("it.hndigee", "holiday-request", "1.0-test");

        KieContainerResource kcr =
                new KieContainerResource("holiday_1.0",
                        new org.kie.server.api.model.ReleaseId(
                                rel.getGroupId(), rel.getArtifactId(), rel.getVersion()));

        ServiceResponse<?> resp = kieClient.createContainer("holiday_1.0", kcr);

        if (resp.getType() == ServiceResponse.ResponseType.FAILURE && resp.getMsg().contains("already exists")) {
            resp = kieClient.updateReleaseId("holiday_1.0", kcr.getReleaseId());
        }

        if (resp.getType() != ServiceResponse.ResponseType.SUCCESS) {
            throw new IllegalStateException("Deploy KJAR fallito: " + resp.getMsg());
        }
    }

    @Autowired
    JbpmWorkflowEngine workflowEngine;

    @Autowired
    MongoDbAdapter<JbpmServerConfigDocument> mongoDbAdapter;

    @BeforeAll
    void initConfiguration(){
        JbpmServerConfigDocument ksc = new JbpmServerConfigDocument();
        ksc.setTenantId(TENANT);
        ksc.setPassword("admin");
        ksc.setUsername("admin");
        ksc.setUrl("http://" + kieServer.getHost() + ":" + kieServer.getMappedPort(8080) + "/kie-server/services/rest/server");
        mongoDbAdapter.save(ksc, MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION);
    }

    @Test
    void shouldFailWhenProcessNotDeployed() {

        String wrongContainer = "wrong_1.0";
        String wrongProcessId = "com.example.MissingProcess";

        assertThatThrownBy(() -> workflowEngine.startProcessInstance(wrongContainer, wrongProcessId,TENANT))
                                .isInstanceOf(TechnicalException.class)
                                .hasMessageContaining("Failed to start process instance");

    }

    @Test
    void shouldStartProcessInstanceSuccessfully() {

        Long result = workflowEngine.startProcessInstance(CONTAINER_ID, PROCESS_ID,TENANT);

        assertThat(result)
                .as("ID dell’istanza deve essere positivo")
                .isNotNull()
                .isPositive();
    }

    @Test
    void shouldReturnProcessInstance_whenProcessExists() {
        Long processInstanceId = workflowEngine.startProcessInstance(CONTAINER_ID, PROCESS_ID,TENANT);

        Optional<ProcessInstance> result = workflowEngine.getProcessInstanceById(CONTAINER_ID, processInstanceId,TENANT);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(processInstanceId);
    }

    @Test
    void shouldReturnEmptyOptional_whenProcessDoesNotExist() {
        Long nonExistentId = 999999L;
        Optional<ProcessInstance> result = workflowEngine.getProcessInstanceById(CONTAINER_ID, nonExistentId,TENANT);
        assertThat(result).isEmpty();
    }

    @Test
    void shouldReturnReadyTasks_whenReadyTasksExist() {
        Long processInstanceId = workflowEngine.startProcessInstance(CONTAINER_ID, PROCESS_ID,TENANT);
        Optional<List<TaskSummary>> readyTasks = workflowEngine.getReadyTasks(processInstanceId, 0,TENANT);
        assertThat(readyTasks).isPresent();
        assertThat(readyTasks.get()).hasSizeGreaterThan(0);
    }

    @Test
    void shouldReturnEmptyOptionalReadyTaskList_whenProcessDoesNotExist() {
        Long randomId = new Random().nextLong();
        Optional<List<TaskSummary>> readyTasks = workflowEngine.getReadyTasks(randomId, 0,TENANT);
        assertThat(readyTasks).isPresent();
        assertThat(readyTasks.get()).isEmpty();
    }

    @Test
    void shouldReturnReservedTasks_whenReservedTasksExist() {
        String userId = "userTest";
        Long processInstanceId = workflowEngine.startProcessInstance(CONTAINER_ID, PROCESS_ID,TENANT);
        List<TaskSummary> readyTasks = workflowEngine.getReadyTasks(processInstanceId, 0,TENANT).get();
        workflowEngine.assignTask(CONTAINER_ID,readyTasks.stream().findFirst().get().getId(), userId,TENANT);
        Optional<List<TaskSummary>> reservedTasks = workflowEngine.getReservedTasks(processInstanceId, 0,TENANT);
        assertThat(reservedTasks).isPresent();
        assertThat(reservedTasks.get()).hasSizeGreaterThan(0);
    }

    @Test
    void shouldReturnEmptyOptionalReservedTaskList_whenProcessDoesNotExist() {
        Long randomId = new Random().nextLong();
        Optional<List<TaskSummary>> readyTasks = workflowEngine.getReservedTasks(randomId, 0,TENANT);
        assertThat(readyTasks).isPresent();
        assertThat(readyTasks.get()).isEmpty();
    }

    @Test
    void shouldReturnInProgressTasks_whenInProgressTasksExist() {
        String userId = "userTest";
        Long processInstanceId = workflowEngine.startProcessInstance(CONTAINER_ID, PROCESS_ID,TENANT);
        List<TaskSummary> readyTasks = workflowEngine.getReadyTasks(processInstanceId, 0,TENANT).get();
        workflowEngine.assignTask(CONTAINER_ID,readyTasks.stream().findFirst().get().getId(), userId,TENANT);
        workflowEngine.startTask(CONTAINER_ID,readyTasks.stream().findFirst().get().getId(), userId,TENANT);
        Optional<List<TaskSummary>> reservedTasks = workflowEngine.getInProgressTasks(processInstanceId, 0,TENANT);
        assertThat(reservedTasks).isPresent();
        assertThat(reservedTasks.get()).hasSizeGreaterThan(0);
    }

    @Test
    void shouldReturnEmptyOptionalInProgressTaskList_whenProcessDoesNotExist() {
        Long randomId = new Random().nextLong();
        Optional<List<TaskSummary>> readyTasks = workflowEngine.getInProgressTasks(randomId, 0,TENANT);
        assertThat(readyTasks).isPresent();
        assertThat(readyTasks.get()).isEmpty();
    }

    @Test
    void shouldReturnCompletedTasks_whenCompletedTasksExist() {
        String userId = "userTest";
        Long processInstanceId = workflowEngine.startProcessInstance(CONTAINER_ID, PROCESS_ID,TENANT);
        List<TaskSummary> readyTasks = workflowEngine.getReadyTasks(processInstanceId, 0,TENANT).get();
        workflowEngine.assignTask(CONTAINER_ID,readyTasks.stream().findFirst().get().getId(), userId,TENANT);
        workflowEngine.startTask(CONTAINER_ID,readyTasks.stream().findFirst().get().getId(), userId,TENANT);
        workflowEngine.completeTask(CONTAINER_ID,readyTasks.stream().findFirst().get().getId(), userId,null,TENANT);
        Optional<List<TaskSummary>> reservedTasks = workflowEngine.getCompletedTasks(processInstanceId, 0,TENANT);
        assertThat(reservedTasks).isPresent();
        assertThat(reservedTasks.get()).hasSizeGreaterThan(0);

    }

    @Test
    void shouldReturnEmptyOptionalCompletedTaskList_whenProcessDoesNotExist() {
        Long randomId = new Random().nextLong();
        Optional<List<TaskSummary>> readyTasks = workflowEngine.getCompletedTasks(randomId, 0,TENANT);
        assertThat(readyTasks).isPresent();
        assertThat(readyTasks.get()).isEmpty();
    }

    @Test
    void shouldReturnActiveProcesses_whenProcessesExist() {
        Optional<List<ProcessDefinitionModel>> activeProcesses = workflowEngine.getDeployedProcesses(TENANT);
        assertThat(activeProcesses).isPresent();
        assertThat(activeProcesses.get()).isNotEmpty();
    }

    private NodeDefinition resolveNodeDefinition(Long taskId) {
        Optional<NodeDefinition> nd = workflowEngine.findNodeDefinitionByTaskId(taskId, TENANT);
        assertThat(nd).as("NodeDefinition attesa per task " + taskId).isPresent();
        return nd.get();
    }

    @Test
    void shouldResolveNodeDefinition_forReadyTask() {
        Long processInstanceId = workflowEngine.startProcessInstance(CONTAINER_ID, PROCESS_ID, TENANT);

        Optional<List<TaskSummary>> readyOpt = workflowEngine.getReadyTasks(processInstanceId, 0, TENANT);
        assertThat(readyOpt).isPresent();
        List<TaskSummary> ready = readyOpt.get();
        assertThat(ready).isNotEmpty();

        TaskSummary task = ready.get(0);
        NodeDefinition nd = resolveNodeDefinition(task.getId());

        // Nome e tipo coerenti con la human task
        assertThat(nd.getName()).isNotBlank();
        assertThat(nd.getName()).isEqualTo(task.getName());
        assertThat(nd.getType()).containsIgnoringCase("HumanTask");
        assertThat(nd.getId()).isNotNull();
    }

    @Test
    void shouldResolveNodeDefinition_forReservedTask() {
        String userId = "userTest";
        Long processInstanceId = workflowEngine.startProcessInstance(CONTAINER_ID, PROCESS_ID, TENANT);

        List<TaskSummary> ready = workflowEngine.getReadyTasks(processInstanceId, 0, TENANT)
                .orElse(List.of());
        assertThat(ready).isNotEmpty();

        TaskSummary task = ready.get(0);
        workflowEngine.assignTask(CONTAINER_ID, task.getId(), userId, TENANT);

        NodeDefinition nd = resolveNodeDefinition(task.getId());
        assertThat(nd.getName()).isEqualTo(task.getName());
    }

    @Test
    void shouldResolveNodeDefinition_forInProgressTask() {
        String userId = "userTest";
        Long processInstanceId = workflowEngine.startProcessInstance(CONTAINER_ID, PROCESS_ID, TENANT);

        List<TaskSummary> ready = workflowEngine.getReadyTasks(processInstanceId, 0, TENANT)
                .orElse(List.of());
        assertThat(ready).isNotEmpty();

        TaskSummary task = ready.get(0);
        workflowEngine.assignTask(CONTAINER_ID, task.getId(), userId, TENANT);
        workflowEngine.startTask(CONTAINER_ID, task.getId(), userId, TENANT);

        NodeDefinition nd = resolveNodeDefinition(task.getId());
        assertThat(nd.getName()).isEqualTo(task.getName());
    }

    @Test
    void shouldResolveNodeDefinition_forCompletedTask() {
        String userId = "userTest";
        Long processInstanceId = workflowEngine.startProcessInstance(CONTAINER_ID, PROCESS_ID, TENANT);

        List<TaskSummary> ready = workflowEngine.getReadyTasks(processInstanceId, 0, TENANT)
                .orElse(List.of());
        assertThat(ready).isNotEmpty();

        TaskSummary task = ready.get(0);
        workflowEngine.assignTask(CONTAINER_ID, task.getId(), userId, TENANT);
        workflowEngine.startTask(CONTAINER_ID, task.getId(), userId, TENANT);
        workflowEngine.completeTask(CONTAINER_ID, task.getId(), userId, null, TENANT);

        // Anche dopo il completamento, il legame via workItemId consente la risalita alla definizione
        NodeDefinition nd = resolveNodeDefinition(task.getId());
        assertThat(nd.getName()).isEqualTo(task.getName());
    }

    @Test
    void shouldHandleNotExistingTask_forFindNodeDefinitionByTaskId() {
        long nonExistingTaskId = Math.abs(new Random().nextLong()) + 1_000_000L;

        // Variante A (se il tuo metodo LANCIA quando il task non esiste)
        assertThatThrownBy(() -> workflowEngine.findNodeDefinitionByTaskId(nonExistingTaskId, TENANT))
                .isInstanceOf(TechnicalException.class)
                .hasMessageContaining("Failed to resolve");

        // --- In alternativa, se preferisci che NON lanci ma ritorni Optional.empty():
        // assertThat(workflowEngine.findNodeDefinitionByTaskId(nonExistingTaskId, TENANT)).isEmpty();
    }
}
