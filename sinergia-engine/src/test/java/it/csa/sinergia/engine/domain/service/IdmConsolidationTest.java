package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerRS;
import it.csa.sinergia.engine.application.inputport.GroupManagementInterface;
import it.csa.sinergia.engine.application.inputport.IdentityManagement;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.infrastructure.idm.IdentityManagementAdapter;
import it.csa.sinergia.engine.infrastructure.idm.KcTestUtil;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.BUSINESS_CENTRAL_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;


@ActiveProfiles("consolidation-test")
@Slf4j
@SpringBootTest
class IdmConsolidationTest extends TestContainersManagerRS {

    @Autowired JwtDecoder jwtDecoder;

    @Autowired SecurityUtils securityUtils;

    @Autowired
    private IdentityManagementAdapter identityManagementAdapter;

    @Autowired
    private GroupManagementInterface groupServiceTXFacade;

    @Autowired
    private UserManagementInterface userServiceTXFacade;

    @Autowired
    private IdentityManagement identityServiceTXFacade;

    @Autowired
    private RoleManagementInterface roleServiceTXFacade;

    @Autowired
    private MongoDbAdapter<JbpmServerConfigDocument> jbpmServerConfigDocumentmongoDbAdapter;

    private static final String USER = "tester";


    void authenticate() {
        String accessToken = KcTestUtil.obtainAccessToken(REALM, CLIENT_ID, TESTUSER, TESTPASSWORD, keycloak.getFirstMappedPort() , keycloak.getHost());


        KcTestUtil.authenticateWithAccessToken(jwtDecoder, accessToken);

        // Ora leggiamo il token decodificato per estrarre i dati
        Jwt jwt = jwtDecoder.decode(accessToken);

        // Prendiamo il claim "preferred_username" o "sub"
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null) {
            username = jwt.getSubject();
        }
        if (username == null) {
            username = "testuser"; // fallback di sicurezza
        }

        // Ricrea l'autenticazione corretta con il nome utente
        JwtAuthenticationToken fixedAuth = new JwtAuthenticationToken(jwt, List.of(), username);

        // Sovrascrivi il contesto di sicurezza con quello corretto
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(fixedAuth);
        SecurityContextHolder.setContext(context);
    }

    @BeforeAll
    void setupAll() {

        //scrivo la configurazione dinamica del business cental su mongodb

        String businessCentralUrl = "http://"+kieWorkbench.getHost()+":"+kieWorkbench.getFirstMappedPort()+"/business-central/rest/";

        // Check if configuration already exists
        Optional<JbpmServerConfigDocument> existingConfig = jbpmServerConfigDocumentmongoDbAdapter.findDocumentByFieldEqualsTo(
                "tenantId", REALM, MASTER_DB_NAME, BUSINESS_CENTRAL_CONFIG_COLLECTION, JbpmServerConfigDocument.class);

        JbpmServerConfigDocument businessCentralTenantConfig;
        if (existingConfig.isPresent()) {
            // Update existing configuration
            businessCentralTenantConfig = existingConfig.get();
            businessCentralTenantConfig.setUrl(businessCentralUrl);
            log.info("Updating Business Central config for tenant '{}'", REALM);
        } else {
            // Create new configuration
            businessCentralTenantConfig = new JbpmServerConfigDocument();
            businessCentralTenantConfig.setTenantId(REALM);
            businessCentralTenantConfig.setUrl(businessCentralUrl);
            businessCentralTenantConfig.setUsername("admin");
            businessCentralTenantConfig.setPassword("admin");
            log.info("Creating new Business Central config for tenant '{}'", REALM);
        }

        jbpmServerConfigDocumentmongoDbAdapter.save(businessCentralTenantConfig, MASTER_DB_NAME, BUSINESS_CENTRAL_CONFIG_COLLECTION);

        // Verify configuration
        Optional<JbpmServerConfigDocument> savedConfig = jbpmServerConfigDocumentmongoDbAdapter.findDocumentByFieldEqualsTo(
                "tenantId", REALM, MASTER_DB_NAME, BUSINESS_CENTRAL_CONFIG_COLLECTION, JbpmServerConfigDocument.class);
        if (savedConfig.isEmpty()) {
            throw new RuntimeException("Failed to create/update Business Central configuration for tenant " + REALM);
        }
        log.info("Business Central configuration for tenant {}: {}", REALM, savedConfig.get());
    }

    @BeforeEach
    void setup() {
        authenticate();

    }

    private SinergiaProfileModel buildProfile(String userId, String roleId, String roleName, String name){
        SinergiaProfileModel profile = new SinergiaProfileModel();
        profile.setId(new ObjectId());
        profile.setName(name);
        profile.setUserId(new ObjectId(userId));
        profile.setUserFullName("Test User");
        profile.setRoleId(new ObjectId(roleId));
        profile.setRoleName(roleName);
        profile.setLabel(name);
        profile.setEmail(name + "@test.com");
        return profile;
    }

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    private RoleModel createTestRole(String roleName) {
        RoleModel role = new RoleModel();
        //setto random id
        role.setId(new ObjectId(new Date()).toString());
        //role.setKeycloakId(role.getId());
        role.setName(roleName);
        role.setSearchable(true);
        role.setEnabled(true);

        return role;
    }

    private UserModel createTestUser(String username) {
        UserModel user = new UserModel();
        user.setUsername(username);
        user.setPassword("TestPassword123!");
        user.setEmail(username + "@example.com");
        user.setFirstName("Test");
        user.setLastName("User");
        user.setCreationUser(USER);
        user.setSearchable(true);
        return user;
    }

    private GroupModel createTestGroup(String groupName) {
        GroupModel group = new GroupModel();
        group.setId(new ObjectId(new Date()).toString());
        group.setName(groupName);
        group.setEnabled(true);
        group.setSearchable(true);
        group.setLabel(groupName + "_label");
        group.setChildrenRoles(new ArrayList<>());
        group.setChildrenGroups(new ArrayList<>());

        return group;
    }

    @Test
    void createUser_rollback(){
        UserModel user = createTestUser("testuser-rollback-4-" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();

        //check size before
        int sizeBefore = userServiceTXFacade.getAllUsers(tenantId).size();
        int sizeBeforeKc = identityManagementAdapter.getAllUsers(tenantId).size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class , () -> {
            userServiceTXFacade.createUser(user, tenantId, USER, true);
        });

        //check size after
        int sizeAfter = userServiceTXFacade.getAllUsers(tenantId).size();
        int sizeAfterKc = identityManagementAdapter.getAllUsers(tenantId).size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);
    }

    @Test
    void modifyUser_rollback(){
        UserModel user = createTestUser("testuser-" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        UserModel created = userServiceTXFacade.createUser(user, tenantId, USER, false);
        Optional<UserModel> userKc = identityManagementAdapter.getUserById(created.getKeycloakId(), tenantId);

        //check before
        String firstNameBefore = created.getFirstName();
        String firstNameBeforeKc = userKc.get().getFirstName();

        created.setFirstName("ModifiedName");

        //it should fail

        Assertions.assertThrows(TechnicalException.class , () ->
            userServiceTXFacade.modifyUser(created.getId(), created, tenantId, USER, true)
        );


        //check after
        UserModel userAfter = userServiceTXFacade.getUserById(created.getId(), tenantId);
        Optional<UserModel> userAfterKc = identityManagementAdapter.getUserById(created.getKeycloakId(), securityUtils.getRealmNameFromToken());
        Assertions.assertEquals(firstNameBeforeKc, userAfterKc.get().getFirstName());
        Assertions.assertEquals(firstNameBefore, userAfter.getFirstName());

        userServiceTXFacade.deleteUser(userAfter.getId(), tenantId, USER, false);

    }

    @Test
    void createRole_rollback(){
        RoleModel role = createTestRole("role-" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();

        //check size before
        int sizeBefore = roleServiceTXFacade.getAllRoles(tenantId).size();
        int sizeBeforeKc = identityManagementAdapter.getAllRoles(tenantId).size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class , () -> {
            roleServiceTXFacade.createRole(role, tenantId, USER, true);
        });


        //check size after
        int sizeAfter = roleServiceTXFacade.getAllRoles(tenantId).size();
        int sizeAfterKc = identityManagementAdapter.getAllRoles(tenantId).size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);
    }

    @Test
    void deleteRole_rollback() {
        RoleModel role = createTestRole("test-role-rollback-3");
        RoleModel created = roleServiceTXFacade.createRole(role, securityUtils.getRealmNameFromToken(), USER, false);
        created.setKeycloakId(role.getKeycloakId());
        String tenantId = securityUtils.getRealmNameFromToken();

        //check size before
        int sizeBefore = roleServiceTXFacade.getAllRoles(tenantId).size();
        int sizeBeforeKc = identityManagementAdapter.getAllRoles(tenantId).size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class , () ->
            roleServiceTXFacade.deleteRole(created.getId(), tenantId, USER, true)
        );

        //check size after
        int sizeAfter = roleServiceTXFacade.getAllRoles(tenantId).size();
        int sizeAfterKc = identityManagementAdapter.getAllRoles(tenantId).size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);

        roleServiceTXFacade.deleteRole(created.getId(), tenantId, USER, false);
    }

    @Test
    void createGroup_rollback(){
        GroupModel group = createTestGroup("test-group-rollback-2");
        group.setKeycloakId(group.getId());
        String tenantId = securityUtils.getRealmNameFromToken();

        //check size before
        int sizeBefore = groupServiceTXFacade.getAllGroups(tenantId).size();
        int sizeBeforeKc = identityManagementAdapter.getAllGroups(tenantId).size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class , () -> {
            groupServiceTXFacade.createGroup(group, tenantId, USER, true);
        });


        //check size after
        int sizeAfter = groupServiceTXFacade.getAllGroups(tenantId).size();
        int sizeAfterKc = identityManagementAdapter.getAllGroups(tenantId).size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);
    }

    @Test
    void deleteGroup_rollback() throws Exception {
        GroupModel group = createTestGroup("test-group-rollback-2" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel created = groupServiceTXFacade.createGroup(group, tenantId, USER, false);


        //check size before
        int sizeBefore = groupServiceTXFacade.getAllGroups(tenantId).size();
        int sizeBeforeKc = identityManagementAdapter.getAllGroups(tenantId).size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class , () ->
            groupServiceTXFacade.deleteGroup(created.getId(), tenantId, USER, true)
        );


        //check size after
        int sizeAfter = groupServiceTXFacade.getAllGroups(tenantId).size();
        int sizeAfterKc = identityManagementAdapter.getAllGroups(tenantId).size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);

        groupServiceTXFacade.deleteGroup(created.getId(), tenantId, USER, false);
    }

    @Test
    void updateGroup_rollback() throws Exception {
        GroupModel group = createTestGroup("test-group-update-rollback-1" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel created = groupServiceTXFacade.createGroup( group, tenantId, USER, false);
        Optional<GroupModel> groupKc = identityManagementAdapter.getGroupById(created.getKeycloakId(), tenantId);


        //check before
        String labelBefore = created.getLabel();
        String labelBeforeKC = groupKc.get().getLabel();

        created.setLabel("modified-label");

        //it should fail
        Assertions.assertThrows(TechnicalException.class , () ->
            groupServiceTXFacade.updateGroup(created.getId(), created, tenantId, USER, true)
        );

        //check after
        GroupModel groupAfter = groupServiceTXFacade.getGroupById(created.getId(), tenantId);
        Optional<GroupModel> groupAfterKc = identityManagementAdapter.getGroupById(created.getKeycloakId(), tenantId);
        Assertions.assertEquals(labelBeforeKC, groupAfterKc.get().getLabel());
        Assertions.assertEquals(labelBefore, groupAfter.getLabel());

        groupServiceTXFacade.deleteGroup(created.getId(), tenantId, USER, false);

    }

    @Test
    void assignRoleToGroup_group_rollback() throws Exception {
        GroupModel group = createTestGroup("test-group-assign-role-rollback-1" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel created = groupServiceTXFacade.createGroup( group, tenantId, USER, false);

        RoleModel role = createTestRole("test-role-assign-role-rollback-1" + new ObjectId().toHexString());
        RoleModel createdRole = roleServiceTXFacade.createRole(role, tenantId, USER, false);

        //check before
        int sizeBefore = created.getChildrenRoles().size();
        Optional<GroupModel> groupKc = identityManagementAdapter.getGroupById(created.getKeycloakId(), tenantId);
        int sizeBeforeKc = groupKc.get().getChildrenRoles().size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class , () ->
            groupServiceTXFacade.assignRoleToGroup(created.getId(), createdRole, tenantId, USER, true)
        );

        //check after
        GroupModel groupAfter = groupServiceTXFacade.getGroupById(created.getId(), tenantId);
        Optional<GroupModel> groupAfterKc = identityManagementAdapter.getGroupById(created.getKeycloakId(), tenantId);
        int sizeAfter = groupAfter.getChildrenRoles().size();
        int sizeAfterKc = groupAfterKc.get().getChildrenRoles().size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);

        groupServiceTXFacade.deleteGroup(created.getId(), tenantId, USER, false);
        roleServiceTXFacade.deleteRole(createdRole.getId(), tenantId, USER, false);

    }

    @Test
    void removeRoleFromGroup_rollback() throws Exception {
        GroupModel group = createTestGroup("group-" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel created = groupServiceTXFacade.createGroup( group, tenantId, USER, false);

        RoleModel role = createTestRole("role-" + new ObjectId().toHexString());
        RoleModel createdRole;

        try {
            createdRole = identityServiceTXFacade.assignRoleToGroup(created.getId(), role, tenantId, USER, false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        //check before
        GroupModel groupBefore = groupServiceTXFacade.getGroupById(created.getId(), tenantId);
        Optional<GroupModel> groupBeforeKc = identityManagementAdapter.getGroupById(created.getKeycloakId(), tenantId);
        int sizeBefore = groupBefore.getChildrenRoles().size();
        int sizeBeforeKc = groupBeforeKc.get().getChildrenRoles().size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class , () ->
                identityServiceTXFacade.removeRoleFromGroup(created.getId(), createdRole.getId(), tenantId, USER, true)
        );

        //check after
        GroupModel groupAfter = groupServiceTXFacade.getGroupById(created.getId(), tenantId);
        Optional<GroupModel> groupAfterKc = identityManagementAdapter.getGroupById(created.getKeycloakId(), tenantId);
        int sizeAfter = groupAfter.getChildrenRoles().size();
        int sizeAfterKc = groupAfterKc.get().getChildrenRoles().size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);

        groupServiceTXFacade.deleteGroup(created.getId(), tenantId, USER, false);
    }


    @Test
    void assignRoleToGroup_identity_rollback() throws Exception {
        GroupModel group = createTestGroup("group-" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel created = groupServiceTXFacade.createGroup( group, tenantId, USER, false);

        RoleModel role = createTestRole("role-" + new ObjectId().toHexString());

        //check before
        int sizeBefore = created.getChildrenRoles().size();
        Optional<GroupModel> groupKc = identityManagementAdapter.getGroupById(created.getKeycloakId(), tenantId);
        int sizeBeforeKc = groupKc.get().getChildrenRoles().size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class , () ->
            identityServiceTXFacade.assignRoleToGroup(created.getId(), role, tenantId, USER, true)
        );

        //check after
        GroupModel groupAfter = groupServiceTXFacade.getGroupById(created.getId(), tenantId);
        Optional<GroupModel> groupAfterKc = identityManagementAdapter.getGroupById(created.getKeycloakId(), tenantId);
        int sizeAfter = groupAfter.getChildrenRoles().size();
        int sizeAfterKc = groupAfterKc.get().getChildrenRoles().size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);

        groupServiceTXFacade.deleteGroup(created.getId(), tenantId, USER, false);

    }

    @Test
    void assignUserToRole_rollback() {
        UserModel user = createTestUser("User-" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        UserModel created = userServiceTXFacade.createUser(user, tenantId, USER, false);

        RoleModel role = createTestRole("role-" + new ObjectId().toHexString());
        RoleModel createdRole = roleServiceTXFacade.createRole(role, tenantId, USER, false);

        //check before
        int sizeBefore = createdRole.getUsers().size();
        Optional<RoleModel> roleKc = identityManagementAdapter.getRoleByName(createdRole.getName(), tenantId);
        int sizeBeforeKc = roleKc.get().getUsers().size();

        SinergiaProfileModel builtProfile = buildProfile(created.getId(), createdRole.getId(), role.getName(), "test-profile-assign-temp");

        //it should fail
        Assertions.assertThrows(TechnicalException.class, () ->
            identityServiceTXFacade.assignUserToRole(builtProfile, tenantId, USER, true)
        );

        //check after
        RoleModel roleAfter = roleServiceTXFacade.getRoleById(createdRole.getId(), tenantId);
        Optional<RoleModel> roleAfterKc = identityManagementAdapter.getRoleByName(createdRole.getName(), tenantId);
        int sizeAfter = roleAfter.getUsers().size();
        int sizeAfterKc = roleAfterKc.get().getUsers().size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);
        userServiceTXFacade.deleteUser(created.getId(), tenantId, USER, false);
        roleServiceTXFacade.deleteRole(createdRole.getId(), tenantId, USER, false);
    }

    @Test
    void removeUserFromRole_rollback() {
        UserModel user = createTestUser("User-" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        UserModel createdUser = userServiceTXFacade.createUser(user, tenantId, USER, false);

        RoleModel role = createTestRole("Role-" + new ObjectId().toHexString());
        RoleModel createdRole = roleServiceTXFacade.createRole(role, tenantId, USER, false);

        SinergiaProfileModel builtProfile = buildProfile(createdUser.getId(), createdRole.getId(), role.getName(), "test-profile-assign-temp");
        identityServiceTXFacade.assignUserToRole(builtProfile, tenantId, USER, false);

        RoleModel reloadedRole = roleServiceTXFacade.getRoleById(createdRole.getId(), tenantId);
        assert(reloadedRole.getUsers().size() == 1);
        Assertions.assertTrue(reloadedRole.getUsers().stream().anyMatch(u -> u.getId().equals(createdUser.getId())));

        UserModel reloadedUser = userServiceTXFacade.getUserById(createdUser.getId(), tenantId);
        assert(reloadedUser.getRoles().size() == 1);


        //check before
        int sizeBefore = reloadedRole.getUsers().size();
        Optional<RoleModel> roleKc = identityManagementAdapter.getRoleByName(reloadedRole.getName(), tenantId);
        int sizeBeforeKc = roleKc.get().getUsers().size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class, () ->
            identityServiceTXFacade.removeUserFromRole(reloadedRole.getId(), reloadedUser.getId(), tenantId, USER, true)
        );

        //check after
        RoleModel roleAfter = roleServiceTXFacade.getRoleById(reloadedRole.getId(), tenantId);
        Optional<RoleModel> roleAfterKc = identityManagementAdapter.getRoleByName(reloadedRole.getName(), tenantId);
        int sizeAfter = roleAfter.getUsers().size();
        int sizeAfterKc = roleAfterKc.get().getUsers().size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);
        userServiceTXFacade.deleteUser(reloadedUser.getId(), tenantId, USER, false);
        roleServiceTXFacade.deleteRole(reloadedRole.getId(), tenantId, USER, false);
    }

    @Test
    void deleteGroupById_identity_rollback() throws Exception {
        GroupModel group = createTestGroup("Group-" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel created = groupServiceTXFacade.createGroup(group, tenantId, USER, false);
        RoleModel role = createTestRole("Role-" + new ObjectId().toHexString());

        identityServiceTXFacade.assignRoleToGroup(created.getId(), role, tenantId, USER, false);

        //check size before
        int sizeBefore = groupServiceTXFacade.getAllGroups(tenantId).size();
        int sizeBeforeKc = identityManagementAdapter.getAllGroups(tenantId).size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class, () ->
            identityServiceTXFacade.deleteGroupById(created.getId(), tenantId, USER, true)
        );

        //check size after
        int sizeAfter = groupServiceTXFacade.getAllGroups(tenantId).size();
        int sizeAfterKc = identityManagementAdapter.getAllGroups(tenantId).size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);
    }

    @Test
    void deleteUserById_identity_rollback() {
        UserModel user = createTestUser("User-" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        UserModel created = userServiceTXFacade.createUser(user, tenantId, USER, false);

        //check size before
        int sizeBefore = userServiceTXFacade.getAllUsers(tenantId).size();
        int sizeBeforeKc = identityManagementAdapter.getAllUsers(tenantId).size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class, () ->
            identityServiceTXFacade.deleteUserById(created.getId(), tenantId, USER, true)
        );

        //check size after
        int sizeAfter = userServiceTXFacade.getAllUsers(tenantId).size();
        int sizeAfterKc = identityManagementAdapter.getAllUsers(tenantId).size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);
    }

    @Test
    void deleteRoleById_identity_rollback() throws Exception {
        GroupModel group = createTestGroup("Group-" + new ObjectId().toHexString());
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel created = groupServiceTXFacade.createGroup(group, tenantId, USER, false);

        RoleModel role = createTestRole("Role-" + new ObjectId().toHexString());
        RoleModel createdRole = identityServiceTXFacade.assignRoleToGroup(created.getId(), role, tenantId, USER, false);

        //check size before
        int sizeBefore = roleServiceTXFacade.getAllRoles(tenantId).size();
        int sizeBeforeKc = identityManagementAdapter.getAllRoles(tenantId).size();

        //it should fail
        Assertions.assertThrows(TechnicalException.class, () ->
            identityServiceTXFacade.deleteRoleById(createdRole.getId(), tenantId, USER, true)
        );

        //check size after
        int sizeAfter = roleServiceTXFacade.getAllRoles(tenantId).size();
        int sizeAfterKc = identityManagementAdapter.getAllRoles(tenantId).size();
        Assertions.assertEquals(sizeBefore, sizeAfter);
        Assertions.assertEquals(sizeBeforeKc, sizeAfterKc);
    }


}

