package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.ZoonPermission;
import it.hndigee.zoonengine.domain.model.ZoonAction;
import it.hndigee.zoonengine.domain.model.ZoonJob;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonActionDocument;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonJobDocument;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonPermissionDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class ZoonJobDocumentMapper implements DomainObj2OutputObjMapper<ZoonJob, ZoonJobDocument> {

    @Autowired
    private ZoonPermissionToDocumentMapper permissionToDocumentMapper;
    @Autowired
    private ZoonActionToDocumentMapper actionToDocumentMapper;

    @Override
    public ZoonJobDocument domainObj2OutputObject(ZoonJob domain) {

        ZoonJobDocument zoonJobDocument = new ZoonJobDocument();
        zoonJobDocument.setId(domain.getId());
        zoonJobDocument.setJobName(domain.getJobName());
        zoonJobDocument.setLabel(domain.getLabel());
        zoonJobDocument.setEntityId(domain.getEntityId());
        if (domain.getPermissions() != null) {
            zoonJobDocument.setPermissions(new java.util.ArrayList<>());
            for (ZoonPermission permission : domain.getPermissions()) {
                zoonJobDocument.getPermissions().add(permissionToDocumentMapper.domainObj2OutputObject(permission));
            }
        }
        else {
            zoonJobDocument.setPermissions(new ArrayList<>(0));
        }
        if (domain.getActions() != null) {
            zoonJobDocument.setActions(new java.util.ArrayList<>());
            for (ZoonAction action : domain.getActions()) {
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
    public ZoonJob outputObj2DomainObj(ZoonJobDocument entity) {
        ZoonJob zoonJob = new ZoonJob();
        zoonJob.setId(entity.getId());
        zoonJob.setJobName(entity.getJobName());
        zoonJob.setLabel(entity.getLabel());
        zoonJob.setEntityId(entity.getEntityId());
        if (entity.getPermissions() != null) {
            zoonJob.setPermissions(new java.util.ArrayList<>());
            for (ZoonPermissionDocument permission : entity.getPermissions()) {
                zoonJob.getPermissions().add(permissionToDocumentMapper.outputObj2DomainObj(permission));
            }
        }
        else {
            zoonJob.setPermissions(new ArrayList<>(0));
        }
        if (entity.getActions() != null) {
            zoonJob.setActions(new java.util.ArrayList<>());
            for (ZoonActionDocument action : entity.getActions()) {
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
