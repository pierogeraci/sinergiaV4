package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.ZoonProfileModel;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ProfileDto;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class ProfileDto2DomainProfileMapper implements InputObj2DomainObjMapper<ProfileDto, ZoonProfileModel> {

    @Override
    public ZoonProfileModel inputRequestObj2DomainObj(ProfileDto inputRequest) {
        if (inputRequest == null) {
            return null;
        }
        ZoonProfileModel model = new ZoonProfileModel();
        model.setId(stringToObjectId(inputRequest.getId()));
        model.setName(inputRequest.getName());
        model.setUserId(stringToObjectId(inputRequest.getUserId()));
        model.setRoleId(stringToObjectId(inputRequest.getRoleId()));
        model.setRoleName(inputRequest.getRoleName());
        model.setUserFullName(inputRequest.getUserFullName());
        model.setEmail(inputRequest.getEmail());
        model.setLabel(inputRequest.getLabel());
        model.setCreationUser(inputRequest.getCreationUser());
        model.setModificationDate(inputRequest.getModificationDate());
        model.setModificationUser(inputRequest.getModificationUser());
        model.setCreationDate(inputRequest.getCreationDate());
        model.setCancellationDate(inputRequest.getCancellationDate());
        model.setCancellationUser(inputRequest.getCancellationUser());
        model.setEndDate(inputRequest.getEndDate());
        model.setEnabled(inputRequest.getEnabled());
        model.setSearchable(inputRequest.getSearchable());
        return model;    }

    @Override
    public ProfileDto domainObj2InputRequestObj(ZoonProfileModel domain) {
        if (domain == null) {
            return null;
        }
        ProfileDto dto = new ProfileDto();
        dto.setId(objectIdToString(domain.getId()));
        dto.setName(domain.getName());
        dto.setUserId(objectIdToString(domain.getUserId()));
        dto.setRoleId(objectIdToString(domain.getRoleId()));
        dto.setRoleName(domain.getRoleName());
        dto.setUserFullName(domain.getUserFullName());
        dto.setEmail(domain.getEmail());
        dto.setLabel(domain.getLabel());
        dto.setCreationUser(domain.getCreationUser());
        dto.setCreationDate(domain.getCreationDate());
        dto.setModificationUser(domain.getModificationUser());
        dto.setModificationDate(domain.getModificationDate());
        dto.setCancellationUser(domain.getCancellationUser());
        dto.setCancellationDate(domain.getCancellationDate());
        dto.setEndDate(domain.getEndDate());
        dto.setEnabled(domain.getEnabled());
        dto.setSearchable(domain.getSearchable());
        return dto;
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
