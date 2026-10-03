package it.csa.sinergia.engine.infrastructure.idm;

import it.csa.sinergia.engine.application.outputport.IdentiyManagementOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementazione di IdentiyManagementOutputPort senza Keycloak (auth.mode=local).
 * Legge e scrive direttamente su MongoDB — nessuna connessione a Keycloak.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
@SuppressWarnings({"unchecked", "rawtypes"})
public class LocalIdentityManagementAdapter implements IdentiyManagementOutputPort {

    @Autowired
    private MongoDbOutputPort mongoDb;

    @Value("${microservice.user-manager}")
    private String userManagerBaseUrl;

    private final RestTemplate localAuthRestTemplate = new RestTemplate();

    /**
     * Propaga la password locale a zoon-user-manager (hash BCrypt su ana_utn_tab).
     * Se la riga non esiste ancora, user-manager la crea (upsert) usando username/email.
     */
    private void pushLocalPassword(String jcrUuid, String password, String username, String email) {
        if (password == null || password.isBlank()) {
            log.warn("[LocalIDM] pushLocalPassword: password vuota per uuid {} — salto", jcrUuid);
            return;
        }
        String url = userManagerBaseUrl.replaceAll("/+$", "")
                + "/sinergia-user-manager/api/internal/local-auth/password";
        Map<String, String> body = new HashMap<>();
        body.put("jcrUuid", jcrUuid);
        body.put("newPassword", password);
        if (username != null) body.put("username", username);
        if (email != null) body.put("email", email);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        try {
            localAuthRestTemplate.exchange(url, HttpMethod.PUT, new HttpEntity<>(body, headers), Void.class);
            log.info("[LocalIDM] Password locale impostata per uuid {} (user {})", jcrUuid, username);
        } catch (Exception e) {
            log.error("[LocalIDM] Impossibile impostare la password locale per uuid {}: {}", jcrUuid, e.getMessage());
            throw new RuntimeException("Impostazione password locale fallita per l'utente "
                    + (username != null ? username : jcrUuid), e);
        }
    }

    // --- USERS ---

    @Override
    public Optional<UserModel> getUserById(String userId, String realm) {
        return mongoDb.findDocumentByFieldEqualsTo(
                "keycloakId", userId, realm, PersistenceConstant.ZOON_USER_COLLECTION, UserModel.class);
    }

    @Override
    public List<UserModel> getAllUsers(String realm) {
        return mongoDb.findAllNotDeleted(realm, PersistenceConstant.ZOON_USER_COLLECTION, UserModel.class);
    }

    @Override
    public Optional<UserModel> createUser(UserModel user, String realm) {
        // FIX (Piero Geraci): l'adapter locale simula Keycloak e deve solo assegnare il keycloakId.
        // Il salvataggio del documento su Mongo è responsabilità di UserService (UserSinergiaDocument):
        // persistere qui anche il domain model creava un secondo documento spurio (con _id "null")
        // nella stessa collection, corrompendo le letture (ConversionFailedException String->ObjectId).
        user.setKeycloakId(UUID.randomUUID().toString());
        log.info("[LocalIDM] createUser: {} keycloakId={}", user.getUsername(), user.getKeycloakId());
        return Optional.of(user);
    }

    @Override
    public Optional<UserModel> createUserWithTempPassword(UserModel userModel, String tenantId,
                                                           String temporaryPassword, boolean temporary) {
        Optional<UserModel> created = createUser(userModel, tenantId);
        // Propaga la password a zoon-user-manager, altrimenti l'utente creato
        // dall'Admin UI non potrebbe mai autenticarsi in auth.mode=local.
        created.ifPresent(u -> pushLocalPassword(u.getKeycloakId(), temporaryPassword,
                u.getUsername(), u.getEmail()));
        return created;
    }

    @Override
    public UserModel updateUser(String userId, UserModel user, String realm) {
        Optional<UserModel> existing = getUserById(userId, realm);
        if (existing.isEmpty()) throw new RuntimeException("[LocalIDM] Utente non trovato: " + userId);
        UserModel toUpdate = existing.get();
        if (user.getFirstName()  != null) toUpdate.setFirstName(user.getFirstName());
        if (user.getLastName()   != null) toUpdate.setLastName(user.getLastName());
        if (user.getEmail()      != null) toUpdate.setEmail(user.getEmail());
        if (user.getEnabled()    != null) toUpdate.setEnabled(user.getEnabled());
        if (user.getUsername()   != null) toUpdate.setUsername(user.getUsername());
        // FIX (Piero Geraci): niente mongoDb.update con il domain model UserModel — accetta solo
        // BaseSinergiaDocument e lanciava ClassCastException (500 su assegnazione ruolo a utente).
        // La persistenza dello UserSinergiaDocument è già responsabilità dei Service chiamanti.
        return toUpdate;
    }

    @Override
    public boolean deleteUser(String userId, String realm) {
        return getUserById(userId, realm)
                .filter(u -> u.getId() != null)
                .map(u -> mongoDb.logicalDelete(new ObjectId(u.getId()), realm,
                        PersistenceConstant.ZOON_USER_COLLECTION, "system"))
                .orElse(false);
    }

    @Override
    public void resetUserPasswordTemporary(String realm, String keycloakUserId, String tempPassword) {
        // Delegato a zoon-user-manager via endpoint /api/internal/local-auth/password.
        // Recuperiamo username/email da Mongo per consentire l'upsert lato user-manager.
        Optional<UserModel> user = getUserById(keycloakUserId, realm);
        pushLocalPassword(keycloakUserId, tempPassword,
                user.map(UserModel::getUsername).orElse(null),
                user.map(UserModel::getEmail).orElse(null));
    }

    @Override
    public void logoutUserSessions(String realm, String keycloakUserId) {
        log.debug("[LocalIDM] logoutUserSessions: no-op in local mode");
    }

    // --- GROUPS ---

    @Override
    public Optional<GroupModel> getGroupById(String groupId, String realm) {
        return mongoDb.findDocumentByFieldEqualsTo(
                "keycloakId", groupId, realm, PersistenceConstant.ZOON_GROUP_COLLECTION, GroupModel.class);
    }

    @Override
    public Optional<GroupModel> getGroupByName(String groupName, String realm) throws Exception {
        return mongoDb.findDocumentByFieldEqualsTo(
                "name", groupName, realm, PersistenceConstant.ZOON_GROUP_COLLECTION, GroupModel.class);
    }

    @Override
    public List<GroupModel> getAllGroups(String realm) throws Exception {
        return mongoDb.findAllNotDeleted(realm, PersistenceConstant.ZOON_GROUP_COLLECTION, GroupModel.class);
    }

    @Override
    public Optional<GroupModel> createGroup(GroupModel group, String realm, String keycloakParentId) {
        // FIX (Piero Geraci): come per createUser — solo assegnazione del keycloakId, nessuna
        // persistenza: GroupService salva già il GroupSinergiaDocument nella stessa collection.
        group.setKeycloakId(UUID.randomUUID().toString());
        log.info("[LocalIDM] createGroup: {} keycloakId={}", group.getName(), group.getKeycloakId());
        return Optional.of(group);
    }

    @Override
    public GroupModel updateGroup(String groupId, GroupModel group, String realm, String keycloakParentId) {
        Optional<GroupModel> existing = getGroupById(groupId, realm);
        if (existing.isEmpty()) throw new RuntimeException("[LocalIDM] Gruppo non trovato: " + groupId);
        GroupModel toUpdate = existing.get();
        if (group.getName()     != null) toUpdate.setName(group.getName());
        if (group.getLabel()    != null) toUpdate.setLabel(group.getLabel());
        if (group.getParentId() != null) toUpdate.setParentId(group.getParentId());
        // FIX (Piero Geraci): non persistere qui il domain model — mongoDb.update si aspetta un
        // BaseSinergiaDocument e lanciava ClassCastException (500 su assign role to group). Come per
        // createUser/createGroup, la persistenza del GroupSinergiaDocument è responsabilità del Service.
        if (group.getChildrenRoles()  != null) toUpdate.setChildrenRoles(group.getChildrenRoles());
        if (group.getChildrenGroups() != null) toUpdate.setChildrenGroups(group.getChildrenGroups());
        return toUpdate;
    }

    @Override
    public void deleteGroup(String groupId, String realm) throws Exception {
        getGroupById(groupId, realm).filter(g -> g.getId() != null)
                .ifPresent(g -> mongoDb.logicalDelete(new ObjectId(g.getId()),
                        realm, PersistenceConstant.ZOON_GROUP_COLLECTION, "system"));
    }

    @Override
    public List<GroupModel> getGroupsByUser(String userId, String realm) throws Exception {
        return mongoDb.findDocumentListByFieldEqualsTo(
                "userId", userId, realm, PersistenceConstant.ZOON_GROUP_COLLECTION, GroupModel.class);
    }

    @Override
    public void addUserToGroup(String userId, String groupId, String realm) throws Exception {
        log.info("[LocalIDM] addUserToGroup: user={} group={}", userId, groupId);
    }

    @Override
    public void removeUserFromGroup(String userId, String groupId, String realm) throws Exception {
        log.info("[LocalIDM] removeUserFromGroup: user={} group={}", userId, groupId);
    }

    @Override
    public List<GroupModel> getAllRootGroups(String realm) throws Exception {
        return mongoDb.findDocumentListByFieldEqualsTo(
                "parentId", null, realm, PersistenceConstant.ZOON_GROUP_COLLECTION, GroupModel.class);
    }

    @Override
    public List<GroupModel> getRootGroupsByUser(String userId, String realm) throws Exception {
        return getGroupsByUser(userId, realm).stream()
                .filter(g -> g.getParentId() == null)
                .collect(Collectors.toList());
    }

    // --- ROLES ---

    @Override
    public Optional<RoleModel> getRoleByName(String roleName, String realm) {
        return mongoDb.findDocumentByFieldEqualsTo(
                "name", roleName, realm, PersistenceConstant.ZOON_ROLE_COLLECTION, RoleModel.class);
    }

    @Override
    public List<RoleModel> getAllRoles(String realm) throws Exception {
        return mongoDb.findAllNotDeleted(realm, PersistenceConstant.ZOON_ROLE_COLLECTION, RoleModel.class);
    }

    @Override
    public List<RoleModel> getRolesByGroup(String groupId, String realm) throws Exception {
        return mongoDb.findDocumentListByFieldEqualsTo(
                "associatedGroupId", groupId, realm, PersistenceConstant.ZOON_ROLE_COLLECTION, RoleModel.class);
    }

    @Override
    public Optional<RoleModel> createRole(RoleModel role, String realm) {
        // FIX (Piero Geraci): come per createUser/createGroup — solo assegnazione del keycloakId,
        // nessuna persistenza: RoleService salva già il RoleSinergiaDocument nella stessa collection.
        role.setKeycloakId(UUID.randomUUID().toString());
        log.info("[LocalIDM] createRole: {} keycloakId={}", role.getName(), role.getKeycloakId());
        return Optional.of(role);
    }

    @Override
    public Optional<RoleModel> updateRole(String roleId, RoleModel role, String realm) {
        return mongoDb.findDocumentByFieldEqualsTo(
                        "keycloakId", roleId, realm, PersistenceConstant.ZOON_ROLE_COLLECTION, RoleModel.class)
                .map(existingRaw -> {
                    RoleModel existing = (RoleModel) existingRaw;
                    if (role.getName()  != null) existing.setName(role.getName());
                    if (role.getLabel() != null) existing.setLabel(role.getLabel());
                    // FIX (Piero Geraci): niente mongoDb.update con il domain model (ClassCastException);
                    // la persistenza del RoleSinergiaDocument è responsabilità del Service chiamante.
                    return existing;
                });
    }

    @Override
    public void deleteRole(String roleId, String realm) {
        mongoDb.findDocumentByFieldEqualsTo(
                        "keycloakId", roleId, realm, PersistenceConstant.ZOON_ROLE_COLLECTION, RoleModel.class)
                .ifPresent(rRaw -> {
                    RoleModel r = (RoleModel) rRaw;
                    if (r.getId() != null)
                        mongoDb.logicalDelete(new ObjectId(r.getId()),
                                realm, PersistenceConstant.ZOON_ROLE_COLLECTION, "system");
                });
    }

    @Override
    public void assignRoleToGroup(String groupKeycloakId, String roleName, String realm) throws Exception {
        // FIX (Piero Geraci): mongoDb.update(...) accetta solo BaseSinergiaDocument e con il domain
        // model RoleModel lanciava ClassCastException (500 su POST /api/identity/assign/group).
        // NB: il chiamante (GroupService) passa il keycloakId del gruppo — va risolto nel suo
        // id Mongo applicativo prima di persisterlo in associatedGroupId (che è un ObjectId),
        // altrimenti getGroupByRoleId e le relazioni successive falliscono.
        Optional<GroupModel> group = getGroupById(groupKeycloakId, realm); // getGroupById cerca per keycloakId
        if (group.isEmpty() || group.get().getId() == null) {
            log.warn("[LocalIDM] assignRoleToGroup: gruppo con keycloakId {} non trovato", groupKeycloakId);
            return;
        }
        String groupMongoId = group.get().getId();
        getRoleByName(roleName, realm)
                .filter(r -> r.getId() != null)
                .ifPresent(r -> mongoDb.replaceFieldValue(new ObjectId(r.getId()), "associatedGroupId",
                        groupMongoId, null, null, realm, PersistenceConstant.ZOON_ROLE_COLLECTION, "system"));
    }

    @Override
    public void removeRoleFromGroup(String groupKeycloakId, String roleName, String realm) {
        // FIX (Piero Geraci): stesso problema di assignRoleToGroup — update parziale per _id.
        // replaceFieldValue rifiuta i valori null: per "scollegare" il ruolo si usa stringa vuota,
        // che non matcha mai un ObjectId nelle query per associatedGroupId ed è blank per i check.
        getRoleByName(roleName, realm)
                .filter(r -> r.getId() != null)
                .ifPresent(r -> mongoDb.replaceFieldValue(new ObjectId(r.getId()), "associatedGroupId",
                        "", null, null, realm, PersistenceConstant.ZOON_ROLE_COLLECTION, "system"));
    }
}
