package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.NodeDefinitionModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.GroupDto;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.WorkflowNodeResponseDto;
import org.springframework.stereotype.Component;

@Component
public class WorkflowNodeDto2DomainNodeMapper implements InputObj2DomainObjMapper<WorkflowNodeResponseDto, NodeDefinitionModel> {


    @Override
    public NodeDefinitionModel inputRequestObj2DomainObj(WorkflowNodeResponseDto inputRequest) {
        if (inputRequest == null)
            return null;
        NodeDefinitionModel model = new NodeDefinitionModel();
        model.setNodeId(inputRequest.getNodeId());
        model.setType(inputRequest.getType());
        model.setUniqueId(inputRequest.getUniqueId());
        model.setName(inputRequest.getName());
        return model;
    }

    @Override
    public WorkflowNodeResponseDto domainObj2InputRequestObj(NodeDefinitionModel domainObject) {
        if (domainObject == null)
            return null;
        WorkflowNodeResponseDto dto = new WorkflowNodeResponseDto();
        dto.setNodeId(domainObject.getNodeId());
        dto.setType(domainObject.getType());
        dto.setUniqueId(domainObject.getUniqueId());
        dto.setName(domainObject.getName());
        return dto;

    }


}
