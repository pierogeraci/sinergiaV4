package it.csa.sinergia.engine.infrastructure.mapper;


import it.csa.sinergia.engine.domain.model.NodeDefinitionModel;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.instance.TaskSummary;
import org.springframework.stereotype.Component;

@Component
public class NodeDefinitionMapper implements DomainObj2OutputObjMapper<NodeDefinition, NodeDefinitionModel> {

    @Override
    public NodeDefinitionModel domainObj2OutputObject(NodeDefinition domain) {

        NodeDefinitionModel document = new NodeDefinitionModel();
        document.setNodeId(domain.getId());
        document.setType(domain.getType());
        document.setUniqueId(domain.getUniqueId());
        document.setName(domain.getName());


        return document;
    }

    @Override
    public NodeDefinition outputObj2DomainObj(NodeDefinitionModel entity) {

        NodeDefinition dto = new NodeDefinition();
        dto.setId(entity.getNodeId());
        dto.setType(entity.getType());
        dto.setUniqueId(entity.getUniqueId());
        dto.setName(entity.getName());

        return dto;
    }
}
