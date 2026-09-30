package it.hndigee.zoonengine.application.inputport;


import it.hndigee.zoonengine.domain.model.*;
import org.bson.types.ObjectId;
import org.kie.server.api.model.definition.NodeDefinition;

import java.util.List;
import java.util.Map;

public interface ZoonWorkflowUseCase {


    List<NodeDefinitionModel> getWorkflowNodes(String tenantId, String containerId, String processId);

    String getProcessImage(String tenantId, String containerId, Long processInstanceId);

    Map<String, String> signal(ObjectId itemId, String tenantId, String itemCollectionName, String containerId, String processId, Long processInstanceId, Long taskId, List<ZoonNode> zoonNodeDefinition, String assigneeProfileId, Map<String, Object> params);

    void assignTask(ObjectId itemId, String itemCollection, String containerId, Long taskId, ZoonNode zoonNodeDefinition, String assigneeProfileId, String tenantId);

    List<ContainerDefinitionModel> getContainerDefinitions(String tenantId);

    List<ProcessDefinitionModel> getDeployedProcesses(String tenantId, String containerId);

    String getProcessDefinitionImage(String tenantId, String containerId, String processId);

    NodeDefinition getNodeDefinitionsByTaskId(String tenantId, Long taskId);
}