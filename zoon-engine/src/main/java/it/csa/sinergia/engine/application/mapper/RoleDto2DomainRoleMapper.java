package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.RoleDto;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class RoleDto2DomainRoleMapper implements InputObj2DomainObjMapper<RoleDto, RoleModel> {

    @Autowired
    private UserDto2DomainUserMapper userDto2DomainUserMapper;

    @Override
    public RoleModel inputRequestObj2DomainObj(RoleDto inputRequest) {
        if (inputRequest == null) {
            return null;
        }
        RoleModel model = new RoleModel();
        model.setId(inputRequest.getId());
        model.setName(inputRequest.getName());
        model.setLabel(!StringUtils.isBlank(inputRequest.getLabel()) ? inputRequest.getLabel() : "");
        model.setEnabled(inputRequest.getEnabled());
        model.setSearchable(inputRequest.getSearchable());
        model.setApplicationRoleKey(inputRequest.getApplicationRoleKey());
        model.setApplicationRoleName(inputRequest.getApplicationRoleName());
        model.setAssociatedGroupId(inputRequest.getAssociatedGroupId());
        model.setKeycloakId(inputRequest.getKeycloakId());
        model.setAssociatedGroupName(inputRequest.getAssociatedGroupName());
        model.setCreationUser(inputRequest.getCreationUser());
        model.setModificationDate(inputRequest.getModificationDate());
        model.setModificationUser(inputRequest.getModificationUser());
        model.setCreationDate(inputRequest.getCreationDate());
        model.setCancellationDate(inputRequest.getCancellationDate());
        model.setCancellationUser(inputRequest.getCancellationUser());

        return model;
    }

    @Override
    public RoleDto domainObj2InputRequestObj(RoleModel domain) {
        if (domain == null) {
            return null;
        }
        RoleDto dto = new RoleDto();
        dto.setId(domain.getId());
        dto.setName(domain.getName());
        dto.setLabel(!StringUtils.isBlank(domain.getLabel()) ? domain.getLabel() : "");
        dto.setEnabled(domain.getEnabled());
        dto.setSearchable(domain.getSearchable());
        dto.setApplicationRoleKey(domain.getApplicationRoleKey());
        dto.setApplicationRoleName(domain.getApplicationRoleName());
        dto.setAssociatedGroupId(domain.getAssociatedGroupId());
        dto.setKeycloakId(domain.getKeycloakId());
        dto.setAssociatedGroupName(domain.getAssociatedGroupName());
        dto.setCreationUser(domain.getCreationUser());
        dto.setCreationDate(domain.getCreationDate());
        dto.setModificationUser(domain.getModificationUser());
        dto.setModificationDate(domain.getModificationDate());
        dto.setCancellationUser(domain.getCancellationUser());
        dto.setCancellationDate(domain.getCancellationDate());
        return dto;

    }


}
