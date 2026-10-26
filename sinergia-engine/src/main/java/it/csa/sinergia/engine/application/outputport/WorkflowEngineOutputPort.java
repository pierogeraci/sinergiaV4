package it.csa.sinergia.engine.application.outputport;

import it.csa.sinergia.engine.domain.model.ProcessDefinitionModel;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.instance.ProcessInstance;
import org.kie.server.api.model.instance.TaskInstance;
import org.kie.server.api.model.instance.TaskSummary;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface WorkflowEngineOutputPort {

    default Long startProcessInstance(String containerId, String processId, String tenantId) {
        return startProcessInstance(containerId, processId, tenantId, Map.of());
    }

    /** Avvia l'istanza passando le variabili di processo (correlazione e dati legati). */
    Long startProcessInstance(String containerId, String processId, String tenantId, Map<String, Object> variables);

    /** Aggiorna variabili dell'istanza attiva; non fa avanzare il processo. */
    void setProcessVariables(String containerId, Long processInstanceId, Map<String, Object> variables, String tenantId);

    Optional<ProcessInstance> getProcessInstanceById(String containerId, Long processInstanceId, String tenantId);

    Optional<List<TaskSummary>> getReadyTasks(Long processInstanceId, int page, String tenantId);

    Optional<List<TaskSummary>> getReservedTasks(Long processInstanceId, int page, String tenantId);

    Optional<List<TaskSummary>> getInProgressTasks(Long processInstanceId, int page, String tenantId);

    String assignTask(String containerId, Long taskId, String userId, String tenantId);

    String startTask(String containerId, Long taskId, String userId, String tenantId);

    String completeTask(String containerId, Long taskId, String userId, Map<String, Object> params, String tenantId);

    Optional<List<TaskSummary>> getCompletedTasks(Long processInstanceId, int page, String tenantId);

    Optional<List<ProcessInstance>> findProcessInstances(String containerId, String tenantId);

    Optional<TaskInstance> findTaskById(Long taskId, String tenantId);

    Optional<List<NodeDefinition>> getProcessNodes(String containerId, String processInstanceId, String tenantId);

    Optional<String> getProcessInstancesImage(String containerId, Long processInstanceId, String tenantId);

    Optional<String> getProcessDefinitionImage(String containerId, String processId, String tenantId);

    Optional<List<ProcessDefinitionModel>> getDeployedProcesses(String tenantId);

    /**
     * Returns the IDs of all containers currently running on KIE Server.
     * Uses the /containers endpoint directly — does not depend on process definitions.
     */
    Optional<List<String>> getRunningContainerIds(String tenantId);

    boolean isProcessInstanceCompleted(String containerId, Long processInstanceId, String tenantId);

    boolean isProcessInstanceAborted(String containerId, Long processInstanceId, String tenantId);

    Optional<NodeDefinition> findNodeDefinitionByTaskId(Long taskId, String tenantId);

    Optional<NodeDefinition> findCompletedEndNodeDefinition(String containerId, Long processInstanceId, String tenantId);

    Optional<org.kie.server.api.model.instance.NodeInstance> findCompletedEndNodeInstance(Long processInstanceId, String tenantId);

    /** Nodi attualmente attivi dell'istanza (attese non umane incluse). */
    List<org.kie.server.api.model.instance.NodeInstance> findActiveNodeInstances(Long processInstanceId, String tenantId);

    /** Definizione statica del nodo corrispondente a un'istanza di nodo (per id, poi per nome e tipo). */
    Optional<NodeDefinition> findNodeDefinition(String containerId, String processId, org.kie.server.api.model.instance.NodeInstance nodeInstance, String tenantId);

    /** Invia un segnale alla sola istanza indicata; mai un segnale globale del container. */
    void signalProcessInstance(String containerId, Long processInstanceId, String signalName, Object payload, String tenantId);

    /** Completa il work item di un nodo di tipo task dell'istanza, con i risultati da copiare nelle variabili. */
    void completeWorkItem(String containerId, Long processInstanceId, Long workItemId, Map<String, Object> results, String tenantId);

    /** Valori correnti delle variabili dell'istanza (anche conclusa), come stringhe. */
    Map<String, String> getProcessVariables(Long processInstanceId, String tenantId);

    /** Task attivi (pronti, riservati o in corso) dell'istanza. */
    List<TaskSummary> findActiveTasks(Long processInstanceId, String tenantId);
}
