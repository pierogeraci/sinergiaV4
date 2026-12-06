package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Action2Job;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Action2JobDocument;
import org.springframework.stereotype.Component;

@Component
public class Action2JobToDocumentMapper implements DomainObj2OutputObjMapper<Action2Job, Action2JobDocument> {

    @Override
    public Action2JobDocument domainObj2OutputObject(Action2Job domain) {
        Action2JobDocument document = new Action2JobDocument();

        document.setId(domain.getId());
        document.setActionId(domain.getActionId());
        document.setChildrenIds(domain.getChildrenIds());
        document.setCreationUser(domain.getCreationUser());
        document.setCreationDate(domain.getCreationDate());
        document.setModificationUser(domain.getModificationUser());
        document.setModificationDate(domain.getModificationDate());
        return document;
    }

    @Override
    public Action2Job outputObj2DomainObj(Action2JobDocument entity) {
        Action2Job action2Job = new Action2Job();

        action2Job.setId(entity.getId());
        action2Job.setActionId(entity.getActionId());
        action2Job.setChildrenIds(entity.getChildrenIds());
        action2Job.setCreationUser(entity.getCreationUser());
        action2Job.setCreationDate(entity.getCreationDate());
        action2Job.setModificationUser(entity.getModificationUser());
        action2Job.setModificationDate(entity.getModificationDate());

        return action2Job;
    }
}
