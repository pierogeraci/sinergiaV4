package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.RoleModel;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.keycloak.representations.idm.RoleRepresentation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RoleSinergiaDocument;

import java.io.IOException;
import java.util.Date;

@Component
public class RoleEntityDocumentMapper implements DomainObj2OutputObjMapper<RoleModel, RoleSinergiaDocument> {

    @Autowired
    private UserEntityDocumentMapper userEntityDocumentMapper;

    @SneakyThrows
    @Override
    public RoleSinergiaDocument domainObj2OutputObject(RoleModel domain) {
        RoleSinergiaDocument rzd = new RoleSinergiaDocument();
        if (domain.getId() != null && !domain.getId().isBlank() && !domain.getId().equals("null")) {
            rzd.setId(new ObjectId(domain.getId()));
        } else {
            rzd.setId(new ObjectId());
        }
        rzd.setKeycloakId(domain.getKeycloakId());
        rzd.setName(domain.getName());
        rzd.setLabel(!StringUtils.isBlank(domain.getLabel()) ? domain.getLabel() : "");
        rzd.setEnabled(domain.getEnabled());
        rzd.setSearchable(domain.getSearchable());
        rzd.setApplicationRoleKey(domain.getApplicationRoleKey());
        rzd.setApplicationRoleName(domain.getApplicationRoleName());
        rzd.setAssociatedGroupId(domain.getAssociatedGroupId());
        rzd.setAssociatedGroupName(domain.getAssociatedGroupName());
        rzd.setCreationUser(domain.getCreationUser());
        rzd.setCreationDate(domain.getCreationDate());
        rzd.setModificationUser(domain.getModificationUser());
        rzd.setModificationDate(domain.getModificationDate());
        rzd.setCancellationUser(domain.getCancellationUser());
        rzd.setCancellationDate(domain.getCancellationDate());
        if (domain.getUsers() != null) {
            rzd.setUsers(domain.getUsers().stream().map(userEntityDocumentMapper::domainObj2OutputObject).toList());
        } else {
            rzd.setUsers(new java.util.ArrayList<>());
        }
        return rzd;
    }

    @Override
    public RoleModel outputObj2DomainObj(RoleSinergiaDocument entity) {
        RoleModel model = new RoleModel();
        model.setId(entity.getId().toString());
        model.setKeycloakId(entity.getKeycloakId());
        model.setName(entity.getName());
        model.setLabel(!StringUtils.isBlank(entity.getLabel()) ? entity.getLabel() : "");
        model.setEnabled(entity.getEnabled());
        model.setSearchable(entity.getSearchable());
        model.setApplicationRoleKey(entity.getApplicationRoleKey());
        model.setApplicationRoleName(entity.getApplicationRoleName());
        model.setAssociatedGroupId(entity.getAssociatedGroupId());
        model.setAssociatedGroupName(entity.getAssociatedGroupName());
        model.setCreationUser(entity.getCreationUser());
        model.setCreationDate(entity.getCreationDate());
        model.setModificationUser(entity.getModificationUser());
        model.setModificationDate(entity.getModificationDate());
        model.setCancellationUser(entity.getCancellationUser());
        model.setCancellationDate(entity.getCancellationDate());
        if (entity.getUsers() != null) {
            model.setUsers(entity.getUsers().stream().map(userEntityDocumentMapper::outputObj2DomainObj).toList());
        }
        return model;
    }
}
