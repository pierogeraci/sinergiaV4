package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaApplicationRole;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaApplicationRoleDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class SinergiaApplicationRoleMapper implements InputObj2DomainObjMapper<SinergiaApplicationRoleDTO, SinergiaApplicationRole> {

    private final SinergiaJobMapper zoonJobMapper;

    public SinergiaApplicationRoleMapper(SinergiaJobMapper zoonJobMapper) {
        this.zoonJobMapper = zoonJobMapper;
    }

    @Override
    public SinergiaApplicationRole inputRequestObj2DomainObj(SinergiaApplicationRoleDTO inputRequest) {
        SinergiaApplicationRole zoonApplicationRole = new SinergiaApplicationRole();
        zoonApplicationRole.setId(stringToObjectId(inputRequest.getId()));
        zoonApplicationRole.setParentId(stringToObjectId(inputRequest.getParentId()));
        zoonApplicationRole.setRoleName(inputRequest.getRoleName());
        zoonApplicationRole.setDescription(inputRequest.getDescription());
        if (inputRequest.getSinergiaJobs() != null) {
            zoonApplicationRole.setSinergiaJobs(
                    new java.util.ArrayList<>(
                            inputRequest.getSinergiaJobs().stream()
                                    .map(zoonJobMapper::inputRequestObj2DomainObj)
                                    .toList())
            );
        } else {
            zoonApplicationRole.setSinergiaJobs(new java.util.ArrayList<>());
        }

        return zoonApplicationRole;
    }

    @Override
    public SinergiaApplicationRoleDTO domainObj2InputRequestObj(SinergiaApplicationRole domainObject) {
        SinergiaApplicationRoleDTO zoonApplicationRoleDTO = new SinergiaApplicationRoleDTO();
        zoonApplicationRoleDTO.setId(objectIdToString(domainObject.getId()));
        zoonApplicationRoleDTO.setParentId(objectIdToString(domainObject.getParentId()));
        zoonApplicationRoleDTO.setRoleName(domainObject.getRoleName());
        zoonApplicationRoleDTO.setDescription(domainObject.getDescription());
        zoonApplicationRoleDTO.setCreationDate(domainObject.getCreationDate());
        zoonApplicationRoleDTO.setModificationDate(domainObject.getModificationDate());
        if (domainObject.getSinergiaJobs() != null) {
            zoonApplicationRoleDTO.setSinergiaJobs(
                    new java.util.ArrayList<>(
                            domainObject.getSinergiaJobs().stream()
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
