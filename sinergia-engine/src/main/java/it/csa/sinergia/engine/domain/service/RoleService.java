package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.IdentiyManagementOutputPort;
import it.csa.sinergia.engine.domain.event.UserOperationType;
import it.csa.sinergia.engine.domain.event.SinergiaRoleEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.IdentityProviderException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.utils.Operation;
import it.csa.sinergia.engine.infrastructure.mapper.RoleEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.UserEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RoleSinergiaDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import jakarta.ws.rs.WebApplicationException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.springframework.core.env.Environment;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.USERNAME_NOT_FOUND_LABEL;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_ROLE_COLLECTION;

@Slf4j
public class RoleService implements RoleManagementInterface {

    private final IdentiyManagementOutputPort identityManagementAdapter;
    private final EventHandler eventOutputPort;
    private final RoleEntityDocumentMapper roleEntityDocumentMapper;
    private final MongoDbAdapter<RoleSinergiaDocument> mongoDbAdapter;
    private final UserEntityDocumentMapper userEntityDocumentMapper;
    private final Environment environment;


    public RoleService(IdentiyManagementOutputPort identityManagementAdapter, SecurityUtils securityUtils,
                       EventHandler eventOutputPort, MongoDbAdapter<RoleSinergiaDocument> mongoDbAdapter,
                       RoleEntityDocumentMapper roleEntityDocumentMapper, UserEntityDocumentMapper userEntityDocumentMapper, ProfileManagementInterface profileManagementInterface, Environment environment
    ) {
        this.identityManagementAdapter = identityManagementAdapter;
        this.eventOutputPort = eventOutputPort;
        this.mongoDbAdapter = mongoDbAdapter;
        this.roleEntityDocumentMapper = roleEntityDocumentMapper;
        this.userEntityDocumentMapper = userEntityDocumentMapper;
        this.environment = environment;

    }

    @Override
    public RoleModel getRoleById(String roleId, String tenantId) {
        if (StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        Optional<RoleSinergiaDocument> roleById = mongoDbAdapter.findById(new ObjectId(roleId), tenantId, ZOON_ROLE_COLLECTION, RoleSinergiaDocument.class);
        if (roleById.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Ruolo con ID " + roleId + " non trovato", RESOURCE_ROLE_NOT_FOUND_ERROR_CODE);
        }
        return roleEntityDocumentMapper.outputObj2DomainObj(roleById.get());
    }

    @Override
    public RoleModel getRoleByName(String roleName, String tenantId) {
        if (StringUtils.isBlank(roleName)) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        Optional<RoleSinergiaDocument> roleByName = mongoDbAdapter.findDocumentByFieldEqualsTo("name", roleName, tenantId, ZOON_ROLE_COLLECTION, RoleSinergiaDocument.class);
        if (roleByName.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Ruolo con ID " + roleName + " non trovato", RESOURCE_ROLE_NOT_FOUND_ERROR_CODE);
        }
        return roleEntityDocumentMapper.outputObj2DomainObj(roleByName.get());
    }

    @Override
    public List<RoleModel> getAllRoles(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        List<RoleModel> result = new ArrayList<RoleModel>();
        List<RoleSinergiaDocument> rolesMongo = mongoDbAdapter.findAll(tenantId, ZOON_ROLE_COLLECTION, RoleSinergiaDocument.class);
        for (RoleSinergiaDocument role : rolesMongo) {
            result.add(roleEntityDocumentMapper.outputObj2DomainObj(role));
        }
        return result;
    }

    @Override
    public List<RoleModel> getRolesByGroup(String groupId, String tenantId) {
        try {
            List<RoleModel> roles = identityManagementAdapter.getRolesByGroup(groupId, tenantId);
            return roles;
        } catch (WebApplicationException ex) {
            String msg = ex.getMessage();
            if (msg != null && msg.contains("IDM-ERROR")) {
                throw new IdentityProviderException("Errore da IDM: " + msg, ERROR_IDM_ERROR_CODE, ex);
            } else {
                throw new TechnicalException("Errore tecnico sconosciuto durante getRolesByGroup", UNKNOW_TECHNICAL_ERROR_RETRIEVING_ROLE_ERROR_CODE, ex);
            }
        } catch (Exception e) {
            throw new TechnicalException("Errore tecnico durante getRolesByGroup", TECHNICAL_ERROR_RETRIEVING_ROLE_ERROR_CODE, e);
        }
    }


    @Override
    public RoleModel createRole(RoleModel roleModel, String tenantId, String username, boolean testCreate) {
        if (roleModel == null) {
            throw new IllegalArgumentException(ROLE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(roleModel.getName())) {
            throw new IllegalArgumentException(ROLE_NAME_NULL_ERROR_CODE);
        }

        Optional<RoleModel> createdRoleOpt = identityManagementAdapter.createRole(roleModel, tenantId);
        if (createdRoleOpt.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Ruolo non trovato dopo la creazione", RESOURCE_ROLE_NOT_FOUND_ERROR_CODE);
        }
        RoleModel keycloakRole = createdRoleOpt.get();
        setAuditData(roleModel, Operation.CREATE, username);
        RoleSinergiaDocument roleSinergiaDocument = roleEntityDocumentMapper.domainObj2OutputObject(roleModel);
        roleSinergiaDocument.setKeycloakId(keycloakRole.getKeycloakId());

        try {

            RoleSinergiaDocument save = mongoDbAdapter.save(roleSinergiaDocument, tenantId, ZOON_ROLE_COLLECTION);

            //test per consolidamento
            if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testCreate) {
                log.warn("Throwing an exception for consolidation testing");
                throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
            }

            roleModel = roleEntityDocumentMapper.outputObj2DomainObj(save);
            publishZoonRoleEvent(this, roleModel, UserOperationType.CREATE, tenantId);

        } catch (TechnicalException e) {
            identityManagementAdapter.deleteRole(roleModel.getName(), tenantId);
            throw new TechnicalException("Errore tecnico durante la creazione del ruolo in Keycloak: " + e.getMessage(), TECHNICAL_ERROR_CREATING_ROLE_ERROR_CODE, e);
        }

        return getRoleById(roleModel.getId(), tenantId);
    }

    private void setAuditData(RoleModel group, Operation op, String username) {
        switch (op) {
            case DELETE -> {
                group.setCancellationDate(Date.from(Instant.now()));
                group.setModificationDate(Date.from(Instant.now()));
                group.setCancellationUser(username);
                group.setModificationUser(username);
            }
            case CREATE -> {
                group.setCreationDate(Date.from(Instant.now()));
                group.setCreationUser(username);
            }
            case UPDATE -> {
                group.setModificationDate(Date.from(Instant.now()));
                group.setModificationUser(username);
            }
        }
    }

    @Override
    public RoleModel updateRole(String roleId, RoleModel roleModel, String tenantId, String username) {
        if (roleModel == null) {
            throw new IllegalArgumentException(ROLE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(roleModel.getName())) {
            throw new IllegalArgumentException(ROLE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(username)) {
            throw new IllegalArgumentException(USERNAME_NULL_ERROR_CODE);
        }

        Optional<RoleSinergiaDocument> oldRoleDocument = mongoDbAdapter.findById(new ObjectId(roleId), tenantId, ZOON_ROLE_COLLECTION, RoleSinergiaDocument.class);
        if (oldRoleDocument.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Ruolo con ID " + roleId + " non trovato oppure uguale a ID nuovo", RESOURCE_ROLE_NOT_FOUND_ERROR_CODE);
        }
        RoleSinergiaDocument oldRole = oldRoleDocument.get();
        RoleModel oldRoleModel = getRoleById(roleId, tenantId);

        //controllo se il ruolo nuovo e il ruolo vecchio hanno keycloackid, id e nome uguali
        /*if (!roleModel.getKeycloakId().equals(oldRole.getKeycloakId())) {
            roleModel.setKeycloakId(oldRole.getKeycloakId());
            throw new BusinessRuleViolationException("Ruolo con ID " + roleId + " non può essere modificato, il KeycloakId non può essere cambiato", BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
        */
        roleModel.setKeycloakId(oldRole.getKeycloakId());

        if (roleModel.getId() != null && !roleModel.getId().equals(oldRole.getId().toString())) {
            throw new BusinessRuleViolationException("Ruolo con ID " + roleId + " non può essere modificato, l'ID non può essere cambiato", BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
        if (StringUtils.isBlank(roleModel.getName()) || !roleModel.getName().equals(oldRole.getName())) {
            throw new BusinessRuleViolationException("Ruolo con ID " + roleId + " non può essere modificato, il nome non può essere cambiato", BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
        identityManagementAdapter.updateRole(roleId, roleModel, tenantId);
        UpdateResult result;
        try {
            result = mongoDbAdapter.update(
                    roleEntityDocumentMapper.domainObj2OutputObject(roleModel),
                    tenantId,
                    ZOON_ROLE_COLLECTION
            );
        } catch (Exception e) {
            log.debug("ROLLBACK ROLE UPDATE, UPDATING ROLE IN KEYCLOAK");
            identityManagementAdapter.updateRole(roleId, oldRoleModel, tenantId);
            throw new TechnicalException(e.getMessage(), UNKNOW_TECHNICAL_ERROR_UPDATE_ROLE_ERROR_CODE, e);
        }
        if (result.getModifiedCount() == 0) {
            throw new BusinessRuleViolationException("Nessun documento aggiornato: ruolo non trovato o già aggiornato", ZOON_ROLE_COLLECTION);
        }
        RoleModel response = mongoDbAdapter.findById(new ObjectId(roleModel.getId()), tenantId, ZOON_ROLE_COLLECTION, RoleSinergiaDocument.class)
                .map(roleEntityDocumentMapper::outputObj2DomainObj)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("Ruolo con ID " + roleId + " non trovato dopo l'aggiornamento", RESOURCE_ROLE_NOT_FOUND_ERROR_CODE));
        publishZoonRoleEvent(this, response, UserOperationType.UPDATE, tenantId);
        return response;
    }

    @Override
    public void deleteRole(String roleId, String tenantId, String username, boolean testDelete) {
        if (StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(ROLE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        RoleModel roleToBeDeleted = getRoleById(roleId, tenantId);
        setAuditData(roleToBeDeleted, Operation.DELETE, tenantId);
        mongoDbAdapter.deleteById(new ObjectId(roleToBeDeleted.getId()), tenantId, ZOON_ROLE_COLLECTION);

        //test per consolidamento
        if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testDelete) {
            log.warn("Throwing an exception for consolidation testing");
            throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
        }



        identityManagementAdapter.deleteRole(roleToBeDeleted.getName(), tenantId); // cancella ruolo su keycloak





        publishZoonRoleEvent(this, roleToBeDeleted, UserOperationType.DELETE, tenantId);
    }

    @Override
    public RoleModel addUserToRole(String roleId, UserModel user, String tenantId, String opUser) {
        if (user == null) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        RoleModel role = getRoleById(roleId, tenantId);
        if (role == null) {
            throw new ResourceNotFoundBusinessException("Ruolo con ID " + roleId + " non trovato", RESOURCE_ROLE_NOT_FOUND_ERROR_CODE);
        }
        List<UserModel> currentUsers = role.getUsers();
        boolean alreadyPresent = currentUsers != null &&
                currentUsers.stream().anyMatch(u -> u.getId().equals(user.getId()));
        if (alreadyPresent) {
            throw new BusinessRuleViolationException("Utente già assegnato al ruolo", RESOURCE_PROFILE_ALREADY_EXISTS_ERROR_CODE);
        }
        UserSinergiaDocument userSinergiaDocument = userEntityDocumentMapper.domainObj2OutputObject(user);
        UpdateResult result = mongoDbAdapter.addChildDocumentToList(new ObjectId(roleId), userSinergiaDocument, RoleSinergiaDocument.class, "users", tenantId, ZOON_ROLE_COLLECTION, opUser);
        if (result.getModifiedCount() == 0) {
            throw new BusinessRuleViolationException("Nessun documento aggiornato: utente già presente?", RESOURCE_USER_UPDATE_FAILED_ERROR_CODE);
        }
        log.info("Added user {} to role document with id {} in field \"users\"", user.getId(), roleId);
        return getRoleById(roleId, tenantId);
    }

    @Override
    public RoleModel removeUserFromRole(String roleId, UserModel user, String tenantId, String username) {
        if (StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        if (user == null) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        RoleModel role = getRoleById(roleId, tenantId);
        if (role == null) {
            throw new ResourceNotFoundBusinessException("Ruolo con ID " + roleId + " non trovato", RESOURCE_ROLE_NOT_FOUND_ERROR_CODE);
        }
        UserModel userOpt = identityManagementAdapter.getUserById(user.getKeycloakId(), tenantId).orElseThrow(() -> new ResourceNotFoundBusinessException("Utente con ID " + user.getKeycloakId() + " non trovato", RESOURCE_USER_NOT_FOUND_ERROR_CODE));
        userOpt.setId(user.getId());
        List<UserModel> currentUsers = role.getUsers();
        boolean isUserPresent = currentUsers != null &&
                currentUsers.stream().anyMatch(u -> u.getId().equals(user.getId()));
        if (!isUserPresent) {
            throw new BusinessRuleViolationException("Utente non assegnato al ruolo", ZOON_ROLE_COLLECTION);
        }
        ArrayList<UserModel> users = new ArrayList<>(role.getUsers());
        users.removeIf(u -> u.getId().equals(user.getId()));
        role.setUsers(users);
        UpdateResult updateResult = mongoDbAdapter.update(roleEntityDocumentMapper.domainObj2OutputObject(role), tenantId, ZOON_ROLE_COLLECTION);
        if (updateResult.getModifiedCount() == 0) {
            throw new BusinessRuleViolationException("Nessun documento aggiornato: utente non presente?", ZOON_ROLE_COLLECTION);
        }
        log.info("Removed user {} from role document with id {} in field \"users\"", user.getId(), roleId);
        return getRoleById(roleId, tenantId);
    }

    private void publishZoonRoleEvent(Object source, RoleModel role, UserOperationType operationType, String tenantId) {
        String currentUser = !StringUtils.isBlank(SecurityContextHolder.getContext().getAuthentication().getName()) ?
                SecurityContextHolder.getContext().getAuthentication().getName() :
                USERNAME_NOT_FOUND_LABEL;
        eventOutputPort.publishAndPersist(
                new SinergiaRoleEvent(
                        source,
                        role,
                        "/api/roles",
                        operationType.name(),
                        tenantId,
                        currentUser
                )
        );
    }
}
