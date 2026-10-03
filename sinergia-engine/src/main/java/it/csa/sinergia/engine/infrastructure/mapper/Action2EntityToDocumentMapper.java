package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Action2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Action2EntityDocument;
import org.springframework.stereotype.Component;

@Component
public class Action2EntityToDocumentMapper implements DomainObj2OutputObjMapper<Action2Entity, Action2EntityDocument> {

    @Override
    public Action2EntityDocument domainObj2OutputObject(Action2Entity domain) {
        Action2EntityDocument document = new Action2EntityDocument();

        document.setId(domain.getId());
        document.setActionId(domain.getActionId());
        document.setEntityIds(domain.getEntityIds());

        return document;
    }

    @Override
    public Action2Entity outputObj2DomainObj(Action2EntityDocument entity) {

        Action2Entity action2Entity = new Action2Entity();

        action2Entity.setId(entity.getId());
        action2Entity.setActionId(entity.getActionId());
        action2Entity.setEntityIds(entity.getEntityIds());

        return action2Entity;

    }
}
