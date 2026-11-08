package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;

import static it.csa.sinergia.engine.infrastructure.mapper.MapperUtility.mapChildren;

@Slf4j
@Component
public class UserEntityDocumentMapper implements DomainObj2OutputObjMapper<UserModel, UserSinergiaDocument> {

    @Autowired
    private ProfileEntityDocumentMapper profileEntityDocumentMapper;

    @Override
    public UserSinergiaDocument domainObj2OutputObject(UserModel domain) {
        UserSinergiaDocument document = new UserSinergiaDocument();
        // FIX (Piero Geraci): in creazione l'id del domain model è null (viene generato da Mongo
        // al salvataggio); new ObjectId(null) lanciava "hexString can not be null" bloccando
        // la POST /api/users. Se assente, si genera qui un nuovo ObjectId.
        document.setId(domain.getId() != null ? new ObjectId(domain.getId()) : new ObjectId());
        document.setKeycloakId(domain.getKeycloakId());
        document.setTenantId(domain.getTenantId());
        document.setSearchable(domain.getSearchable());
        log.info("Domain Searchable :{} ", (domain.getSearchable()!=null && domain.getSearchable())?domain.getSearchable().toString():false);
        document.setEnabled(domain.getEnabled());
        document.setFirstName(domain.getFirstName());
        document.setLastName(domain.getLastName());
        document.setEmail(domain.getEmail());
        document.setUsername(domain.getUsername());
        document.setCreationUser(domain.getCreationUser());
        document.setCreationDate(domain.getCreationDate());
        document.setModificationDate(domain.getModificationDate());
        document.setModificationUser(domain.getModificationUser());
        document.setCancellationUser(domain.getCancellationUser());
        document.setCancellationDate(domain.getCancellationDate());
        document.setRoleList(domain.getRoles());
        if (domain.getProfiles() != null && !domain.getProfiles().isEmpty()) {
            document.setProfileList(
                    mapChildren(domain.getProfiles(), profileEntityDocumentMapper::domainObj2OutputObject)
            );
        }
        else {
            document.setProfileList(new ArrayList<>());
        }


        log.info("Document Searchable :{} ",document.getProfileList().toString());

        document.setDefaultProfile(domain.getDefaultProfile() != null ? profileEntityDocumentMapper.domainObj2OutputObject(domain.getDefaultProfile()): null);
        return document;
    }

    @Override
    public UserModel outputObj2DomainObj(UserSinergiaDocument entity) {
        UserModel userZoonModel = new UserModel();
        userZoonModel.setId(entity.getId().toString());
        userZoonModel.setKeycloakId(entity.getKeycloakId());
        userZoonModel.setTenantId(entity.getTenantId());
        userZoonModel.setSearchable(entity.getSearchable());
        userZoonModel.setEnabled(entity.getEnabled());
        userZoonModel.setFirstName(entity.getFirstName());
        userZoonModel.setLastName(entity.getLastName());
        userZoonModel.setEmail(entity.getEmail());
        userZoonModel.setUsername(entity.getUsername());
        userZoonModel.setCreationUser(entity.getCreationUser());
        userZoonModel.setCreationDate(entity.getCreationDate());
        userZoonModel.setCancellationUser(entity.getCancellationUser());
        userZoonModel.setCancellationDate(entity.getCancellationDate());
        userZoonModel.setModificationUser(entity.getModificationUser());
        userZoonModel.setModificationDate(entity.getModificationDate());
        userZoonModel.setRoles(entity.getRoleList());
        if (entity.getProfileList() != null && !entity.getProfileList().isEmpty()) {
            userZoonModel.setProfiles(
                    mapChildren(entity.getProfileList(), profileEntityDocumentMapper::outputObj2DomainObj)
            );
        }
        else {
            userZoonModel.setProfiles(new ArrayList<>());
        }
        userZoonModel.setDefaultProfile(entity.getDefaultProfile() != null ? profileEntityDocumentMapper.outputObj2DomainObj(entity.getDefaultProfile()) : null);
        log.info("userZoonModel Searchable :{} ",userZoonModel.getSearchable().toString());
        return userZoonModel;
    }
}
