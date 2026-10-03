package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Workflow2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Workflow2EntityDocument;
import org.springframework.stereotype.Component;

@Component
public class Workflow2EntityToDocumentMapper implements DomainObj2OutputObjMapper<Workflow2Entity, Workflow2EntityDocument> {

    @Override
    public Workflow2EntityDocument domainObj2OutputObject(Workflow2Entity domain) {
        Workflow2EntityDocument document = new Workflow2EntityDocument();

        document.setId(domain.getId());
        document.setWorkflowId(domain.getWorkflowId());
        document.setChildrenIds(domain.getChildrenIds());

        return document;
    }

    @Override
    public Workflow2Entity outputObj2DomainObj(Workflow2EntityDocument entity) {
        Workflow2Entity workflow2Entity = new Workflow2Entity();

        workflow2Entity.setId(entity.getId());
        workflow2Entity.setWorkflowId(entity.getWorkflowId());
        workflow2Entity.setChildrenIds(entity.getChildrenIds());

        return workflow2Entity;
    }
}
