package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.model.SinergiaAction;
import it.csa.sinergia.engine.domain.model.SinergiaJob;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaActionDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaJobDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaPermissionDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class SinergiaJobDocumentMapper implements DomainObj2OutputObjMapper<SinergiaJob, SinergiaJobDocument> {

    @Autowired
    private SinergiaPermissionToDocumentMapper permissionToDocumentMapper;
    @Autowired
    private SinergiaActionToDocumentMapper actionToDocumentMapper;

    @Override
    public SinergiaJobDocument domainObj2OutputObject(SinergiaJob domain) {

        SinergiaJobDocument zoonJobDocument = new SinergiaJobDocument();
        zoonJobDocument.setId(domain.getId());
        zoonJobDocument.setJobName(domain.getJobName());
        zoonJobDocument.setLabel(domain.getLabel());
        zoonJobDocument.setEntityId(domain.getEntityId());
        if (domain.getPermissions() != null) {
            zoonJobDocument.setPermissions(new java.util.ArrayList<>());
            for (SinergiaPermission permission : domain.getPermissions()) {
                zoonJobDocument.getPermissions().add(permissionToDocumentMapper.domainObj2OutputObject(permission));
            }
        }
        else {
            zoonJobDocument.setPermissions(new ArrayList<>(0));
        }
        if (domain.getActions() != null) {
            zoonJobDocument.setActions(new java.util.ArrayList<>());
            for (SinergiaAction action : domain.getActions()) {
                zoonJobDocument.getActions().add(actionToDocumentMapper.domainObj2OutputObject(action));
            }
        }
        else {
            zoonJobDocument.setActions(new ArrayList<>(0));
        }
        zoonJobDocument.setCreationDate(domain.getCreationDate());
        zoonJobDocument.setCreationUser(domain.getCreationUser());
        zoonJobDocument.setModificationDate(domain.getModificationDate());
        zoonJobDocument.setModificationUser(domain.getModificationUser());


        return zoonJobDocument;
    }

    @Override
    public SinergiaJob outputObj2DomainObj(SinergiaJobDocument entity) {
        SinergiaJob zoonJob = new SinergiaJob();
        zoonJob.setId(entity.getId());
        zoonJob.setJobName(entity.getJobName());
        zoonJob.setLabel(entity.getLabel());
        zoonJob.setEntityId(entity.getEntityId());
        if (entity.getPermissions() != null) {
            zoonJob.setPermissions(new java.util.ArrayList<>());
            for (SinergiaPermissionDocument permission : entity.getPermissions()) {
                zoonJob.getPermissions().add(permissionToDocumentMapper.outputObj2DomainObj(permission));
            }
        }
        else {
            zoonJob.setPermissions(new ArrayList<>(0));
        }
        if (entity.getActions() != null) {
            zoonJob.setActions(new java.util.ArrayList<>());
            for (SinergiaActionDocument action : entity.getActions()) {
                zoonJob.getActions().add(actionToDocumentMapper.outputObj2DomainObj(action));
            }
        }
        else {
            zoonJob.setActions(new ArrayList<>(0));
        }

        zoonJob.setCreationDate(entity.getCreationDate());
        zoonJob.setCreationUser(entity.getCreationUser());
        zoonJob.setModificationDate(entity.getModificationDate());
        zoonJob.setModificationUser(entity.getModificationUser());

        return zoonJob;
    }
}
