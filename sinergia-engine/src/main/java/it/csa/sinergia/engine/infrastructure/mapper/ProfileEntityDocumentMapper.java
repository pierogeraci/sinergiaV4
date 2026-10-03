package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class ProfileEntityDocumentMapper implements DomainObj2OutputObjMapper<SinergiaProfileModel, ProfileDocument> {

    @Override
    public ProfileDocument domainObj2OutputObject(SinergiaProfileModel domain) {
        ProfileDocument document = new ProfileDocument();
        if (domain.getId() != null) {
            document.setId(domain.getId());
        } else {
            document.setId(new ObjectId());
        }
        document.setName(domain.getName());
        document.setRoleName(domain.getRoleName());
        document.setUserFullName(domain.getUserFullName());
        document.setEmail(domain.getEmail());
        document.setRoleId(domain.getRoleId());
        document.setLabel(domain.getLabel());
        document.setUserId(domain.getUserId());
        document.setCreationDate(domain.getCreationDate());
        document.setModificationDate(domain.getModificationDate());
        document.setCancellationDate(domain.getCancellationDate());
        document.setEndDate(domain.getEndDate());
        document.setCreationUser(domain.getCreationUser());
        document.setModificationUser(domain.getModificationUser());
        document.setCancellationUser(domain.getCancellationUser());
        document.setEnabled(domain.getEnabled());
        document.setSearchable(domain.getSearchable());
        return document;
    }

    @Override
    public SinergiaProfileModel outputObj2DomainObj(ProfileDocument entity) {
        SinergiaProfileModel model = new SinergiaProfileModel();
        if (entity.getId() != null) {
            model.setId(entity.getId());
        }
        model.setName(entity.getName());
        model.setRoleName(entity.getRoleName());
        model.setLabel(entity.getLabel());
        model.setRoleId(entity.getRoleId());
        model.setUserFullName(entity.getUserFullName());
        model.setEmail(entity.getEmail());
        model.setUserId(entity.getUserId());
        model.setCreationDate(entity.getCreationDate());
        model.setModificationDate(entity.getModificationDate());
        model.setCancellationDate(entity.getCancellationDate());
        model.setEndDate(entity.getEndDate());
        model.setCreationUser(entity.getCreationUser());
        model.setModificationUser(entity.getModificationUser());
        model.setCancellationUser(entity.getCancellationUser());
        model.setEnabled(entity.getEnabled());
        model.setSearchable(entity.getSearchable());
        return model;
    }
}
