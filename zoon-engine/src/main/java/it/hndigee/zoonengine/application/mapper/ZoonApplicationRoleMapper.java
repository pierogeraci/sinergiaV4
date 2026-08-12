package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.ZoonApplicationRole;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonApplicationRoleDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class ZoonApplicationRoleMapper implements InputObj2DomainObjMapper<ZoonApplicationRoleDTO, ZoonApplicationRole> {

    private final ZoonJobMapper zoonJobMapper;

    public ZoonApplicationRoleMapper(ZoonJobMapper zoonJobMapper) {
        this.zoonJobMapper = zoonJobMapper;
    }

    @Override
    public ZoonApplicationRole inputRequestObj2DomainObj(ZoonApplicationRoleDTO inputRequest) {
        ZoonApplicationRole zoonApplicationRole = new ZoonApplicationRole();
        zoonApplicationRole.setId(stringToObjectId(inputRequest.getId()));
        zoonApplicationRole.setParentId(stringToObjectId(inputRequest.getParentId()));
        zoonApplicationRole.setRoleName(inputRequest.getRoleName());
        zoonApplicationRole.setDescription(inputRequest.getDescription());
        if (inputRequest.getZoonJobs() != null) {
            zoonApplicationRole.setZoonJobs(
                    new java.util.ArrayList<>(
                            inputRequest.getZoonJobs().stream()
                                    .map(zoonJobMapper::inputRequestObj2DomainObj)
                                    .toList())
            );
        } else {
            zoonApplicationRole.setZoonJobs(new java.util.ArrayList<>());
        }

        return zoonApplicationRole;
    }

    @Override
    public ZoonApplicationRoleDTO domainObj2InputRequestObj(ZoonApplicationRole domainObject) {
        ZoonApplicationRoleDTO zoonApplicationRoleDTO = new ZoonApplicationRoleDTO();
        zoonApplicationRoleDTO.setId(objectIdToString(domainObject.getId()));
        zoonApplicationRoleDTO.setParentId(objectIdToString(domainObject.getParentId()));
        zoonApplicationRoleDTO.setRoleName(domainObject.getRoleName());
        zoonApplicationRoleDTO.setDescription(domainObject.getDescription());
        zoonApplicationRoleDTO.setCreationDate(domainObject.getCreationDate());
        zoonApplicationRoleDTO.setModificationDate(domainObject.getModificationDate());
        if (domainObject.getZoonJobs() != null) {
            zoonApplicationRoleDTO.setZoonJobs(
                    new java.util.ArrayList<>(
                            domainObject.getZoonJobs().stream()
                                    .map(zoonJobMapper::domainObj2InputRequestObj)
                                    .toList())
            );
        }
        return zoonApplicationRoleDTO;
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
