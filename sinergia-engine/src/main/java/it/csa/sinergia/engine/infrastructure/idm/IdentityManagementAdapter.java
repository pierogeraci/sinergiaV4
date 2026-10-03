
package it.csa.sinergia.engine.infrastructure.idm;

import it.csa.sinergia.engine.application.outputport.IdentiyManagementOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.GenericBusinessException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.infrastructure.exception.HttpExceptionTranslator;
import it.csa.sinergia.engine.infrastructure.mapper.GroupDomain2KeycloakGroupRepresentationMapper;
import it.csa.sinergia.engine.infrastructure.mapper.RoleDomain2KeycloakRoleRepresentationMapper;
import it.csa.sinergia.engine.infrastructure.mapper.UserDomain2KeycloakUserRepresentationMapper;
import it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.GroupResource;
import org.keycloak.admin.client.resource.RoleResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.GroupRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.*;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.SEARCHABLE_FIELD;

@Component
@Slf4j
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
        name = "auth.mode", havingValue = "keycloak", matchIfMissing = true)
public class IdentityManagementAdapter implements IdentiyManagementOutputPort {

    private final KeycloakClientFactory keycloakClientFactory;
    private final UserDomain2KeycloakUserRepresentationMapper userDomain2KeycloakUserRepresentationMapper;
    private final GroupDomain2KeycloakGroupRepresentationMapper groupDomain2KeycloakGroupRepresentationMapper;
    private final RoleDomain2KeycloakRoleRepresentationMapper roleDomain2KeycloakRoleRepresentationMapper;
    @Value("${keycloak.profile-roles-claim}")
    private String keycloakProfileRolesClaim;

    public IdentityManagementAdapter(KeycloakClientFactory keycloakClientFactory, UserDomain2KeycloakUserRepresentationMapper userDomain2KeycloakUserRepresentationMapper,
                                     GroupDomain2KeycloakGroupRepresentationMapper groupDomain2KeycloakGroupRepresentationMapper,
                                     RoleDomain2KeycloakRoleRepresentationMapper roleDomain2KeycloakRoleRepresentationMapper) {
        this.keycloakClientFactory = keycloakClientFactory;
        this.userDomain2KeycloakUserRepresentationMapper = userDomain2KeycloakUserRepresentationMapper;
        this.groupDomain2KeycloakGroupRepresentationMapper = groupDomain2KeycloakGroupRepresentationMapper;
        this.roleDomain2KeycloakRoleRepresentationMapper = roleDomain2KeycloakRoleRepresentationMapper;
    }

    @Override
    public Optional<UserModel> getUserById(String userId, String realm) {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        log.info("[Session: {}] Method: getUserById", sessionId);
        log.info("[Session: {}] userId: {}", sessionId, userId);
        log.info("[Session: {}] realm: {}", sessionId, realm);

        try (Keycloak kc = keycloakClientFactory.buildClient()) {
            UserRepresentation kcUser = kc.realm(realm).users().get(userId).toRepresentation();
            log.info("[Session: {}] kcUser: {}", sessionId, kcUser);
            UserModel userModel = userDomain2KeycloakUserRepresentationMapper.outputObj2DomainObj(kcUser);
            log.info("[Session: {}] userModel: {}", sessionId, userModel);
            return Optional.of(userModel);
        } catch (WebApplicationException ex) {
            if (HttpStatus.NOT_FOUND.value() == ex.getResponse().getStatus()) {
                log.error("IDM-ERROR: User with ID {} not found", userId);
                return Optional.empty();
            } else {
                throw new TechnicalException("technical Error During retrieving user by ID: ", TECHNICAL_ERROR_RETRIEVING_USER_ERROR_CODE, ex);
            }
        } catch (Exception ex) {
            throw new TechnicalException("technical Error During retrieving user by ID: ", TECHNICAL_ERROR_RETRIEVING_USER_ERROR_CODE, ex);
        }
    }

    @Override
    public List<UserModel> getAllUsers(String realm) {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        log.info("[Session: {}] Method: getAllUsers", sessionId);
        log.info("[Session: {}] realm: {}", sessionId, realm);
        try (Keycloak kc = keycloakClientFactory.buildClient()) {
            List<UserRepresentation> list = kc.realm(realm).users().list();
            log.info("[Session: {}] Retrieved user list size: {}", sessionId, list.size());
            List<UserModel> result = list.stream()
                    .map(userDomain2KeycloakUserRepresentationMapper::outputObj2DomainObj)
                    .toList();
            log.info("[Session: {}] Mapped user models size: {}", sessionId, result.size());
            return result;
        } catch (Exception ex) {
            throw new TechnicalException("technical Error During retrieving users: ", TECHNICAL_ERROR_RETRIEVING_USER_ERROR_CODE, ex);
        }
    }

    @Override
    public Optional<UserModel> createUser(UserModel user, String realm) throws BusinessRuleViolationException {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        log.info("[Session: {}] Method: createUser", sessionId);
        log.info("[Session: {}] user: {}", sessionId, user);
        log.info("[Session: {}] realm: {}", sessionId, realm);

        UserRepresentation userRepresentation = userDomain2KeycloakUserRepresentationMapper.domainObj2OutputObject(user);
        log.info("[Session: {}] userRepresentation: {}", sessionId, userDomain2KeycloakUserRepresentationMapper.userRepresentationToString(userRepresentation));

        try (Keycloak kc = keycloakClientFactory.buildClient();
             Response response = kc.realm(realm).users().create(userRepresentation)) {
            int responseStatus = response.getStatus();
            if (responseStatus == HttpStatus.CREATED.value()) {
                String location = response.getHeaderString("Location");
                log.info("[Session: {}] location: {}", sessionId, location);
                String userId = location.substring(location.lastIndexOf("/") + 1);
                log.info("[Session: {}] userId: {}", sessionId, userId);
                UserModel userModel = userDomain2KeycloakUserRepresentationMapper.outputObj2DomainObj(userRepresentation);
                log.info("[Session: {}] userModel: {}", sessionId, userModel);
                userModel.setTenantId(realm);
                userModel.setKeycloakId(userId);
                Date date = new Date();
                ObjectId objectIdDate = new ObjectId(date);
                userModel.setId(objectIdDate.toString());
                log.info("[Session: {}] Final userModel: {}", sessionId, userModel);
                return Optional.of(userModel);
            } else if (responseStatus == HttpStatus.CONFLICT.value()) {
                throw new BusinessRuleViolationException("User already exists: " + user.getId(), USER_ALREADY_EXISTS_ERROR_CODE);
            } else if (responseStatus == HttpStatus.BAD_REQUEST.value()) {
                log.error("Illegal argument for creating user");
                throw new BusinessRuleViolationException("Illegal argument for creating user", ILLEGAL_ARGUMENT_CREATING_USER_ERROR_CODE);
            } else {
                log.error("IDM-ERROR: Error {} during user creation", responseStatus);
                throw new GenericBusinessException("Eccezione generica durante la creazione dell'utente", GENERIC_ERROR_CREATING_USER_ERROR_CODE);
            }
        }
    }

    @Override
    public UserModel updateUser(String userId, UserModel user, String realm) {
        
        String sessionId = UUID.randomUUID().toString().substring(0, 8);

        log.info("[Session: {}] Method: updateUser", sessionId);
        log.info("[Session: {}] userId: {}", sessionId, userId);
        log.info("[Session: {}] user: {}", sessionId, user);
        log.info("[Session: {}] realm: {}", sessionId, realm);

        UserModel userModel = null;
        try (Keycloak kc = keycloakClientFactory.buildClient()) {
            UserRepresentation userRepresentation = userDomain2KeycloakUserRepresentationMapper.domainObj2OutputObject(user);
            if (user.getRoles() != null  && !user.getRoles().isEmpty()) {
                Map<String, List<String>> attrs = new HashMap<>(userRepresentation.getAttributes());

                //Map<String, List<String>> roles = new HashMap<>();
                //if (user.getRoles().size() > 0) {
                    attrs.put(keycloakProfileRolesClaim, new ArrayList<>());

                    user.getRoles().forEach(role -> {
                        log.info("-----> Update user to keycloak");
                        attrs.get(keycloakProfileRolesClaim).add(role.toString());

                        //
                    });
                userRepresentation.setAttributes(attrs);
            }


            /*else{
                log.info("-----> Update user to keycloak");

                userRepresentation.setAttributes(new HashMap<>());
            }*/


            //userRepresentation = userDomain2KeycloakUserRepresentationMapper.domainObj2OutputObject(user);
            log.info("Update user to keycloak");
            log.info("userRepresentation before update: {}", userDomain2KeycloakUserRepresentationMapper.userRepresentationToString(userRepresentation));
            kc.realm(realm).users().get(userId).update(userRepresentation);

            log.info("Updated user to keycloak");
            UserRepresentation representation = kc.realm(realm).users().get(userId).toRepresentation();
            log.info("userRepresentation after update: {}", userDomain2KeycloakUserRepresentationMapper.userRepresentationToString(representation));

            userModel = userDomain2KeycloakUserRepresentationMapper.outputObj2DomainObj(representation);
            log.info("userModel mapped from keycloak: {}", userModel.toString());

        } catch (WebApplicationException ex) {
            if (HttpStatus.CONFLICT.value() == ex.getResponse().getStatus()) {
                throw new BusinessRuleViolationException("User already exists", USER_ALREADY_EXISTS_ERROR_CODE);
            } else if (HttpStatus.INTERNAL_SERVER_ERROR.value() == ex.getResponse().getStatus()) {
                throw new WebApplicationException("IDM-ERROR: Errore interno Keycloak durante update utente " + userId, ex, ex.getResponse());
            } else if (HttpStatus.NOT_FOUND.value() == ex.getResponse().getStatus()) {
                log.error("IDM-ERROR: User not found {}", userId, ex);
                throw new ResourceNotFoundBusinessException("User not found", RESOURCE_USER_NOT_FOUND_ERROR_CODE);
            }else{
                log.info("Exception during user update", ex);
                throw new TechnicalException("Exception during user update", TECHNICAL_ERROR_ERROR_CODE, ex);
            }
        }catch (Exception e){
            log.info("Exception during user update", e);
            throw new TechnicalException("Exception during user update", TECHNICAL_ERROR_ERROR_CODE, e);
        }
        return userModel;
    }

    @Override
    public boolean deleteUser(String userId, String realm) {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        log.info("[Session: {}] Method: deleteUser", sessionId);
        log.info("[Session: {}] userId: {}", sessionId, userId);
        log.info("[Session: {}] realm: {}", sessionId, realm);

        try (Keycloak kc = keycloakClientFactory.buildClient()) {
            log.info("[Session: {}] Keycloak client initialized", sessionId);
            kc.realm(realm).users().get(userId).remove();
            log.info("[Session: {}] User successfully deleted", sessionId);
            return true;
        } catch (WebApplicationException ex) {
            if (HttpStatus.NOT_FOUND.value() == ex.getResponse().getStatus()) {
                log.warn("IDM-ERROR: User with ID {} not found in provided realm", userId);
                return false;
            }
        } catch (Exception ex) {
            throw ex;
        }
        return false;
    }

    private UserRepresentation toUserRepresentation(UserModel user) {
        UserRepresentation rep = new UserRepresentation();
        rep.setUsername(user.getUsername());
        rep.setEmail(user.getEmail());
        rep.setFirstName(user.getFirstName());
        rep.setLastName(user.getLastName());
        rep.setEnabled(Boolean.TRUE.equals(user.getEnabled()));
        if (user.getRoles() != null) {
            Map<String, List<String>> roles = new HashMap<>();
            roles.put(keycloakProfileRolesClaim, new ArrayList<>());
            user.getRoles().forEach(role -> {
                roles.get(keycloakProfileRolesClaim).add(role.toString());
            });
            rep.setAttributes(roles);
        }
        return rep;
    }

    private static String extractIdFromLocation(URI location) {
        String path = location.getPath();        // .../users/{id}
        return path.substring(path.lastIndexOf('/') + 1);
    }

    @Override
    public Optional<UserModel> createUserWithTempPassword(UserModel userModel, String tenantId, String temporaryPassword, boolean temporary) {
        try (Keycloak kc = keycloakClientFactory.buildClient()) {

            UserRepresentation rep = userDomain2KeycloakUserRepresentationMapper.domainObj2OutputObject(userModel);
            log.info("Created UserRepresentation: {}", rep);

            rep.setRequiredActions(List.of("UPDATE_PASSWORD"));

            CredentialRepresentation cred = new CredentialRepresentation();
            cred.setType(CredentialRepresentation.PASSWORD);
            cred.setValue(temporaryPassword);     // deve rispettare la password policy
            cred.setTemporary(temporary);         // true → temp password
            rep.setCredentials(List.of(cred));

            //Creo l’utente
            Response r = kc.realm(tenantId).users().create(rep);
            int status = r.getStatus();
            log.info("Response status: {}", status);
            if (status == 201) {
                String keycloakId = extractIdFromLocation(r.getLocation());
                log.info("Extracted keycloakId: {}", keycloakId);

                UserRepresentation created = kc.realm(tenantId).users().get(keycloakId).toRepresentation();
                log.info("Retrieved created user representation: {}", created);

                UserModel createdModel = new UserModel();
                log.info("Created new UserModel instance");
                if (userModel.getId() != null) {
                    createdModel.setId(userModel.getId());
                    log.info("Set ID from userModel: {}", userModel.getId());
                } else {
                    createdModel.setId(new ObjectId().toHexString());
                    log.info("Generated new ID: {}", createdModel.getId());
                }
                createdModel.setKeycloakId(keycloakId);
                log.info("Set keycloakId: {}", keycloakId);
                createdModel.setTenantId(tenantId);
                log.info("Set tenantId: {}", tenantId);
                createdModel.setUsername(created.getUsername());
                log.info("Set username: {}", created.getUsername());
                createdModel.setEmail(created.getEmail());
                log.info("Set email: {}", created.getEmail());
                createdModel.setEnabled(created.isEnabled());
                log.info("Set enabled: {}", created.isEnabled());

                return Optional.of(createdModel);
            }

            if (status == 409) {
                // username/email già esistenti
                throw new BusinessRuleViolationException(
                        "Utente duplicato (username/email già in uso)",
                        USER_ALREADY_EXISTS_ERROR_CODE
                );
            }
            if (status == 400) {
                //payload invalido
                throw new TechnicalException(
                        "Payload non valido o password non conforme alla policy",
                        UNKNOW_TECHNICAL_ERROR_CREATE_USER_ERROR_CODE, new WebApplicationException()
                );
            }
            if (status == 401) {
                throw new TechnicalException(
                        "Credenziali di accesso a Keycloak non valide",
                        KEYCLOAK_UNAUTHORIZED_ERROR_CODE, new WebApplicationException()
                );
            }
            throw new TechnicalException(
                    "Errore sconosciuto durante creazione utente: " + status,
                    UNKNOW_TECHNICAL_ERROR_CREATE_USER_ERROR_CODE, new WebApplicationException(
                    "Errore sconosciuto durante creazione utente",
                    Response.status(status).build()
            )
            );

        } catch (WebApplicationException ex) {
            throw new TechnicalException(
                    "Errore IDM durante creazione utente: " + ex.getMessage(),
                    UNKNOW_TECHNICAL_ERROR_CREATE_USER_ERROR_CODE,
                    ex
            );
        } catch (Exception ex) {
            log.error("Errore sconosciuto durante creazione utente", ex);
            throw ex;
        }
    }


    private static String getIdFromLocation(Response response) {
        String location = response.getHeaderString("Location");
        return location != null ? location.substring(location.lastIndexOf('/') + 1) : null;
    }

    @Override
    public Optional<GroupModel> createGroup(GroupModel group, String realm, String keycloakParentId) {
        GroupRepresentation groupRepresentation = groupDomain2KeycloakGroupRepresentationMapper.domainObj2OutputObject(group);
        groupRepresentation.setParentId(keycloakParentId);
        log.debug("Creating group in realm: {} with parentId: {}", realm, keycloakParentId);
        try (Keycloak kc = keycloakClientFactory.buildClient();
             Response response = keycloakParentId != null ?
                     kc.realm(realm).groups().group(keycloakParentId).subGroup(groupRepresentation) :
                     kc.realm(realm).groups().add(groupRepresentation)) {
            log.debug("Response status from Keycloak: {}", response.getStatus());
            if (response.getStatus() == 201) {
                List<GroupModel> childrenModel = new ArrayList<>();
                // Get the Location header from the response
                String location = response.getHeaderString("Location");
                // Extract group ID from the URL
                String groupId = location.substring(location.lastIndexOf('/') + 1);
                group.setKeycloakId(groupId);
            }
            else if (response.getStatus() == 404) {
                if (group.getId() != null) {
                    group.setId(null);
                    return createGroup(group, realm, keycloakParentId);
                } else {
                    log.error("IDM-ERROR: Error {} during creating group", response.getStatus());
                    throw new TechnicalException("technical Error During creating group: ", UNKNOW_TECHNICAL_ERROR_CREATE_GROUP_ERROR_CODE, null);
                }
            }
            return Optional.of(group);
        } catch (WebApplicationException ex) {
            log.error("IDM-ERROR: Web application error during creating group", ex);
            throw HttpExceptionTranslator.translate(ex, "IDM-ERROR: Error during creating group");
        } catch (Exception ex) {
            log.error("IDM-ERROR: Technical error during creating group", ex);
            log.error("Error during creating group", ex);
            throw ex;
        }
    }

    @Override
    public GroupModel updateGroup(String groupId, GroupModel group, String realm, String keycloakParentId) {
        GroupModel model = getGroupById(groupId, realm)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("Gruppo corrente non trovato", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE));
        String currentParentId = group.getParentId();
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            GroupRepresentation groupRepresentation = groupDomain2KeycloakGroupRepresentationMapper.domainObj2OutputObject(group);
            groupRepresentation.setParentId(keycloakParentId);
            groupRepresentation.setId(groupId);
            kc.realm(realm).groups().group(groupId).update(groupRepresentation);
            if (keycloakParentId != null && !keycloakParentId.equals(currentParentId)) {
                createGroup(group, realm, keycloakParentId);
            }
            return group;
        } catch (WebApplicationException ex) {
            if (HttpStatus.NOT_FOUND.value() == ex.getResponse().getStatus()) {
                log.error("IDM-ERROR: Gropu with ID {} not found", groupId);
                return null;
            } else {
                throw new TechnicalException("technical Error During retrieving group by ID: ", TECHNICAL_ERROR_RETRIEVING_GROUP_ERROR_CODE, ex);
            }
        } catch (Exception ex) {
            log.error("Error during updating group", ex);
            throw ex;
        }
    }

    @Override
    public Optional<GroupModel> getGroupById(String groupId, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            GroupRepresentation group = kc.realm(realm).groups().group(groupId).toRepresentation();
            // GroupDto groupDto = groupDomain2KeycloakGroupRepresentationMapper.outputObj2DomainObj(group);
            return Optional.of(groupDomain2KeycloakGroupRepresentationMapper.outputObj2DomainObj(group));
        } catch (WebApplicationException ex) {
            if (HttpStatus.NOT_FOUND.value() == ex.getResponse().getStatus()) {
                log.error("IDM-ERROR: Gropu with ID {} not found", groupId);
                return Optional.empty();
            } else {
                throw new TechnicalException("technical Error During retrieving group by ID: ", TECHNICAL_ERROR_RETRIEVING_GROUP_ERROR_CODE, ex);
            }
        } catch (Exception ex) {
            log.error("Error during retrieving group by ID", ex);
            throw ex;
        }
    }

    @Override
    public Optional<GroupModel> getGroupByName(String groupName, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            List<GroupModel> groups = getAllGroups(realm);
            return groups.stream().filter(g -> g.getName().equals(groupName)).findFirst();
        } catch (WebApplicationException ex) {
            if (HttpStatus.NOT_FOUND.value() == ex.getResponse().getStatus()) {
                log.warn("IDM-ERROR: Gropu with name {} not found", groupName);
                return Optional.empty();
            } else {
                throw new TechnicalException("technical Error During retrieving group by ID: ", TECHNICAL_ERROR_RETRIEVING_GROUP_ERROR_CODE, ex);
            }
        } catch (Exception ex) {
            log.error("Error during retrieving group by name", ex);
            throw ex;
        }
    }

    @Override
    public List<GroupModel> getAllGroups(String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            List<GroupModel> result = new ArrayList<>();
            Queue<GroupRepresentation> queue = new LinkedList<>();
            List<GroupRepresentation> topLevelGroups = kc.realm(realm).groups().groups();
            for (GroupRepresentation g : topLevelGroups) {
                GroupRepresentation fullGroup = kc.realm(realm).groups().group(g.getId()).toRepresentation();
                queue.add(fullGroup);
            }
            while (!queue.isEmpty()) {
                GroupRepresentation group = queue.poll();
                result.add(groupDomain2KeycloakGroupRepresentationMapper.outputObj2DomainObj(group));
                List<GroupRepresentation> subGroups = group.getSubGroups();
                if (subGroups != null && !subGroups.isEmpty()) {
                    for (GroupRepresentation sub : subGroups) {
                        GroupRepresentation fullSubGroup = kc.realm(realm).groups().group(sub.getId()).toRepresentation();
                        queue.add(fullSubGroup);
                    }
                }
            }
            return result;
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during retrieving all groups"
            );
        } catch (Exception ex) {
            log.error("Error during retrieving all groups", ex);
            throw ex;
        }
    }

    @Override
    public void deleteGroup(String groupId, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            kc.realm(realm).groups().group(groupId).remove();
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during deleting group with ID " + groupId
            );
        } catch (Exception ex) {
            log.error("Error during deleting group", ex);
            throw ex;
        }
    }

    @Override
    public List<GroupModel> getGroupsByUser(String userId, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            List<GroupModel> result = new ArrayList<GroupModel>();
            List<GroupRepresentation> kcGroups = kc.realm(realm).users().get(userId).groups();
            for (GroupRepresentation g : kcGroups) {
                result.add(groupDomain2KeycloakGroupRepresentationMapper.outputObj2DomainObj(g));
            }
            return result;
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during retrieving groups of user with ID " + userId
            );
        } catch (Exception ex) {
            log.error("Error during retrieving groups of user", ex);
            throw ex;
        }
    }

    @Override
    public void addUserToGroup(String userId, String groupId, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            kc.realm(realm).users().get(userId).joinGroup(groupId);
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during adding user " + userId + " to group " + groupId
            );
        } catch (Exception ex) {
            log.error("Error during adding user to group", ex);
            throw ex;
        }
    }

    @Override
    public void removeUserFromGroup(String userId, String groupId, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            kc.realm(realm).users().get(userId).leaveGroup(groupId);
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during removing user " + userId + " from group " + groupId
            );
        } catch (Exception ex) {
            log.error("Error during removing user from group", ex);
            throw ex;
        }
    }

    @Override
    public List<GroupModel> getAllRootGroups(String realm) throws Exception {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        log.info("[Session: {}] Method: getAllRootGroups", sessionId);
        log.info("[Session: {}] realm: {}", sessionId, realm);
        try {
            List<GroupModel> allGroups = this.getAllGroups(realm);
            log.info("[Session: {}] Retrieved all groups size: {}", sessionId, allGroups.size());
            List<GroupModel> rootGroups = allGroups.stream().filter(r -> r.getChildrenGroups().isEmpty())
                    .collect(Collectors.toList());
            log.info("[Session: {}] Filtered root groups size: {}", sessionId, rootGroups.size());
            return rootGroups;
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during retrieving root groups for realm " + realm
            );
        } catch (Exception ex) {
            log.error("Error during retrieving root groups", ex);
            throw ex;
        }
    }

    @Override
    public List<GroupModel> getRootGroupsByUser(String userId, String realm) throws Exception {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        log.info("[Session: {}] Method: getRootGroupsByUser", sessionId);
        log.info("[Session: {}] userId: {}", sessionId, userId);
        log.info("[Session: {}] realm: {}", sessionId, realm);
        try {
            List<GroupModel> allGroups = this.getRootGroupsByUser(userId, realm);
            log.info("[Session: {}] Retrieved all groups size: {}", sessionId, allGroups.size());
            List<GroupModel> rootGroups = allGroups.stream().filter(r -> r.getChildrenGroups().isEmpty())
                    .collect(Collectors.toList());
            log.info("[Session: {}] Filtered root groups size: {}", sessionId, rootGroups.size());
            return rootGroups;
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during retrieving root groups by user for realm " + realm + " and user " + userId
            );
        } catch (Exception ex) {
            log.error("Error during retrieving root groups by user", ex);
            throw ex;
        }
    }

    @Override
    public Optional<RoleModel> getRoleByName(String roleName, String realm) {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        log.info("[Session: {}] Method: getRoleByName", sessionId);
        log.info("[Session: {}] roleName: {}", sessionId, roleName);
        log.info("[Session: {}] realm: {}", sessionId, realm);
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            RoleRepresentation roleRepresentation = kc.realm(realm).roles().get(roleName).toRepresentation();
            log.info("[Session: {}] Retrieved role representation: {}", sessionId, roleRepresentation);
            RoleModel roleModel = roleDomain2KeycloakRoleRepresentationMapper.outputObj2DomainObj(roleRepresentation);
            log.info("[Session: {}] Mapped role model: {}", sessionId, roleModel);
            return Optional.of(roleModel);
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during retrieving role with ID " + roleName
            );
        } catch (Exception ex) {
            log.error("Error during retrieving role", ex);
            throw ex;
        }
    }


    @Override
    public List<RoleModel> getAllRoles(String realm) {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        log.info("[Session: {}] Method: getAllRoles", sessionId);
        log.info("[Session: {}] realm: {}", sessionId, realm);
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            List<RoleRepresentation> list = kc.realm(realm).roles().list();
            log.info("[Session: {}] Retrieved roles list size: {}", sessionId, list.size());
            List<RoleModel> roleModels = list.stream()
                    .map(roleDomain2KeycloakRoleRepresentationMapper::outputObj2DomainObj)
                    .toList();
            log.info("[Session: {}] Mapped role models size: {}", sessionId, roleModels.size());
            return roleModels;
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during retrieving all roles"
            );
        } catch (Exception ex) {
            log.error("Error during retrieving all roles", ex);
            throw ex;
        }
    }

    @Override
    public List<RoleModel> getRolesByGroup(String groupId, String realm) {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        log.info("[Session: {}] Method: getRolesByGroup", sessionId);
        log.info("[Session: {}] groupId: {}", sessionId, groupId);
        log.info("[Session: {}] realm: {}", sessionId, realm);
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            GroupResource groupResource = kc.realm(realm).groups().group(groupId);
            log.info("[Session: {}] Retrieved group resource", sessionId);
            List<RoleRepresentation> resultRoles = groupResource.roles().realmLevel().listAll();
            log.info("[Session: {}] Retrieved roles list size: {}", sessionId, resultRoles.size());
            List<RoleModel> roleModels = resultRoles.stream()
                    .map(roleDomain2KeycloakRoleRepresentationMapper::outputObj2DomainObj)
                    .toList();
            log.info("[Session: {}] Mapped role models size: {}", sessionId, roleModels.size());
            return roleModels;
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during retrieving roles for group with ID " + groupId
            );
        } catch (Exception ex) {
            log.error("Error during retrieving roles for group", ex);
            throw ex;
        }
    }

    @Override
    public Optional<RoleModel> createRole(RoleModel role, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            kc.realm(realm).roles().create(roleDomain2KeycloakRoleRepresentationMapper.domainObj2OutputObject(role));
            RoleRepresentation createdRole = kc.realm(realm).roles().get(role.getName()).toRepresentation();
            role.setKeycloakId(createdRole.getId());
            return Optional.of(role);
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during creating role"
            );
        } catch (Exception ex) {
            log.error("Error during creating role", ex);
            throw ex;
        }
    }

    @Override
    public Optional<RoleModel> updateRole(String roleId, RoleModel role, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            RoleResource roleResource = kc.realm(realm).roles().get(role.getName());
            roleResource.update(roleDomain2KeycloakRoleRepresentationMapper.domainObj2OutputObject(role));
            return Optional.of(role);
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during updating role with ID " + roleId
            );
        } catch (Exception ex) {
            log.error("Error during updating role", ex);
            throw ex;
        }
    }


    @Override
    public void deleteRole(String roleName, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            RoleResource roleResource = kc.realm(realm).roles().get(roleName);
            roleResource.remove();
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during deleting role with ID " + roleName
            );
        } catch (Exception ex) {
            log.error("Error during deleting role", ex);
            throw ex;
        }
    }

    @Override
    public void assignRoleToGroup(String groupId, String roleName, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            RoleRepresentation role = kc.realm(realm).roles().get(roleName).toRepresentation();
            kc.realm(realm)
                    .groups()
                    .group(groupId)
                    .roles()
                    .realmLevel()
                    .add(List.of(role));
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(ex, "IDM-ERROR: Error during assigning role " + roleName + " to group " + groupId);
        } catch (Exception ex) {
            log.error("Error during assigning role " + roleName + " to group " + groupId, ex);
            throw ex;
        }
    }

    @Override
    public void removeRoleFromGroup(String groupId, String roleName, String realm) {
        try (Keycloak kc = keycloakClientFactory.buildClient();) {
            RoleRepresentation role = kc.realm(realm).roles().get(roleName).toRepresentation();
            kc.realm(realm)
                    .groups()
                    .group(groupId)
                    .roles()
                    .realmLevel()
                    .remove(List.of(role));
        } catch (WebApplicationException ex) {
            throw HttpExceptionTranslator.translate(
                    ex, "IDM-ERROR: Error during removing role " + roleName + " from group " + groupId
            );
        } catch (Exception ex) {
            log.error("Error during removing role " + roleName + " from group " + groupId, ex);
            throw ex;
        }
    }

    @Override
    public void resetUserPasswordTemporary(String realm, String keycloakUserId, String tempPassword) {
        try (Keycloak kc = keycloakClientFactory.buildClient()) {
            var cred = new CredentialRepresentation();
            cred.setType(CredentialRepresentation.PASSWORD);
            cred.setValue(tempPassword);
            cred.setTemporary(true);

            kc.realm(realm)
                    .users()
                    .get(keycloakUserId)
                    .resetPassword(cred);

        } catch (WebApplicationException ex) {
            int status = ex.getResponse() != null ? ex.getResponse().getStatus() : -1;
            String body = null;
            try {
                if (ex.getResponse() != null && ex.getResponse().hasEntity())
                    body = ex.getResponse().readEntity(String.class);
            } catch (Exception ignore) {
                log.error("Error during retrieving user password from keycloak", ignore);
            }
            String msg = "Errore IDM durante reset password temporanea"
                    + (status > 0 ? " (HTTP " + status + ")" : "")
                    + (body != null ? ": " + body : "");
            throw new TechnicalException(msg, UNKNOW_TECHNICAL_ERROR_CREATE_USER_ERROR_CODE, ex);
        } catch (Exception ex) {
            log.error("Error during reset password temporanea", ex);
            throw ex;
        }
    }

    @Override
    public void logoutUserSessions(String realm, String keycloakUserId) {
        try (Keycloak kc = keycloakClientFactory.buildClient()) {
            kc.realm(realm).users().get(keycloakUserId).logout();
        } catch (WebApplicationException ex) {
            int status = ex.getResponse() != null ? ex.getResponse().getStatus() : -1;
            String body = null;
            try {
                if (ex.getResponse() != null && ex.getResponse().hasEntity())
                    body = ex.getResponse().readEntity(String.class);
            } catch (Exception ignore) {
                log.error("Error during retrieving user password from keycloak", ignore);
            }
            throw new TechnicalException("Errore IDM durante logout utente"
                    + (status > 0 ? " (HTTP " + status + ")" : "")
                    + (body != null ? ": " + body : ""),
                    UNKNOW_TECHNICAL_ERROR_CREATE_USER_ERROR_CODE, ex);
        } catch (Exception ex) {
            log.error("Error during logout utente", ex);
            throw ex;
        }
    }
}
