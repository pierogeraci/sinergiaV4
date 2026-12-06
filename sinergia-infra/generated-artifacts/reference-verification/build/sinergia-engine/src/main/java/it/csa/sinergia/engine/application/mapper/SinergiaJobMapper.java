package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.model.SinergiaAction;
import it.csa.sinergia.engine.domain.model.SinergiaJob;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaActionDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaJobDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaPermissionDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaJobMapper implements InputObj2DomainObjMapper<SinergiaJobDTO, SinergiaJob> {

    @Autowired
    private SinergiaPermissionMapper permissionMapper;
    @Autowired
    private SinergiaActionMapper actionMapper;

    @Override
    public SinergiaJob inputRequestObj2DomainObj(SinergiaJobDTO inputRequest) {
        SinergiaJob zoonJob = new SinergiaJob();
        zoonJob.setId(stringToObjectId(inputRequest.getId()));
        zoonJob.setJobName(inputRequest.getJobName());
        zoonJob.setLabel(inputRequest.getLabel());
        zoonJob.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        if (inputRequest.getPermissions() != null) {
            zoonJob.setPermissions(new java.util.ArrayList<>());
            for (SinergiaPermissionDTO permissionDTO : inputRequest.getPermissions()) {
                zoonJob.getPermissions().add(permissionMapper.inputRequestObj2DomainObj(permissionDTO));
            }
        } else {
            zoonJob.setPermissions(new java.util.ArrayList<>(0));
        }
        if (inputRequest.getActions() != null) {
            zoonJob.setActions(new java.util.ArrayList<>());
            for (SinergiaActionDTO actionDTO : inputRequest.getActions()) {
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
    public SinergiaJobDTO domainObj2InputRequestObj(SinergiaJob domainObject) {
        SinergiaJobDTO zoonJobDTO = new SinergiaJobDTO();
        zoonJobDTO.setId(objectIdToString(domainObject.getId()));
        zoonJobDTO.setJobName(domainObject.getJobName());
        zoonJobDTO.setLabel(domainObject.getLabel());
        zoonJobDTO.setEntityId(objectIdToString(domainObject.getEntityId()));
        if (domainObject.getPermissions() != null) {
            zoonJobDTO.setPermissions(new java.util.ArrayList<>());
            for (SinergiaPermission permission : domainObject.getPermissions()) {
                zoonJobDTO.getPermissions().add(permissionMapper.domainObj2InputRequestObj(permission));
            }
        } else {
            zoonJobDTO.setPermissions(new java.util.ArrayList<>(0));
        }
        if (domainObject.getActions() != null) {
            zoonJobDTO.setActions(new java.util.ArrayList<>());
            for (SinergiaAction action : domainObject.getActions()) {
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
