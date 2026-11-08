package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.application.mapper.InputObj2DomainObjMapper;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.GroupDto;

import java.util.*;

import org.keycloak.representations.idm.GroupRepresentation;
import org.springframework.stereotype.Component;


import static it.csa.sinergia.engine.infrastructure.mapper.MapperUtility.mapChildren;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.*;

@Component
public class GroupDtoToKeycloakMapper  implements InputObj2DomainObjMapper<GroupDto, GroupRepresentation> {

    @Override
    public GroupRepresentation inputRequestObj2DomainObj(GroupDto entity) {
        GroupRepresentation group = new GroupRepresentation();

        if (entity.getId() != null) {
            group.setId(entity.getKeycloakId());
        }

        group.setName(entity.getName());
        group.setParentId(entity.getParentId());
        
        group.setSubGroups(new ArrayList<>());
        group.setClientRoles(new HashMap<>());

        if (entity.getChildrenGroups() != null && !entity.getChildrenGroups().isEmpty()) {
            group.setSubGroups(
                    mapChildren(entity.getChildrenGroups(), this::inputRequestObj2DomainObj)
            );
        }


        group.setSubGroups(new ArrayList<>());
        if (entity.getChildrenGroups() != null && !entity.getChildrenGroups().isEmpty()) {
            group.setSubGroups(
                    mapChildren(entity.getChildrenGroups(), this::inputRequestObj2DomainObj)
            );
        }
        group.setName(entity.getName());
        group.setParentId(entity.getParentId());
        group.setSubGroupCount((long)entity.getChildrenGroups().size());

        group.setAttributes(Map.of(
                SEARCHABLE_FIELD, Collections.singletonList(String.valueOf(entity.isSearchable())),
                ENABLED_FIELD, Collections.singletonList(String.valueOf(entity.isEnabled())),
                LAST_MODIFIED_AUTHOR_FIELD,Collections.singletonList(String.valueOf(entity.getModificationUser())),
                LAST_MODIFIED_DATE_FIELD,Collections.singletonList(String.valueOf(entity.getModificationDate())),
                CREATOR_FIELD,Collections.singletonList(String.valueOf(entity.getCreationUser())),
                CREATION_DATE_FIELD,Collections.singletonList(String.valueOf(entity.getCreationDate()))

                ));

        return group;
    }

    @Override
    public GroupDto domainObj2InputRequestObj(GroupRepresentation domainObject) {
        GroupDto groupDto = new GroupDto();
        groupDto.setId(domainObject.getId());
        groupDto.setSearchable(!domainObject.getAttributes().get(SEARCHABLE_FIELD).isEmpty());
        groupDto.setEnabled(!domainObject.getAttributes().get(ENABLED_FIELD).isEmpty());

        groupDto.setName(domainObject.getName());
        groupDto.setKeycloakId(domainObject.getId());
        groupDto.setParentId(domainObject.getParentId());
        groupDto.setModificationUser(!domainObject.getAttributes().get(LAST_MODIFIED_AUTHOR_FIELD).isEmpty()
        ? domainObject.getAttributes().get(LAST_MODIFIED_AUTHOR_FIELD).get(0) : "");
        groupDto.setCreationUser(!domainObject.getAttributes().get(CREATOR_FIELD).isEmpty()
                ? domainObject.getAttributes().get(CREATOR_FIELD).get(0) : "");
        groupDto.setCreationDate(!domainObject.getAttributes().get(CREATION_DATE_FIELD).isEmpty()
                ? new Date(domainObject.getAttributes().get(CREATION_DATE_FIELD).get(0)) : new Date());
        groupDto.setModificationDate(!domainObject.getAttributes().get(LAST_MODIFIED_DATE_FIELD).isEmpty()
                ? new Date(domainObject.getAttributes().get(LAST_MODIFIED_DATE_FIELD).get(0)) : new Date());

        groupDto.setChildrenGroups(new ArrayList<>());
        groupDto.setChildrenRoles(new ArrayList<>());
        if (domainObject.getSubGroups() != null && !domainObject.getSubGroups().isEmpty()) {
            groupDto.setChildrenGroups(
                    mapChildren(domainObject.getSubGroups(), this::domainObj2InputRequestObj)
            );
        }


        return groupDto;
    }

}