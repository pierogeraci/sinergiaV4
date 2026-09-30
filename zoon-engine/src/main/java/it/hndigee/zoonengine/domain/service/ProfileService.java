package it.hndigee.zoonengine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.hndigee.zoonengine.application.inputport.ProfileManagementInterface;
import it.hndigee.zoonengine.application.outputport.EventHandler;
import it.hndigee.zoonengine.domain.event.UserOperationType;
import it.hndigee.zoonengine.domain.event.ZoonProfileEvent;
import it.hndigee.zoonengine.domain.exception.BusinessRuleViolationException;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.model.ZoonProfileModel;
import it.hndigee.zoonengine.domain.utils.Operation;
import it.hndigee.zoonengine.infrastructure.mapper.ProfileEntityDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.MongoDbAdapter;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ProfileDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.*;
import static it.hndigee.zoonengine.infrastructure.persistence.PersistenceConstant.USERNAME_NOT_FOUND_LABEL;
import static it.hndigee.zoonengine.infrastructure.persistence.PersistenceConstant.ZOON_PROFILE_COLLECTION;

@RequiredArgsConstructor
@Slf4j
public class ProfileService implements ProfileManagementInterface {

    private final MongoDbAdapter<ProfileDocument> mongoDbAdapter;
    private final ProfileEntityDocumentMapper profileEntityDocumentMapper;
    private final EventHandler eventOutputPort;

    @Override
    public ZoonProfileModel getProfileById(String profileId, String tenantId) {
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
    public ZoonProfileModel createProfile(ZoonProfileModel profileModel, String tenantId, String username) {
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
        ZoonProfileModel model = profileEntityDocumentMapper.outputObj2DomainObj(save);
        publishZoonProfileEvent(this, model, UserOperationType.CREATE, tenantId);
        return model;
    }

    @Override
    public ZoonProfileModel findByUserIdAndRoleId(String userId, String roleId, String tenantId) {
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
    public List<ZoonProfileModel> getProfileByRoleId(String roleId, String tenantId) {
        if (StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        List<ProfileDocument> profileList = mongoDbAdapter.findDocumentListByFieldEqualsTo("roleId", new ObjectId(roleId), tenantId, ZOON_PROFILE_COLLECTION, ProfileDocument.class);
        return profileList.stream().map(profileEntityDocumentMapper::outputObj2DomainObj).toList();
    }

    @Override
    public List<ZoonProfileModel> getProfileByUserId(String userId, String tenantId) {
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
    public List<ZoonProfileModel> getAllProfiles(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        List<ProfileDocument> profileList = mongoDbAdapter.findAll(tenantId, ZOON_PROFILE_COLLECTION, ProfileDocument.class);
        return profileList.stream().map(profileEntityDocumentMapper::outputObj2DomainObj).toList();
    }

    @Override
    public ZoonProfileModel update(ZoonProfileModel profileModel, String tenantId, String username) {
        if (profileModel == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (profileModel.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        ZoonProfileModel existingProfile = getProfileById(profileModel.getId().toHexString(), tenantId);

        checkBusinessRule(profileModel, existingProfile);

        setAuditData(profileModel, Operation.UPDATE, username);
        ProfileDocument updatedDocument = profileEntityDocumentMapper.domainObj2OutputObject(profileModel);
        updatedDocument.setTenantId(tenantId);
        UpdateResult saved = mongoDbAdapter.update(updatedDocument, tenantId, ZOON_PROFILE_COLLECTION);
        if (saved.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Profilo con ID " + profileModel.getId() + " non trovato o non modificato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        ZoonProfileModel updatedProfile = getProfileById(profileModel.getId().toHexString(), tenantId);
        publishZoonProfileEvent(this, updatedProfile, UserOperationType.UPDATE, tenantId);
        return updatedProfile;
    }

    private void setAuditData(ZoonProfileModel profile, Operation op, String opUser) {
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
        ZoonProfileModel profileModel = getProfileById(profileId, tenantId);
        setAuditData(profileModel, Operation.DELETE, username);
        mongoDbAdapter.deleteById(profileModel.getId(), tenantId, ZOON_PROFILE_COLLECTION);
        publishZoonProfileEvent(this, profileModel, UserOperationType.DELETE, tenantId);
    }

    private void publishZoonProfileEvent(Object source, ZoonProfileModel profile, UserOperationType operationType, String tenantId) {
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName() != null
                ? SecurityContextHolder.getContext().getAuthentication().getName() : USERNAME_NOT_FOUND_LABEL;

        eventOutputPort.publishEvent(
                new ZoonProfileEvent(
                        source,
                        profile,
                        "/api/profiles",
                        operationType.name(),
                        tenantId,
                        currentUser
                )
        );
    }

    private void checkBusinessRule(ZoonProfileModel profileModel, ZoonProfileModel existingProfile) {
        if (!existingProfile.getId().equals(profileModel.getId())) {
            throw new BusinessRuleViolationException("Impossibile aggiornare l'id del Profile", BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
        if (!existingProfile.getName().equals(profileModel.getName())) {
            throw new BusinessRuleViolationException("Impossibile aggiornare il nome del Profile", BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
    }
}
