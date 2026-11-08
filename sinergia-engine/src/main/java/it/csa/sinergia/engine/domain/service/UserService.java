package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import com.sun.codemodel.JForEach;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.IdentiyManagementOutputPort;
import it.csa.sinergia.engine.domain.event.UserOperationType;
import it.csa.sinergia.engine.domain.event.SinergiaUserEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.utils.Operation;
import it.csa.sinergia.engine.infrastructure.jbpmn.JbpmnAdapter;
import it.csa.sinergia.engine.infrastructure.mapper.ProfileEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.UserEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.springframework.core.env.Environment;
import org.springframework.security.core.context.SecurityContextHolder;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.*;

@Slf4j
public class UserService implements UserManagementInterface {
    private final IdentiyManagementOutputPort identityManagementAdapter;
    private final RoleManagementInterface roleManagementInterface;
    private final JbpmnAdapter jbpmnAdapter;
    private final EventHandler eventOutputPort;
    private final MongoDbAdapter<UserSinergiaDocument> mongoDbAdapter;
    private final UserEntityDocumentMapper userEntityDocumentMapper;
    private final ProfileService profileService;
    private final ProfileEntityDocumentMapper profileEntityDocumentMapper;
    private final Environment environment;



    public UserService(IdentiyManagementOutputPort identityManagementAdapter, RoleManagementInterface roleManagementInterface, JbpmnAdapter jbpmnAdapter, EventHandler eventOutputPort, MongoDbAdapter<UserSinergiaDocument> mongoDbAdapter, UserEntityDocumentMapper userEntityDocumentMapper, ProfileService profileService, ProfileEntityDocumentMapper profileEntityDocumentMapper, Environment environment) {
        this.identityManagementAdapter = identityManagementAdapter;
        this.roleManagementInterface = roleManagementInterface;
        this.jbpmnAdapter = jbpmnAdapter;
        this.eventOutputPort = eventOutputPort;
        this.mongoDbAdapter = mongoDbAdapter;
        this.userEntityDocumentMapper = userEntityDocumentMapper;
        this.profileService = profileService;
        this.profileEntityDocumentMapper = profileEntityDocumentMapper;
        this.environment = environment;
    }

    @Override
    public UserModel getUserById(String userId, String tenantId) {
        String transactionId = UUID.randomUUID().toString();
        log.info("Generated transactionId: {}", transactionId);
        log.info("Method: getUserById - Transaction: {} - Input params: userId={}, tenantId={}", transactionId, userId, tenantId);
        if (StringUtils.isBlank(userId)) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        Optional<UserSinergiaDocument> userById = mongoDbAdapter.findById(new ObjectId(userId), tenantId, ZOON_USER_COLLECTION, UserSinergiaDocument.class);
        log.info("Retrieved userById: {}", userById);
        if (userById.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Utente con ID " + userId + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        UserModel result = userEntityDocumentMapper.outputObj2DomainObj(userById.get());
        log.info("Mapped user model result: {}", result);
        return result;
    }

    @Override
    public UserModel getUserByKeycloakId(String keycloakId, String tenantId) {
        String transactionId = UUID.randomUUID().toString();
        log.info("Method: getUserByKeycloakId - Transaction: {} - Input params: keycloakId={}, tenantId={}", transactionId, keycloakId, tenantId);
        if (StringUtils.isBlank(keycloakId)) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        Optional<UserSinergiaDocument> userById = mongoDbAdapter.findDocumentByFieldEqualsTo("keycloakId", keycloakId, tenantId, ZOON_USER_COLLECTION, UserSinergiaDocument.class);
        log.info("Retrieved userById by keycloakId: {}", userById);
        if (userById.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Utente con keycloakId " + keycloakId + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        UserModel result = userEntityDocumentMapper.outputObj2DomainObj(userById.get());
        log.info("Method: getUserByKeycloakId - Transaction: {} - Output: {}", transactionId, result);
        return result;
    }


    @Override
    public SearchResults<UserModel> searchUsers(SearchCriteria criteria, String tenantId) {
        String transactionId = UUID.randomUUID().toString();
        log.info("Method: searchUsers - Transaction: {} - Input params: criteria={}, tenantId={}", transactionId, criteria, tenantId);
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        SearchResults<UserSinergiaDocument> searchResults = mongoDbAdapter.search(criteria, tenantId, ZOON_USER_COLLECTION, UserSinergiaDocument.class);
        log.info("Search results: {}", searchResults);
        SearchResults<UserModel> results = new SearchResults<>();
        results.setPageNumber(searchResults.getPageNumber());
        results.setPageSize(searchResults.getPageSize());
        results.setTotalElements(searchResults.getTotalElements());
        results.setTotalPages(searchResults.getTotalPages());
        results.setItems(searchResults.getItems().stream().map(userEntityDocumentMapper::outputObj2DomainObj).toList());
        log.info("Method: searchUsers - Transaction: {} - Output: {}", transactionId, results);
        return results;
    }

    @Override
    public List<UserModel> getAllUsers(String tenantId) {
        String transactionId = UUID.randomUUID().toString();
        log.info("Method: getAllUsers - Transaction: {} - Input params: tenantId={}", transactionId, tenantId);
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        List<UserModel> result = new ArrayList<>();
        List<UserSinergiaDocument> usersMongo = mongoDbAdapter.findAll(tenantId, ZOON_USER_COLLECTION, UserSinergiaDocument.class);
        log.info("Retrieved all users from mongo: {}", usersMongo);
        for (UserSinergiaDocument usr : usersMongo) {
            result.add(userEntityDocumentMapper.outputObj2DomainObj(usr));
        }
        log.info("Method: getAllUsers - Transaction: {} - Output: {}", transactionId, result);
        return result;
    }

    private static class securePasswordGenerator {
        private static final String CHARS =
                "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789!?@#$%*+-_";
        private static final SecureRandom rnd = new SecureRandom();

        public static String generate() {
            int len = 14;
            StringBuilder sb = new StringBuilder(len);
            for (int i = 0; i < len; i++) sb.append(CHARS.charAt(rnd.nextInt(CHARS.length())));
            return sb.toString();
        }
    }


    @Override
    public UserModel createUser(UserModel userModel, String tenantId, String opUser, boolean testCreate) {
        String transactionId = UUID.randomUUID().toString();
        log.info("Method: createUser - Transaction: {} - Input params: userModel={}, tenantId={}, opUser={}, testCreate={}", transactionId, userModel, tenantId, opUser, testCreate);
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(userModel.getUsername())) {
            throw new IllegalArgumentException(USERNAME_NULL_ERROR_CODE);
        }
        if (userModel.getUsername().matches(".*\\s+.*")) {
            throw new IllegalArgumentException(USERNAME_CONTAIN_SPACE);
        }
        if (userModel.getPassword().isBlank()) {
            throw new IllegalArgumentException(PASSWORD_NULL_ERROR_CODE);
        }


        Optional<UserModel> createdUserOpt;

        createdUserOpt = identityManagementAdapter.createUserWithTempPassword(userModel, tenantId, userModel.getPassword(), /*temporary=*/true);

        if (createdUserOpt.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Utente non trovato dopo la creazione",
                    RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        userModel.setId(createdUserOpt.get().getId());
        userModel.setKeycloakId(createdUserOpt.get().getKeycloakId());
        setAuditData(userModel, Operation.CREATE, opUser);
        UserSinergiaDocument userSinergiaDocument = userEntityDocumentMapper.domainObj2OutputObject(userModel);
        userSinergiaDocument.setTenantId(createdUserOpt.get().getTenantId());
        try {
            UserSinergiaDocument save = mongoDbAdapter.save(userSinergiaDocument, tenantId, ZOON_USER_COLLECTION);
            userModel = userEntityDocumentMapper.outputObj2DomainObj(save);

            //test per consolidamento
            if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testCreate) {
                log.warn("Throwing an exception for consolidation testing");
                throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
            }

            jbpmnAdapter.createUser(userModel.getUsername(), tenantId);

        } catch (Exception e) {
            log.info("DELETING USER FOR ROLLBACK");
            log.info("Deleting user with keycloakId: {}", createdUserOpt.get().getKeycloakId());
            log.info("Deleting user with tenant : {}", tenantId);
            identityManagementAdapter.deleteUser(createdUserOpt.get().getKeycloakId(), tenantId);
            throw e;
        }
        publishZoonUserEvent(this, userModel, UserOperationType.CREATE, tenantId);
        UserModel result = getUserById(userModel.getId(), tenantId);
        log.info("Method: createUser - Transaction: {} - Output: {}", transactionId, result);
        return result;
    }



    private void setAuditData(UserModel user, Operation op, String opUser) {
        log.debug("SETTING AUDIT DATA FOR OP: {}", op.name());
        switch (op) {
            case DELETE -> {
                user.setCancellationDate(Date.from(Instant.now()));
                user.setModificationDate(Date.from(Instant.now()));
                user.setCancellationUser(opUser);
                user.setModificationUser(opUser);
            }
            case CREATE -> {
                user.setCreationDate(Date.from(Instant.now()));
                user.setCreationUser(opUser);
            }
            case UPDATE -> {
                user.setModificationDate(Date.from(Instant.now()));
                user.setModificationUser(opUser);
            }
        }
    }

    @Override
    public UserModel modifyUser(String userId, UserModel userModel, String tenantId, String opUser, boolean testModify) {
        if (StringUtils.isBlank(userId)) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(userModel.getUsername())) {
            throw new IllegalArgumentException(USERNAME_NULL_ERROR_CODE);
        }
        Optional<UserSinergiaDocument> userToBeModified = mongoDbAdapter.findById(new ObjectId(userId), tenantId, ZOON_USER_COLLECTION, UserSinergiaDocument.class);
        if (userToBeModified.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Utente con ID " + userId + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        userModel.setId(userId);
        UserSinergiaDocument userBeforeUpdate = userToBeModified.get();
        if (!userModel.getUsername().equals(userBeforeUpdate.getUsername()) && userId.equals(userBeforeUpdate.getId().toString())) {
            throw new BusinessRuleViolationException("Impossibile modificare username", BUSINESS_RULE_VIOLATION_NAME_IMMUTABILITY_ERROR_CODE);
        }
        String keycloakId = userBeforeUpdate.getKeycloakId();
        if (StringUtils.isBlank(keycloakId)) {
            throw new BusinessRuleViolationException("L'utente con ID " + userId + " non ha un ID Keycloak associato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        Optional<UserModel> keycloakUserBeforeUpdate = identityManagementAdapter.getUserById(keycloakId, tenantId);
        if (keycloakUserBeforeUpdate.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Utente con ID " + userId + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        userModel.setKeycloakId(keycloakUserBeforeUpdate.get().getKeycloakId());
        userModel.setRoles(userBeforeUpdate.getRoleList());
        List<SinergiaProfileModel> zoonProfileList = new ArrayList<>();
        if (userBeforeUpdate.getProfileList() != null) {
            for (ProfileDocument profileDocument : userBeforeUpdate.getProfileList()) {
                zoonProfileList.add(profileEntityDocumentMapper.outputObj2DomainObj(profileDocument));
            }
        }

        userModel.setProfiles(zoonProfileList);

        setAuditData(userModel, Operation.UPDATE, opUser);

        UserSinergiaDocument userPostUpdate = userEntityDocumentMapper.domainObj2OutputObject(userModel);


        userPostUpdate.setCreationUser(userBeforeUpdate.getCreationUser());
        userPostUpdate.setCreationDate(userBeforeUpdate.getCreationDate());

        log.info("Mapped user document for update: {}", userPostUpdate);
        userPostUpdate = mongoDbAdapter.save(userPostUpdate, tenantId, ZOON_USER_COLLECTION);

        UserModel response = userEntityDocumentMapper.outputObj2DomainObj(userPostUpdate);
        log.info("Mapped user response of update: {}", response);
        publishZoonUserEvent(this, response, UserOperationType.UPDATE, tenantId);

        //test per consolidamento
        if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testModify) {
            log.warn("Throwing an exception for consolidation testing");
            throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
        }

        identityManagementAdapter.updateUser(keycloakId, userModel, tenantId);

        return getUserById(userId, tenantId);
    }

    @Override
    public void deleteUser(String userId, String tenantId, String opUser, boolean testDelete) {
        UserModel userModel = getUserById(userId, tenantId);
        setAuditData(userModel, Operation.DELETE, opUser);
        mongoDbAdapter.deleteByField(new ObjectId(userModel.getId()), tenantId, ZOON_PROFILE_COLLECTION,"userId");
        mongoDbAdapter.deleteById(new ObjectId(userModel.getId()), tenantId, ZOON_USER_COLLECTION);
        mongoDbAdapter.deleteUsersByKeycloakId(tenantId, ZOON_ROLE_COLLECTION, userModel.getKeycloakId());

        jbpmnAdapter.deleteUser(userModel.getUsername(), tenantId);

        try {

            //test per consolidamento
            if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testDelete) {
                log.warn("Throwing an exception for consolidation testing");
                throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
            }

            identityManagementAdapter.deleteUser(userModel.getKeycloakId(), tenantId);
        } catch (Exception e) {
            log.warn("Rollback delete user in keycloak");
            jbpmnAdapter.createUser(userModel.getUsername(), tenantId);
            throw e;
        }
        publishZoonUserEvent(this, userModel, UserOperationType.DELETE, tenantId);
    }

    @Override
    public List<RoleModel> getRolesById(String userId, String tenantId) {
        UserModel userModel = getUserById(userId, tenantId);
        List<ObjectId> roleIdList = userModel.getRoles() != null ? userModel.getRoles() : new ArrayList<>();
        List<RoleModel> roleModels = new ArrayList<>();
        roleIdList.forEach(roleId ->
            roleModels.add(roleManagementInterface.getRoleById(objectIdToString(roleId), tenantId))
        );
        return roleModels;
    }

    @Override
    public List<SinergiaProfileModel> getProfilesById(String userId, String tenantId) {
        UserModel userModel = getUserById(userId, tenantId);
        return userModel.getProfiles() != null ? userModel.getProfiles() : new ArrayList<>();
    }

    private String objectIdToString(ObjectId id) {
        if (id != null) {
            return id.toHexString();
        }
        return null;
    }

    @Override
    public UserModel addRoleToUser(ObjectId userId, ObjectId roleId, String tenantId, String opUser) {

        SinergiaProfileModel zpm = new SinergiaProfileModel();

        if (userId == null) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (roleId == null) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        UserModel user = getUserById(objectIdToString(userId), tenantId);
        if (user == null) {
            throw new ResourceNotFoundBusinessException("Utente con ID " + userId + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }

        RoleModel role = roleManagementInterface.getRoleById(objectIdToString(roleId), tenantId);

        if (role == null) {
            throw new ResourceNotFoundBusinessException("Ruolo con ID " + roleId + " non trovato", RESOURCE_ROLE_NOT_FOUND_ERROR_CODE);
        }

        UpdateResult result = mongoDbAdapter.addIdToField(userId, roleId, "roleList", tenantId, ZOON_USER_COLLECTION, opUser);
        if (result.getModifiedCount() == 0) {
            throw new BusinessRuleViolationException("Ruolo già assegnato all'utente", ZOON_USER_COLLECTION);
        }
        log.info("Added role ID {} to user with ID {} in field roleList", roleId, userId);
        log.info("Previous user roleList: {}", user.getRoles().stream().map(ObjectId::toHexString).toList());
        UserModel updatedUser = getUserById(objectIdToString(userId), tenantId);
        identityManagementAdapter.updateUser(user.getKeycloakId(), updatedUser, tenantId);
        log.info("Updated user from MongoDB roleList: {}", updatedUser.getRoles().stream().map(ObjectId::toHexString).toList());
        return getUserById(objectIdToString(userId), tenantId);
    }

    @Override
    public UserModel removeRoleFromUser(ObjectId userId, ObjectId roleId, String tenantId, String opUser) {
        if (userId == null) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (roleId == null) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        UserModel user = getUserById(objectIdToString(userId), tenantId);
        if (user == null) {
            throw new ResourceNotFoundBusinessException("Utente con ID " + userId + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        RoleModel role = roleManagementInterface.getRoleById(objectIdToString(roleId), tenantId);
        if (role == null) {
            throw new ResourceNotFoundBusinessException("Ruolo con ID " + roleId + " non trovato", RESOURCE_ROLE_NOT_FOUND_ERROR_CODE);
        }
        UpdateResult result = mongoDbAdapter.removeIdFromField(userId, roleId, "roleList", tenantId, ZOON_USER_COLLECTION, opUser);
        if (result.getModifiedCount() == 0) {
            throw new BusinessRuleViolationException("Ruolo non assegnato all'utente", ZOON_USER_COLLECTION);
        }
        log.info("Removed role ID {} from user with ID {} in field roleList", roleId, userId);
        log.info("Previous user roleList: {}", user.getRoles().stream().map(ObjectId::toHexString).toList());
        UserModel updatedUser = getUserById(objectIdToString(userId), tenantId);
        if (updatedUser.getDefaultProfile() != null && updatedUser.getDefaultProfile().getRoleId().toHexString().equals(role.getId())) {
            updatedUser.setDefaultProfile(null);
        }
        UserModel resultUser = modifyUser(updatedUser.getId(), updatedUser, tenantId, opUser, false);
        identityManagementAdapter.updateUser(user.getKeycloakId(), resultUser, tenantId);
        log.info("Updated user from MongoDB roleList: {}", resultUser.getRoles().stream().map(ObjectId::toHexString).toList());
        return getUserById(objectIdToString(userId), tenantId);
    }

    @Override
    public UserModel addProfileToUser(ObjectId userId, ObjectId profileId, String tenantId, String opUser) {
        if (userId == null) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (profileId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        UserModel user = getUserById(objectIdToString(userId), tenantId);
        if (user == null) {
            throw new ResourceNotFoundBusinessException("Utente con ID " + userId + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        SinergiaProfileModel profile = profileService.getProfileById(objectIdToString(profileId), tenantId);
        if (profile == null) {
            throw new ResourceNotFoundBusinessException("Profilo con ID " + profileId + " non trovato", RESOURCE_PROFILE_NOT_FOUND_ERROR_CODE);
        }
        ProfileDocument profileDocument = profileEntityDocumentMapper.domainObj2OutputObject(profile);
        UpdateResult result = mongoDbAdapter.addChildDocumentToList(userId, profileDocument, UserSinergiaDocument.class, "profileList", tenantId, ZOON_USER_COLLECTION, opUser);
        if (result.getModifiedCount() == 0) {
            throw new BusinessRuleViolationException("Profilo già assegnato all'utente", ZOON_USER_COLLECTION);
        }
        return getUserById(objectIdToString(userId), tenantId);
    }

    @Override
    public UserModel removeProfileFromUser(ObjectId userId, ObjectId profileId, String tenantId, String opUser) {
        if (userId == null) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (profileId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        UserModel user = getUserById(objectIdToString(userId), tenantId);
        if (user == null) {
            throw new ResourceNotFoundBusinessException("Utente con ID " + userId + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }
        SinergiaProfileModel profile = profileService.getProfileById(objectIdToString(profileId), tenantId);
        if (profile == null) {
            throw new ResourceNotFoundBusinessException("Profilo con ID " + profileId + " non trovato", RESOURCE_PROFILE_NOT_FOUND_ERROR_CODE);
        }
        UpdateResult result = mongoDbAdapter.removeChildDocumentFromList(userId, profileId, "profileList", tenantId, ZOON_USER_COLLECTION, UserSinergiaDocument.class, opUser);
        if (result.getModifiedCount() == 0) {
            throw new BusinessRuleViolationException("Profilo non assegnato all'utente", ZOON_USER_COLLECTION);
        }
        return getUserById(objectIdToString(userId), tenantId);
    }

    @Override
    public void resetPasswordByAdminTemp(String userId, String tenantId, String opUser, String tempPassword) {
        if (StringUtils.isBlank(userId))   throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        if (StringUtils.isBlank(tenantId)) throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        if (StringUtils.isBlank(tempPassword)) throw new IllegalArgumentException("TEMP_PASSWORD_NULL_ERROR");


        UserModel user = getUserById(userId, tenantId);
        if (user == null || StringUtils.isBlank(user.getKeycloakId())) {
            throw new ResourceNotFoundBusinessException("Utente non trovato o senza keycloakId", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
        }

        identityManagementAdapter.resetUserPasswordTemporary(tenantId, user.getKeycloakId(), tempPassword);

        identityManagementAdapter.logoutUserSessions(tenantId, user.getKeycloakId());

        setAuditData(user, Operation.UPDATE, opUser);
        publishZoonUserEvent(this, user, UserOperationType.UPDATE, tenantId);

    }


    private void publishZoonUserEvent(Object source, UserModel user, UserOperationType operationType, String tenantId) {
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName() != null ? SecurityContextHolder.getContext().getAuthentication().getName() : USERNAME_NOT_FOUND_LABEL;
        eventOutputPort.publishEvent(new SinergiaUserEvent(source, user, "/api/users", operationType.name(), tenantId, currentUser));
    }

}
