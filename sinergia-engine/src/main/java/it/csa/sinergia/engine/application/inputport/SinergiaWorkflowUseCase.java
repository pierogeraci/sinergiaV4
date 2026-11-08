package it.csa.sinergia.engine.application.inputport;


import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;
import org.kie.server.api.model.definition.NodeDefinition;

import java.util.List;
import java.util.Map;

public interface SinergiaWorkflowUseCase {


    List<NodeDefinitionModel> getWorkflowNodes(String tenantId, String containerId, String processId);

    String getProcessImage(
            String tenantId,
            String containerId,
            String processId,
            Long processInstanceId,
            String itemNodeId,
            String itemTaskStatus);

    default Map<String, String> signal(ObjectId itemId, String tenantId, String itemCollectionName, String containerId, String processId, Long processInstanceId, Long taskId, List<SinergiaNode> zoonNodeDefinition, String assigneeProfileId, Map<String, Object> params) {
        return signal(itemId, tenantId, itemCollectionName, containerId, processId, processInstanceId, taskId, zoonNodeDefinition, assigneeProfileId, params, Map.of());
    }

    /**
     * @param processVariables variabili di processo da passare a KIE: all'avvio come variabili iniziali,
     *                         ai signal successivi aggiornate sull'istanza prima di completare il task.
     */
    Map<String, String> signal(ObjectId itemId, String tenantId, String itemCollectionName, String containerId, String processId, Long processInstanceId, Long taskId, List<SinergiaNode> zoonNodeDefinition, String assigneeProfileId, Map<String, Object> params, Map<String, Object> processVariables);

    void assignTask(ObjectId itemId, String itemCollection, String containerId, Long taskId, SinergiaNode zoonNodeDefinition, String assigneeProfileId, String tenantId);

    List<ContainerDefinitionModel> getContainerDefinitions(String tenantId);

    List<ProcessDefinitionModel> getDeployedProcesses(String tenantId, String containerId);

    String getProcessDefinitionImage(String tenantId, String containerId, String processId);

    NodeDefinition getNodeDefinitionsByTaskId(String tenantId, Long taskId);

    /** Registra sull'item che la regola del nodo non è riuscita: il processo resta fermo sul nodo. */
    void markRuleTaskFailure(ObjectId itemId, String tenantId, String itemCollection, String message);

    /** Riallinea l'item allo stato reale dell'istanza KIE; idempotente. @return true se è cambiato. */
    boolean reconcile(ObjectId itemId, String tenantId, String itemCollection, List<SinergiaNode> nodes, String actorProfileId);

    /** Segnale alla sola istanza dell'item (mai globale), seguito dal riallineamento. */
    void sendSignal(ObjectId itemId, String tenantId, String itemCollection, String signalName, Object payload, List<SinergiaNode> nodes, String actorProfileId);
}
