package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.UserDto;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.stream.Collectors;

@Slf4j
@Component
public class UserDto2DomainUserMapper implements InputObj2DomainObjMapper<UserDto, UserModel> {

    @Autowired
    private ProfileDto2DomainProfileMapper profileDto2DomainProfileMapper;

    @Override
    public UserModel inputRequestObj2DomainObj(UserDto dto) {

        if (dto == null) {
            return null;
        }
        UserModel zum = new UserModel();
        zum.setEmail(dto.getEmail());
        zum.setEnabled(dto.getEnabled());
        zum.setId(dto.getId());
        zum.setLastName(dto.getLastName());
        zum.setFirstName(dto.getFirstName());
        zum.setEnabled(dto.getEnabled());
        zum.setTenantId(dto.getTenantId());
        log.info("Mapped tenantId: {}", dto.getTenantId());
        zum.setSearchable(dto.getSearchable());
        log.info("Mapped searchable: {}", dto.getSearchable());
        zum.setUsername(dto.getUsername());
        zum.setRoles(dto.getRoleList() != null ? dto.getRoleList().stream().map(ObjectId::new).toList() : new ArrayList<>(0));
        zum.setProfiles(dto.getProfileList() != null ? dto.getProfileList().stream().map(
                        profile -> profileDto2DomainProfileMapper.inputRequestObj2DomainObj(profile))
                .collect(Collectors.toList()) : new ArrayList<>(0));
        zum.setDefaultProfile(dto.getDefaultProfile() != null ? profileDto2DomainProfileMapper.inputRequestObj2DomainObj(dto.getDefaultProfile()) : null);
        zum.setKeycloakId(dto.getKeycloakId());
        zum.setModificationUser(dto.getModificationUser());
        zum.setModificationDate(dto.getModificationDate());
        zum.setCancellationUser(dto.getCancellationUser());
        zum.setCancellationDate(dto.getCancellationDate());
        zum.setCreationUser(dto.getCreationUser());
        zum.setCreationDate(dto.getCreationDate());
        zum.setPassword(dto.getPassword());
        return zum;
    }

    @Override
    public UserDto domainObj2InputRequestObj(UserModel model) {
        if (model == null) {
            return null;
        }
        return UserDto.builder().
                id(model.getId()).
                keycloakId(model.getKeycloakId()).
                tenantId(model.getTenantId()).
                email(model.getEmail()).
                firstName(model.getFirstName()).
                lastName(model.getLastName()).
                enabled(model.getEnabled()).
                searchable(model.getSearchable()).
                username(model.getUsername()).
                roleList(model.getRoles() != null ? model.getRoles().stream().map(ObjectId::toHexString).toList() : new ArrayList<>(0)).
                profileList(model.getProfiles() != null ? model.getProfiles().stream().map(
                                profile -> profileDto2DomainProfileMapper.domainObj2InputRequestObj(profile))
                        .collect(Collectors.toList()) : new ArrayList<>(0)).
                defaultProfile(model.getDefaultProfile() != null ? profileDto2DomainProfileMapper.domainObj2InputRequestObj(model.getDefaultProfile()) : null).
                creationDate(model.getCreationDate()).
                modificationDate(model.getModificationDate()).
                cancellationDate(model.getCancellationDate()).
                creationUser(model.getCreationUser()).
                cancellationUser(model.getCancellationUser()).
                modificationUser(model.getModificationUser()).
                password(model.getPassword()).
                build();
    }
}
