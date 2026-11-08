package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.GroupModel;
import java.util.*;

import org.apache.commons.lang3.StringUtils;
import org.keycloak.representations.idm.GroupRepresentation;
import org.springframework.stereotype.Component;



import static it.csa.sinergia.engine.infrastructure.mapper.MapperUtility.mapChildren;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.*;

@Component
public class GroupDomain2KeycloakGroupRepresentationMapper implements DomainObj2OutputObjMapper<GroupModel, GroupRepresentation> {




    @Override
    public GroupRepresentation domainObj2OutputObject(GroupModel domain) {
        if (domain == null) {
            return null;
        }
        GroupRepresentation groupRep = new GroupRepresentation();
        groupRep.setId(domain.getKeycloakId());
        groupRep.setParentId(domain.getParentId());
        groupRep.setName(domain.getName());
        groupRep.setSubGroups(new ArrayList<>());
        groupRep.setClientRoles(new HashMap<>());
        if (domain.isSearchable()) {
            groupRep.singleAttribute(SEARCHABLE_FIELD, domain.isSearchable()+"");
        } else {
            groupRep.singleAttribute(SEARCHABLE_FIELD, "false");

        }

        if (domain.isEnabled()) {
            groupRep.singleAttribute(ENABLED_FIELD, domain.isEnabled()+"");
        } else {
            groupRep.singleAttribute(ENABLED_FIELD, "false");

        }


            //groupRep.setSubGroups(new ArrayList<>());

        /* --- ricorsione sui figli --- */
        if (domain.getChildrenGroups() != null && !domain.getChildrenGroups().isEmpty()) {
            groupRep.setSubGroups(
                    mapChildren(domain.getChildrenGroups(), this::domainObj2OutputObject)
            );
        }




        return groupRep;
    }

    @Override
    public GroupModel outputObj2DomainObj(GroupRepresentation outputObject) {
        if (outputObject == null) {
            return null;
        }

        GroupModel model = new GroupModel();
        model.setId(outputObject.getId());
        model.setName(outputObject.getName());
        model.setParentId(outputObject.getParentId());
        model.setSearchable((outputObject.getAttributes() != null) &&
                !StringUtils.isBlank(outputObject.getAttributes().get(SEARCHABLE_FIELD).toString())
                && Boolean.parseBoolean(outputObject.getAttributes().get(SEARCHABLE_FIELD).toString()));
        model.setEnabled((outputObject.getAttributes() != null) &&
                !StringUtils.isBlank(outputObject.getAttributes().get(ENABLED_FIELD).toString())
                && Boolean.parseBoolean(outputObject.getAttributes().get(ENABLED_FIELD).toString()));        model.setKeycloakId(outputObject.getId());
        model.setChildrenRoles(new ArrayList<>());
        if (outputObject.getSubGroups() != null && !outputObject.getSubGroups().isEmpty()) {
            model.setChildrenGroups(
                    mapChildren(outputObject.getSubGroups(), this::outputObj2DomainObj)
            );
        }  else {
            model.setChildrenGroups(new ArrayList<>());
        }
        model.setParentId(outputObject.getParentId());

        return model;

    }



}
