package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.ZoonWorkflow;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonWorkflowDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ZoonWorkflowToDocumentMapper implements DomainObj2OutputObjMapper<ZoonWorkflow, ZoonWorkflowDocument> {

    @Autowired
    private ZoonProcessToDocumentMapper zoonProcessToDocumentMapper;

    @Override
    public ZoonWorkflowDocument domainObj2OutputObject(ZoonWorkflow domain) {
        ZoonWorkflowDocument zoonWorkflowDocument = new ZoonWorkflowDocument();
        zoonWorkflowDocument.setId(domain.getId());
        zoonWorkflowDocument.setName(domain.getName());
        zoonWorkflowDocument.setLabel(domain.getLabel());
        zoonWorkflowDocument.setEntityId(domain.getEntityId());
        zoonWorkflowDocument.setProcess(zoonProcessToDocumentMapper.domainObj2OutputObject(domain.getProcess()));
        zoonWorkflowDocument.setModificationUser(domain.getModificationUser());
        zoonWorkflowDocument.setModificationDate(domain.getModificationDate());
        zoonWorkflowDocument.setCreationDate(domain.getCreationDate());
        zoonWorkflowDocument.setCreationUser(domain.getCreationUser());
        return zoonWorkflowDocument;
    }

    @Override
    public ZoonWorkflow outputObj2DomainObj(ZoonWorkflowDocument entity) {
        ZoonWorkflow zoonWorkflow = new ZoonWorkflow();
        zoonWorkflow.setId(entity.getId());
        zoonWorkflow.setName(entity.getName());
        zoonWorkflow.setLabel(entity.getLabel());
        zoonWorkflow.setEntityId(entity.getEntityId());
        zoonWorkflow.setProcess(zoonProcessToDocumentMapper.outputObj2DomainObj(entity.getProcess()));
        if (entity.getCreationDate()!=null)
            zoonWorkflow.setCreationDate(entity.getCreationDate());
        if (entity.getModificationDate()!=null)
            zoonWorkflow.setModificationDate(entity.getModificationDate());
        if (entity.getCreationUser()!=null)
            zoonWorkflow.setCreationUser(entity.getCreationUser());
        if (entity.getModificationUser()!=null)
            zoonWorkflow.setModificationUser(entity.getModificationUser());
        return zoonWorkflow;
    }
}
