package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaWorkflowDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaWorkflowToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaWorkflow, SinergiaWorkflowDocument> {

    @Autowired
    private SinergiaProcessToDocumentMapper zoonProcessToDocumentMapper;

    @Override
    public SinergiaWorkflowDocument domainObj2OutputObject(SinergiaWorkflow domain) {
        SinergiaWorkflowDocument zoonWorkflowDocument = new SinergiaWorkflowDocument();
        zoonWorkflowDocument.setId(domain.getId());
        zoonWorkflowDocument.setName(domain.getName());
        zoonWorkflowDocument.setLabel(domain.getLabel());
        zoonWorkflowDocument.setEntityId(domain.getEntityId());
        zoonWorkflowDocument.setProcess(zoonProcessToDocumentMapper.domainObj2OutputObject(domain.getProcess()));
        zoonWorkflowDocument.setDataBindings(domain.getDataBindings());
        zoonWorkflowDocument.setModificationUser(domain.getModificationUser());
        zoonWorkflowDocument.setModificationDate(domain.getModificationDate());
        zoonWorkflowDocument.setCreationDate(domain.getCreationDate());
        zoonWorkflowDocument.setCreationUser(domain.getCreationUser());
        return zoonWorkflowDocument;
    }

    @Override
    public SinergiaWorkflow outputObj2DomainObj(SinergiaWorkflowDocument entity) {
        SinergiaWorkflow zoonWorkflow = new SinergiaWorkflow();
        zoonWorkflow.setId(entity.getId());
        zoonWorkflow.setName(entity.getName());
        zoonWorkflow.setLabel(entity.getLabel());
        zoonWorkflow.setEntityId(entity.getEntityId());
        zoonWorkflow.setProcess(zoonProcessToDocumentMapper.outputObj2DomainObj(entity.getProcess()));
        zoonWorkflow.setDataBindings(entity.getDataBindings());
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
