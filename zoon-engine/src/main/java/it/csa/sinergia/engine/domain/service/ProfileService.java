package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.event.UserOperationType;
import it.csa.sinergia.engine.domain.event.SinergiaProfileEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.domain.utils.Operation;
import it.csa.sinergia.engine.infrastructure.mapper.ProfileEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.USERNAME_NOT_FOUND_LABEL;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_PROFILE_COLLECTION;

@RequiredArgsConstructor
@Slf4j
public class ProfileService implements ProfileManagementInterface {

    private final MongoDbAdapter<ProfileDocument> mongoDbAdapter;
    private final ProfileEntityDocumentMapper profileEntityDocumentMapper;
    private final EventHandler eventOutputPort;

    @Override
    public SinergiaProfileModel getProfileById(String profileId, String tenantId) {
        if (StringUtils.isBlank(profileId)) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        ProfileDocument userById = mongoDbAdapter.findById(new ObjectId(profileId), tenantId, ZOON_PROFILE_COLLECTION, ProfileDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("Profilo con ID " + profileId + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE));
        return profileEntityDocumentMapper.outputObj2DomainObj(userById);
    }

    @Override
    public SinergiaProfileModel createProfile(SinergiaProfileModel profileModel, String tenantId, String username) {
        if (profileModel == null) {
            throw new IllegalArgumentException(ILLEGAL_ARGUMENT_CREATING_USER_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(profileModel.getRoleName()) || StringUtils.isBlank(profileModel.getUserFullName())) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (profileModel.getRoleId() == null || profileModel.getUserId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        setAuditData(profileModel, Operation.CREATE, username);
        ProfileDocument profileDocument = profileEntityDocumentMapper.domainObj2OutputObject(profileModel);
        profileDocument.setTenantId(tenantId);
        ProfileDocument save = mongoDbAdapter.save(profileDocument, tenantId, ZOON_PROFILE_COLLECTION);
        SinergiaProfileModel model = profileEntityDocumentMapper.outputObj2DomainObj(save);
        publishZoonProfileEvent(this, model, UserOperationType.CREATE, tenantId);
        return model;
    }

    @Override
    public SinergiaProfileModel findByUserIdAndRoleId(String userId, String roleId, String tenantId) {
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        ProfileDocument profileDocument = mongoDbAdapter.findDocumentByMultiFieldEqualsTo("userId", new ObjectId(userId), "roleId", new ObjectId(roleId), tenantId, ZOON_PROFILE_COLLECTION, ProfileDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("Profilo con User ID " + userId + " e Role ID " + roleId + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE));

        return profileEntityDocumentMapper.outputObj2DomainObj(profileDocument);
    }

    @Override
    public List<SinergiaProfileModel> getProfileByRoleId(String roleId, String tenantId) {
        if (StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        List<ProfileDocument> profileList = mongoDbAdapter.findDocumentListByFieldEqualsTo("roleId", new ObjectId(roleId), tenantId, ZOON_PROFILE_COLLECTION, ProfileDocument.class);
        return profileList.stream().map(profileEntityDocumentMapper::outputObj2DomainObj).toList();
    }

    @Override
    public List<SinergiaProfileModel> getProfileByUserId(String userId, String tenantId) {
        if (StringUtils.isBlank(userId)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        List<ProfileDocument> profileList = mongoDbAdapter.findDocumentListByFieldEqualsTo("userId", new ObjectId(userId), tenantId, ZOON_PROFILE_COLLECTION, ProfileDocument.class);
        return profileList.stream().map(profileEntityDocumentMapper::outputObj2DomainObj).toList();

    }

    @Override
    public List<SinergiaProfileModel> getAllProfiles(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        List<ProfileDocument> profileList = mongoDbAdapter.findAll(tenantId, ZOON_PROFILE_COLLECTION, ProfileDocument.class);
        return profileList.stream().map(profileEntityDocumentMapper::outputObj2DomainObj).toList();
    }

    @Override
    public SinergiaProfileModel update(SinergiaProfileModel profileModel, String tenantId, String username) {
        if (profileModel == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (profileModel.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaProfileModel existingProfile = getProfileById(profileModel.getId().toHexString(), tenantId);

        checkBusinessRule(profileModel, existingProfile);

        setAuditData(profileModel, Operation.UPDATE, username);
        ProfileDocument updatedDocument = profileEntityDocumentMapper.domainObj2OutputObject(profileModel);
        updatedDocument.setTenantId(tenantId);
        UpdateResult saved = mongoDbAdapter.update(updatedDocument, tenantId, ZOON_PROFILE_COLLECTION);
        if (saved.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Profilo con ID " + profileModel.getId() + " non trovato o non modificato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        SinergiaProfileModel updatedProfile = getProfileById(profileModel.getId().toHexString(), tenantId);
        publishZoonProfileEvent(this, updatedProfile, UserOperationType.UPDATE, tenantId);
        return updatedProfile;
    }

    private void setAuditData(SinergiaProfileModel profile, Operation op, String opUser) {
        log.debug("SETTING AUDIT DATA FOR OP: {}", op.name());
        switch (op) {
            case DELETE -> {
                profile.setCancellationDate(Date.from(Instant.now()));
                profile.setModificationDate(Date.from(Instant.now()));
                profile.setCancellationUser(opUser);
                profile.setModificationUser(opUser);
            }
            case CREATE -> {
                profile.setCreationDate(Date.from(Instant.now()));
                profile.setCreationUser(opUser);
            }
            case UPDATE -> {
                profile.setModificationDate(Date.from(Instant.now()));
                profile.setModificationUser(opUser);
            }
        }
    }

    @Override
    public void deleteProfile(String profileId, String tenantId, String username) {
        SinergiaProfileModel profileModel = getProfileById(profileId, tenantId);
        setAuditData(profileModel, Operation.DELETE, username);
        mongoDbAdapter.deleteById(profileModel.getId(), tenantId, ZOON_PROFILE_COLLECTION);
        publishZoonProfileEvent(this, profileModel, UserOperationType.DELETE, tenantId);
    }

    private void publishZoonProfileEvent(Object source, SinergiaProfileModel profile, UserOperationType operationType, String tenantId) {
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName() != null
                ? SecurityContextHolder.getContext().getAuthentication().getName() : USERNAME_NOT_FOUND_LABEL;

        eventOutputPort.publishEvent(
                new SinergiaProfileEvent(
                        source,
                        profile,
                        "/api/profiles",
                        operationType.name(),
                        tenantId,
                        currentUser
                )
        );
    }

    private void checkBusinessRule(SinergiaProfileModel profileModel, SinergiaProfileModel existingProfile) {
        if (!existingProfile.getId().equals(profileModel.getId())) {
            throw new BusinessRuleViolationException("Impossibile aggiornare l'id del Profile", BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
        if (!existingProfile.getName().equals(profileModel.getName())) {
            throw new BusinessRuleViolationException("Impossibile aggiornare il nome del Profile", BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
    }
}
