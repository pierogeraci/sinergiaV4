package it.csa.sinergia.engine.application.inputport;


import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;
import org.kie.server.api.model.definition.NodeDefinition;

import java.util.List;
import java.util.Map;

public interface SinergiaWorkflowUseCase {


    List<NodeDefinitionModel> getWorkflowNodes(String tenantId, String containerId, String processId);

    String getProcessImage(String tenantId, String containerId, Long processInstanceId);

    Map<String, String> signal(ObjectId itemId, String tenantId, String itemCollectionName, String containerId, String processId, Long processInstanceId, Long taskId, List<SinergiaNode> zoonNodeDefinition, String assigneeProfileId, Map<String, Object> params);

    void assignTask(ObjectId itemId, String itemCollection, String containerId, Long taskId, SinergiaNode zoonNodeDefinition, String assigneeProfileId, String tenantId);

    List<ContainerDefinitionModel> getContainerDefinitions(String tenantId);

    List<ProcessDefinitionModel> getDeployedProcesses(String tenantId, String containerId);

    String getProcessDefinitionImage(String tenantId, String containerId, String processId);

    NodeDefinition getNodeDefinitionsByTaskId(String tenantId, Long taskId);
}