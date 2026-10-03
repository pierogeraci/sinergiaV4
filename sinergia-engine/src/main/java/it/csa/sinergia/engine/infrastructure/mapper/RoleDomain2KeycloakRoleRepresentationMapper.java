package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.RoleModel;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.keycloak.representations.idm.RoleRepresentation;
import org.springframework.stereotype.Component;

import java.util.Date;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.*;

@Component
public class RoleDomain2KeycloakRoleRepresentationMapper implements DomainObj2OutputObjMapper<RoleModel, RoleRepresentation> {

    @Override
    public RoleRepresentation domainObj2OutputObject(RoleModel domain) {
        if (domain == null) {
            return null;
        }
        RoleRepresentation roleRep = new RoleRepresentation();
        roleRep.setId(domain.getKeycloakId());
        roleRep.setName(domain.getName());
        roleRep.singleAttribute(LABEL_FIELD, !StringUtils.isBlank(domain.getLabel()) ? domain.getLabel() : "");
        roleRep.singleAttribute(ENABLED_FIELD, domain.getEnabled() + "");
        roleRep.singleAttribute(SEARCHABLE_FIELD, domain.getSearchable() + "");
        roleRep.singleAttribute(APPLICATION_ROLE_KEY_FIELD, !StringUtils.isBlank(domain.getApplicationRoleKey()) ? domain.getApplicationRoleKey() : "");
        roleRep.singleAttribute(APPLICATION_ROLE_NAME_FIELD, !StringUtils.isBlank(domain.getApplicationRoleName()) ? domain.getApplicationRoleName() : "");
        roleRep.singleAttribute(ASSOCIATED_GROUP_ID_FIELD, !StringUtils.isBlank(domain.getAssociatedGroupId()) ? domain.getAssociatedGroupId() : "");
        roleRep.singleAttribute(ASSOCIATED_GROUP_NAME_FIELD, !StringUtils.isBlank(domain.getAssociatedGroupName()) ? domain.getAssociatedGroupName() : "");
        return roleRep;
    }

    @Override
    public RoleModel outputObj2DomainObj(RoleRepresentation outputObject) {
        if (outputObject == null) {
            return null;
        }
        RoleModel model = new RoleModel();
        model.setId(new ObjectId(new Date()).toString());
        model.setKeycloakId(outputObject.getId());
        model.setName(outputObject.getName());
        if (outputObject.getAttributes() == null || outputObject.getAttributes().isEmpty()) {
            model.setLabel("");
            model.setEnabled(false);
            model.setSearchable(false);
            model.setApplicationRoleKey("");
            model.setApplicationRoleName("");
            model.setAssociatedGroupId("");
            model.setAssociatedGroupName("");
        } else {
            model.setLabel(!outputObject.getAttributes().get(LABEL_FIELD).isEmpty() ? outputObject.getAttributes().get(LABEL_FIELD).get(0) : "");
            model.setEnabled(!outputObject.getAttributes().get(ENABLED_FIELD).isEmpty() && Boolean.parseBoolean(outputObject.getAttributes().get(ENABLED_FIELD).get(0)));
            model.setSearchable(!outputObject.getAttributes().get(SEARCHABLE_FIELD).isEmpty() && Boolean.parseBoolean(outputObject.getAttributes().get(SEARCHABLE_FIELD).get(0)));
            model.setApplicationRoleKey(!outputObject.getAttributes().get(APPLICATION_ROLE_KEY_FIELD).isEmpty() ? outputObject.getAttributes().get(APPLICATION_ROLE_KEY_FIELD).get(0) : "");
            model.setApplicationRoleName(!outputObject.getAttributes().get(APPLICATION_ROLE_NAME_FIELD).isEmpty() ? outputObject.getAttributes().get(APPLICATION_ROLE_NAME_FIELD).get(0) : "");
            model.setAssociatedGroupId(!outputObject.getAttributes().get(ASSOCIATED_GROUP_ID_FIELD).isEmpty() ? outputObject.getAttributes().get("associatedGroupId").get(0) : "");
            model.setAssociatedGroupName(!outputObject.getAttributes().get(ASSOCIATED_GROUP_NAME_FIELD).isEmpty() ? outputObject.getAttributes().get("associatedGroupName").get(0) : "");
        }
        return model;
    }

}
