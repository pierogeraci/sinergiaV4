package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.ZoonPermission;
import it.hndigee.zoonengine.domain.model.ZoonAction;
import it.hndigee.zoonengine.domain.model.ZoonJob;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonActionDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonJobDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonPermissionDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ZoonJobMapper implements InputObj2DomainObjMapper<ZoonJobDTO, ZoonJob> {

    @Autowired
    private ZoonPermissionMapper permissionMapper;
    @Autowired
    private ZoonActionMapper actionMapper;

    @Override
    public ZoonJob inputRequestObj2DomainObj(ZoonJobDTO inputRequest) {
        ZoonJob zoonJob = new ZoonJob();
        zoonJob.setId(stringToObjectId(inputRequest.getId()));
        zoonJob.setJobName(inputRequest.getJobName());
        zoonJob.setLabel(inputRequest.getLabel());
        zoonJob.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        if (inputRequest.getPermissions() != null) {
            zoonJob.setPermissions(new java.util.ArrayList<>());
            for (ZoonPermissionDTO permissionDTO : inputRequest.getPermissions()) {
                zoonJob.getPermissions().add(permissionMapper.inputRequestObj2DomainObj(permissionDTO));
            }
        } else {
            zoonJob.setPermissions(new java.util.ArrayList<>(0));
        }
        if (inputRequest.getActions() != null) {
            zoonJob.setActions(new java.util.ArrayList<>());
            for (ZoonActionDTO actionDTO : inputRequest.getActions()) {
                zoonJob.getActions().add(actionMapper.inputRequestObj2DomainObj(actionDTO));
            }
        } else {
            zoonJob.setActions(new java.util.ArrayList<>(0));
        }

        zoonJob.setCreationUser(inputRequest.getCreationUser());
        zoonJob.setCreationDate(inputRequest.getCreationDate());
        zoonJob.setModificationUser(inputRequest.getModificationUser());
        zoonJob.setModificationDate(inputRequest.getModificationDate());


        return zoonJob;
    }

    @Override
    public ZoonJobDTO domainObj2InputRequestObj(ZoonJob domainObject) {
        ZoonJobDTO zoonJobDTO = new ZoonJobDTO();
        zoonJobDTO.setId(objectIdToString(domainObject.getId()));
        zoonJobDTO.setJobName(domainObject.getJobName());
        zoonJobDTO.setLabel(domainObject.getLabel());
        zoonJobDTO.setEntityId(objectIdToString(domainObject.getEntityId()));
        if (domainObject.getPermissions() != null) {
            zoonJobDTO.setPermissions(new java.util.ArrayList<>());
            for (ZoonPermission permission : domainObject.getPermissions()) {
                zoonJobDTO.getPermissions().add(permissionMapper.domainObj2InputRequestObj(permission));
            }
        } else {
            zoonJobDTO.setPermissions(new java.util.ArrayList<>(0));
        }
        if (domainObject.getActions() != null) {
            zoonJobDTO.setActions(new java.util.ArrayList<>());
            for (ZoonAction action : domainObject.getActions()) {
                zoonJobDTO.getActions().add(actionMapper.domainObj2InputRequestObj(action));
            }
        } else {
            zoonJobDTO.setActions(new java.util.ArrayList<>(0));
        }
        zoonJobDTO.setCreationUser(domainObject.getCreationUser());
        zoonJobDTO.setCreationDate(domainObject.getCreationDate());
        zoonJobDTO.setModificationUser(domainObject.getModificationUser());
        zoonJobDTO.setModificationDate(domainObject.getModificationDate());

        return zoonJobDTO;
    }

    private String objectIdToString(ObjectId id) {
        if (id != null) {
            return id.toHexString();
        }
        return null;
    }

    private ObjectId stringToObjectId(String id) {
        if (id != null && !id.isEmpty()) {
            return new ObjectId(id);
        }
        return null;
    }
}
