package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.GroupDto;
import org.springframework.stereotype.Component;

import static it.csa.sinergia.engine.infrastructure.mapper.MapperUtility.mapChildren;

@Component
public class GroupDto2DomainGroupMapper implements InputObj2DomainObjMapper<GroupDto, GroupModel> {


    private final RoleDto2DomainRoleMapper roleDto2DomainRoleMapper;

    public GroupDto2DomainGroupMapper(RoleDto2DomainRoleMapper roleDto2DomainRoleMapper) {
        this.roleDto2DomainRoleMapper = roleDto2DomainRoleMapper;
    }

    @Override
    public GroupModel inputRequestObj2DomainObj(GroupDto inputRequest) {
        if (inputRequest == null) {
            return null;
        }
        GroupModel model = new GroupModel();
        model.setId(String.valueOf(inputRequest.getId()));
        model.setEnabled(inputRequest.isEnabled());
        model.setSearchable(inputRequest.isSearchable());
        model.setName(inputRequest.getName());
        model.setTenantId(inputRequest.getTenantId());
        model.setParentId(inputRequest.getParentId());
        model.setLabel(inputRequest.getLabel());
        model.setCreationUser(inputRequest.getCreationUser());
        model.setModificationDate(inputRequest.getModificationDate());
        model.setModificationUser(inputRequest.getModificationUser());
        model.setCreationDate(inputRequest.getCreationDate());
        model.setCancellationDate(inputRequest.getCancellationDate());
        model.setCancellationUser(inputRequest.getCancellationUser());
        model.setKeycloakId(inputRequest.getKeycloakId());
        if (inputRequest.getChildrenGroups() != null && !inputRequest.getChildrenGroups().isEmpty()) {
            model.setChildrenGroups(
                    mapChildren(inputRequest.getChildrenGroups(), this::inputRequestObj2DomainObj)
            );
        }
        if (inputRequest.getChildrenRoles() != null && !inputRequest.getChildrenRoles().isEmpty()) {
            model.setChildrenRoles(
                    mapChildren(inputRequest.getChildrenRoles(), roleDto2DomainRoleMapper::inputRequestObj2DomainObj)
            );
        }
        return model;
    }

    @Override
    public GroupDto domainObj2InputRequestObj(GroupModel domainObject) {
        if (domainObject == null) {
            return null;
        }
        GroupDto dto = new GroupDto();
        dto.setId(domainObject.getId());
        dto.setContainerGroup(domainObject.getContainerGroup());
        dto.setEnabled(domainObject.isEnabled());
        dto.setSearchable(domainObject.isSearchable());
        dto.setName(domainObject.getName());
        dto.setParentId(domainObject.getParentId());
        dto.setTenantId(domainObject.getTenantId());
        dto.setLabel(domainObject.getLabel());
        dto.setCreationUser(domainObject.getCreationUser());
        dto.setCreationDate(domainObject.getCreationDate());
        dto.setModificationUser(domainObject.getModificationUser());
        dto.setModificationDate(domainObject.getModificationDate());
        dto.setCancellationUser(domainObject.getCancellationUser());
        dto.setCancellationDate(domainObject.getCancellationDate());
        dto.setKeycloakId(domainObject.getKeycloakId());
        if (domainObject.getChildrenGroups() != null && !domainObject.getChildrenGroups().isEmpty()) {
            dto.setChildrenGroups(
                    mapChildren(domainObject.getChildrenGroups(), this::domainObj2InputRequestObj));
        }
        if (domainObject.getChildrenRoles() != null && !domainObject.getChildrenRoles().isEmpty()) {
            dto.setChildrenRoles(
                    mapChildren(domainObject.getChildrenRoles(), roleDto2DomainRoleMapper::domainObj2InputRequestObj));
        }
        return dto;
    }
}
