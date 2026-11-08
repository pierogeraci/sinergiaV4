package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.IdentiyManagementOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.infrastructure.idm.KcTestUtil;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.BUSINESS_CENTRAL_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
class IdentityServiceIntegrationTest extends TestContainersManager {

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    SecurityUtils securityUtils;

    @Autowired
    IdentityManagement identityService;

    @Autowired
    private UserManagementInterface userService;

    @Autowired
    private ProfileManagementInterface profileManagementInterface;

    @Autowired
    private RoleManagementInterface roleService;

    @Autowired
    private GroupManagementInterface groupService;

    @Autowired
    private MongoDbAdapter<JbpmServerConfigDocument> mongoDbAdapter;

    private static final String USER = "tester";
    @Autowired
    private IdentiyManagementOutputPort identiyManagementOutputPort;

    @BeforeAll
    void setupAll() {

        //scrivo la configurazione dinamica del business cental su mongodb

        String businessCentralUrl = "http://"+kieWorkbench.getHost()+":"+kieWorkbench.getFirstMappedPort()+"/business-central/rest/";

        // Check if configuration already exists
        Optional<JbpmServerConfigDocument> existingConfig = mongoDbAdapter.findDocumentByFieldEqualsTo(
                "tenantId", REALM, MASTER_DB_NAME, BUSINESS_CENTRAL_CONFIG_COLLECTION, JbpmServerConfigDocument.class);

        JbpmServerConfigDocument businessCentralTenantConfig;
        if (existingConfig.isPresent()) {
            // Update existing configuration
            businessCentralTenantConfig = existingConfig.get();
            businessCentralTenantConfig.setUrl(businessCentralUrl);
        } else {
            // Create new configuration
            businessCentralTenantConfig = new JbpmServerConfigDocument();
            businessCentralTenantConfig.setTenantId(REALM);
            businessCentralTenantConfig.setUrl(businessCentralUrl);
            businessCentralTenantConfig.setUsername("admin");
            businessCentralTenantConfig.setPassword("admin");
        }

        mongoDbAdapter.save(businessCentralTenantConfig, MASTER_DB_NAME, BUSINESS_CENTRAL_CONFIG_COLLECTION);

        // Verify configuration
        Optional<JbpmServerConfigDocument> savedConfig = mongoDbAdapter.findDocumentByFieldEqualsTo(
                "tenantId", REALM, MASTER_DB_NAME, BUSINESS_CENTRAL_CONFIG_COLLECTION, JbpmServerConfigDocument.class);
        if (savedConfig.isEmpty()) {
            throw new RuntimeException("Failed to create/update Business Central configuration for tenant " + REALM);
        }
    }

    void authenticate() {
        String accessToken = KcTestUtil.obtainAccessToken(REALM, CLIENT_ID, TESTUSER, TESTPASSWORD, keycloak.getFirstMappedPort(), keycloak.getHost()); // dal container static della tua configurazione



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

    LinkedList<SinergiaProfileModel> profilesList;
    LinkedList<UserModel> usersList;
    LinkedList<RoleModel> rolesList;
    LinkedList<GroupModel> groupsList;

    @BeforeEach
    void setup() throws Exception {
        authenticate();

        profilesList = createProfiles();
        usersList = createUsers(profilesList);
        rolesList = createRoles(usersList);
        groupsList = createGroups(rolesList);
    }

    @AfterEach
    void clear() {
        String tenantId = securityUtils.getRealmNameFromToken();
        // Clean up created profiles
        for (SinergiaProfileModel profile : profilesList) {

            try {
                profileManagementInterface.deleteProfile(profile.getId().toHexString(), tenantId, USER);
            } catch (Exception ignored) {
            }
        }

        // Clean up created users
        for (UserModel user : usersList) {
            try {
                userService.deleteUser(user.getId(), tenantId, USER, false);
            } catch (Exception ignored) {
            }
        }

        // Clean up created roles
        for (RoleModel role : rolesList) {
            try {
                roleService.deleteRole(role.getId(), tenantId, USER, false);
            } catch (Exception ignored) {
            }
        }

        if (groupsList != null) {
            for (GroupModel group : groupsList) {
                try {
                    groupService.deleteGroup(group.getId(), tenantId, USER, false);
                } catch (Exception ignored) {
                }
            }
        }


    }

    private LinkedList<SinergiaProfileModel> createProfiles() {
        LinkedList<SinergiaProfileModel> profiles = new LinkedList<>();
        final String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaProfileModel profile = new SinergiaProfileModel();
        profile.setId(testId(20));
        profile.setName("test-profile-20-temp");
        profile.setUserId(testId(30));
        profile.setUserFullName("Test User");
        profile.setRoleId(testId(40));
        profile.setRoleName("test-role-40-temp");
        profile.setLabel("test-profile-20-temp");
        profile.setEmail("testMail" + testId(20).toHexString() + "@test.com");
        profileManagementInterface.createProfile(profile, tenantId, USER);
        profiles.add(profile);

        SinergiaProfileModel profile2 = new SinergiaProfileModel();
        profile2.setId(testId(21));
        profile2.setName("test-profile-21-temp");
        profile2.setUserId(testId(31));
        profile2.setUserFullName("Test User2");
        profile2.setRoleId(testId(41));
        profile2.setRoleName("test-role-41-temp");
        profile2.setLabel("test-profile-21-temp");
        profile2.setEmail("testMail" + testId(21).toHexString() + "@test.com");
        profileManagementInterface.createProfile(profile2, tenantId, USER);
        profiles.add(profile2);

        SinergiaProfileModel profile3 = new SinergiaProfileModel();
        profile3.setId(testId(22));
        profile3.setName("test-profile-22-temp");
        profile3.setUserId(testId(31));
        profile3.setUserFullName("Test User3");
        profile3.setRoleId(testId(42));
        profile3.setRoleName("test-role-42-temp");
        profile3.setLabel("test-profile-22-temp");
        profile3.setEmail("testMail" + testId(22).toHexString() + "@test.com");
        profileManagementInterface.createProfile(profile3, tenantId, USER);
        profiles.add(profile3);

        return profiles;
    }

    private LinkedList<UserModel> createUsers(LinkedList<SinergiaProfileModel> profiles) {
        LinkedList<UserModel> users = new LinkedList<>();

        final String tenantId = securityUtils.getRealmNameFromToken();

        UserModel user = new UserModel();
        user.setId(testId(30).toHexString());
        user.setUsername("testuser-30-temp-" + new ObjectId().toHexString());
        user.setEmail("testMail" + new ObjectId().toHexString() + "@test.com");
        user.setPassword("password123!");
        user.setFirstName("Test");
        user.setLastName("User");
        user.setEnabled(true);
        user.setSearchable(true);
        user.setTenantId(tenantId);
        user.setRoles(List.of(testId(40)));
        user.setProfiles(List.of(profiles.get(0)));
        UserModel userModel1 = userService.createUser(user, tenantId, USER, false);
        user.setId(userModel1.getId());
        user.setKeycloakId(userModel1.getKeycloakId());
        users.add(user);

        UserModel user2 = new UserModel();
        user2.setId(testId(31).toHexString());
        user2.setUsername("testuser-31-temp-" + new ObjectId().toHexString());
        user2.setEmail("testMail" + new ObjectId().toHexString() + "@test.com");
        user2.setPassword("password123!");
        user2.setFirstName("Test2");
        user2.setLastName("User2");
        user2.setEnabled(true);
        user2.setSearchable(true);
        user2.setTenantId(tenantId);
        user2.setRoles(List.of(testId(41), testId(42)));
        user2.setProfiles(List.of(profiles.get(1), profiles.get(2)));
        UserModel userModel2 = userService.createUser(user2, tenantId, USER, false);
        user2.setId(userModel2.getId());
        user2.setKeycloakId(userModel2.getKeycloakId());
        users.add(user2);

        profiles.get(0).setUserId(new ObjectId(user.getId()));
        profiles.get(1).setUserId(new ObjectId(user2.getId()));
        profiles.get(2).setUserId(new ObjectId(user2.getId()));
        profileManagementInterface.update(profiles.get(0), tenantId, USER);
        profileManagementInterface.update(profiles.get(1), tenantId, USER);
        profileManagementInterface.update(profiles.get(2), tenantId, USER);

        return users;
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

    private LinkedList<RoleModel> createRoles(LinkedList<UserModel> users) {
        LinkedList<RoleModel> roles = new LinkedList<>();

        String tenantId = securityUtils.getRealmNameFromToken();

        RoleModel role1 = new RoleModel();
        role1.setId(testId(40).toHexString());
        role1.setName("test-role-40-temp");
        role1.setLabel("test-role-40-temp");
        role1.setEnabled(true);
        role1.setKeycloakId(testId(60).toHexString());
        role1.setUsers(List.of(users.get(0)));
        role1.setAssociatedGroupId(testId(50).toHexString());
        role1.setAssociatedGroupName("test-role-50-temp");
        role1.setSearchable(true);
        role1.setApplicationRoleKey(testId(70).toHexString());
        role1.setApplicationRoleName("test-role-40-temp");
        roleService.createRole(role1, tenantId, USER, false);
        roles.add(role1);

        RoleModel role2 = new RoleModel();
        role2.setId(testId(41).toHexString());
        role2.setName("test-role-41-temp");
        role2.setLabel("test-role-41-temp");
        role2.setEnabled(true);
        role2.setKeycloakId(testId(61).toHexString());
        role2.setUsers(List.of(users.get(1)));
        role2.setAssociatedGroupId(testId(51).toHexString());
        role2.setAssociatedGroupName("test-role-51-temp");
        role2.setSearchable(true);
        role2.setApplicationRoleKey(testId(71).toHexString());
        role2.setApplicationRoleName("test-role-41-temp");
        roleService.createRole(role2, tenantId, USER, false);
        roles.add(role2);

        RoleModel role3 = new RoleModel();
        role3.setId(testId(42).toHexString());
        role3.setName("test-role-42-temp");
        role3.setLabel("test-role-42-temp");
        role3.setEnabled(true);
        role3.setKeycloakId(testId(62).toHexString());
        role3.setUsers(List.of(users.get(1)));
        role3.setAssociatedGroupId(testId(51).toHexString());
        role3.setAssociatedGroupName("test-role-51-temp");
        role3.setSearchable(true);
        role3.setApplicationRoleKey(testId(72).toHexString());
        role3.setApplicationRoleName("test-role-42-temp");
        roleService.createRole(role3, tenantId, USER, false);
        roles.add(role3);

        return roles;
    }

    private LinkedList<GroupModel> createGroups(LinkedList<RoleModel> roles) throws Exception {
        LinkedList<GroupModel> groups = new LinkedList<>();

        String tenantId = securityUtils.getRealmNameFromToken();

        GroupModel group1 = new GroupModel();
        group1.setId(testId(50).toHexString());
        group1.setName("test-group-50-temp" + new ObjectId());
        group1.setTenantId(securityUtils.getRealmNameFromToken());
        group1.setParentId(null);
        group1.setSearchable(true);
        group1.setLabel("test-group-50-temp");
        group1.setEnabled(true);
        group1.setChildrenRoles(List.of(roles.get(0)));


        GroupModel group2 = new GroupModel();
        group2.setId(testId(51).toHexString());
        group2.setName("test-group-51-temp" + new ObjectId());
        group2.setTenantId(securityUtils.getRealmNameFromToken());
        group2.setParentId(testId(50).toHexString());
        group2.setSearchable(true);
        group2.setLabel("test-group-51-temp");
        group2.setEnabled(true);
        group2.setChildrenRoles(List.of(roles.get(1), roles.get(2)));


        GroupModel group3 = new GroupModel();
        group3.setId(testId(52).toHexString());
        group3.setName("test-group-52-temp" + new ObjectId());
        group3.setTenantId(securityUtils.getRealmNameFromToken());
        group3.setChildrenGroups(new ArrayList<>());
        group3.setParentId(testId(50).toHexString());
        group3.setSearchable(true);
        group3.setLabel("test-group-52-temp");
        group3.setEnabled(true);
        group3.setChildrenRoles(List.of());

        GroupModel group4 = new GroupModel();
        group4.setId(testId(53).toHexString());
        group4.setName("test-group-53-temp" + new ObjectId());
        group4.setTenantId(securityUtils.getRealmNameFromToken());
        group4.setParentId(testId(51).toHexString());
        group4.setChildrenGroups(new ArrayList<>());
        group4.setSearchable(true);
        group4.setLabel("test-group-53-temp");
        group4.setEnabled(true);
        group4.setChildrenRoles(List.of());

        group1.setChildrenGroups(List.of());
        groupService.createGroup(group1, tenantId, USER, false);
        groups.add(group1);
        group2.setChildrenGroups(List.of());
        groupService.createGroup(group2, tenantId, USER, false);
        groups.add(group2);
        group3.setChildrenGroups(List.of());
        groupService.createGroup(group3, tenantId, USER, false);
        groups.add(group3);
        group4.setChildrenGroups(List.of());
        groupService.createGroup(group4, tenantId, USER, false);
        groups.add(group4);

        return groups;

    }

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @Test
    void getRoleByGroupId_shouldReturnRoles() {
        String groupId = testId(51).toHexString();
        String tenantId = securityUtils.getRealmNameFromToken();
        List<RoleModel> rolesByGroup = identityService.getRoleByGroupId(groupId, tenantId);

        assertThat(rolesByGroup).hasSize(2);
        assertThat(rolesByGroup.stream().anyMatch(r -> r.getId().equals(testId(41).toHexString()))).isTrue();
        assertThat(rolesByGroup.stream().anyMatch(r -> r.getId().equals(testId(42).toHexString()))).isTrue();

    }

    @Test
    void getRoleByGroupId_nullId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getRoleByGroupId(null, tenantId));
    }

    @Test
    void getRoleByGroupId_nonExistingGroupId_shouldThrowResourceNotFoundBusinessException() {
        String groupId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.getRoleByGroupId(groupId, tenantId));
    }

    @Test
    void getRoleByGroupId_nullDbName_shouldThrowIllegalArgumentException() {
        String groupId = testId(51).toHexString();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getRoleByGroupId(groupId, null));
    }

    @Test
    void getRoleByGroupId_blankDbName_shouldThrowIllegalArgumentException() {
        String groupId = testId(51).toHexString();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getRoleByGroupId(groupId, ""));
    }

    @Test
    void getRoleByUserId_shouldReturnRoles() {
        String userId = usersList.get(1).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        List<RoleModel> rolesByUser = identityService.getRoleByUserId(userId, tenantId);

        assertThat(rolesByUser).hasSize(2);
        assertThat(rolesByUser.stream().anyMatch(r -> r.getId().equals(testId(41).toHexString()))).isTrue();
        assertThat(rolesByUser.stream().anyMatch(r -> r.getId().equals(testId(42).toHexString()))).isTrue();
    }

    @Test
    void getRoleByUserId_nullId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getRoleByUserId(null, tenantId));
    }

    @Test
    void getRoleByUserId_nonExistingUserId_shouldThrowResourceNotFoundBusinessException() {
        String userId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.getRoleByUserId(userId, tenantId));
    }

    @Test
    void getRoleByUserId_nullDbName_shouldThrowIllegalArgumentException() {
        String userId = usersList.get(1).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getRoleByUserId(userId, null));
    }

    @Test
    void getRoleByUserId_blankDbName_shouldThrowIllegalArgumentException() {
        String userId = usersList.get(1).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getRoleByUserId(userId, ""));
    }

    @Test
    void getGroupByRoleId_shouldReturnGroup() {
        String roleId = rolesList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        GroupModel groupByRoleId = identityService.getGroupByRoleId(roleId, tenantId);

        assertThat(groupByRoleId).isNotNull();
        assertThat(groupByRoleId.getId()).isEqualTo(testId(50).toHexString());
        assertThat(groupByRoleId.getName()).contains("test-group-50-temp");
    }

    @Test
    void getGroupByRoleId_nullId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getGroupByRoleId(null, tenantId));
    }

    @Test
    void getGroupByRoleId_nonExistingRoleId_shouldThrowResourceNotFoundBusinessException() {
        String roleId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.getGroupByRoleId(roleId, tenantId));
    }

    @Test
    void getGroupByRoleId_nullDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getGroupByRoleId(roleId, null));
    }

    @Test
    void getGroupByRoleId_blankDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getGroupByRoleId(roleId, ""));
    }

    @Test
    void getUserByRoleId_shouldReturnUsers() {
        String roleId = rolesList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        List<UserModel> usersByRole = identityService.getUserByRoleId(roleId, tenantId);

        assertThat(usersByRole).hasSize(1);
        assertThat(usersByRole.get(0).getId()).isEqualTo(usersList.get(0).getId());
    }

    @Test
    void getUserByRoleId_nullId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getUserByRoleId(null, tenantId));
    }

    @Test
    void getUserByRoleId_nonExistingRoleId_shouldThrowResourceNotFoundBusinessException() {
        String roleId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.getUserByRoleId(roleId, tenantId));
    }

    @Test
    void getUserByRoleId_nullDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getUserByRoleId(roleId, null));
    }

    @Test
    void getUserByRoleId_blankDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getUserByRoleId(roleId, ""));
    }

    @Test
    void getProfileByUserId_shouldReturnProfiles() {
        String userId = usersList.get(1).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        List<SinergiaProfileModel> profilesByUser = identityService.getProfileByUserId(userId, tenantId);

        assertThat(profilesByUser).hasSize(2);
        assertThat(profilesByUser.stream().anyMatch(p -> p.getId().equals(testId(21)))).isTrue();
        assertThat(profilesByUser.stream().anyMatch(p -> p.getId().equals(testId(22)))).isTrue();
    }

    @Test
    void getProfileByUserId_nullId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getProfileByUserId(null, tenantId));
    }

    @Test
    void getProfileByUserId_nonExistingUserId_shouldThrowResourceNotFoundBusinessException() {
        String userId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.getProfileByUserId(userId, tenantId));
    }

    @Test
    void getProfileByUserId_nullDbName_shouldThrowIllegalArgumentException() {
        String userId = usersList.get(1).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getProfileByUserId(userId, null));
    }

    @Test
    void getProfileByUserId_blankDbName_shouldThrowIllegalArgumentException() {
        String userId = usersList.get(1).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getProfileByUserId(userId, ""));
    }

    @Test
    void getProfileByRoleId_shouldReturnProfiles() {
        String roleId = rolesList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        List<SinergiaProfileModel> profilesByRole = identityService.getProfileByRoleId(roleId, tenantId);

        assertThat(profilesByRole.get(0).getId()).isEqualTo(profilesList.get(0).getId());
    }

    @Test
    void getProfileByRoleId_nullId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getProfileByRoleId(null, tenantId));
    }

    @Test
    void getProfileByRoleId_nonExistingRoleId_shouldThrowResourceNotFoundBusinessException() {
        String roleId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.getProfileByRoleId(roleId, tenantId));

    }

    @Test
    void getProfileByRoleId_nullDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getProfileByRoleId(roleId, null));
    }

    @Test
    void getProfileByRoleId_blankDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.getProfileByRoleId(roleId, ""));
    }

    @Test
    void assignRoleToGroup_shouldAssignRoleToGroup() throws Exception {
        String groupId = groupsList.get(3).getId();
        String tenantId = securityUtils.getRealmNameFromToken();

        RoleModel role = new RoleModel();
        role.setId(testId(44).toHexString());
        role.setName("test-role-44-temp");
        role.setLabel("test-role-44temp");
        role.setEnabled(true);
        role.setKeycloakId(testId(60).toHexString());
        role.setUsers(List.of(usersList.get(0)));
        role.setAssociatedGroupId(testId(50).toHexString());
        role.setAssociatedGroupName("test-role-50-temp");
        role.setSearchable(true);
        role.setApplicationRoleKey(testId(70).toHexString());
        role.setApplicationRoleName("test-role-40-temp");

        RoleModel roleModel = identityService.assignRoleToGroup(groupId, role, tenantId, USER, false);
        GroupModel updatedGroup = identityService.getGroupByRoleId(roleModel.getId(), tenantId);

        assertThat(updatedGroup.getChildrenRoles()).isNotEmpty();
        assertThat(updatedGroup.getChildrenRoles().stream().anyMatch(r -> r.getId().equals(role.getId()))).isTrue();

        Optional<RoleModel> roleKc = identiyManagementOutputPort.getRoleByName(roleModel.getName(), tenantId);
        assertThat(roleKc).isPresent();
    }

    @Test
    void assignRoleToGroup__groupAlreadyInChild_shouldAssignRoleToGroup() {
        String groupId = groupsList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();

        RoleModel role = new RoleModel();
        role.setId(testId(40).toHexString());
        role.setName("test-role-40-temp");
        role.setLabel("test-role-40temp");
        role.setEnabled(true);
        role.setKeycloakId(testId(60).toHexString());
        role.setUsers(List.of(usersList.get(0)));
        role.setAssociatedGroupId(testId(50).toHexString());
        role.setAssociatedGroupName("test-role-50-temp");
        role.setSearchable(true);
        role.setApplicationRoleKey(testId(70).toHexString());
        role.setApplicationRoleName("test-role-40-temp");

        Assertions.assertThrows(BusinessRuleViolationException.class, () -> identityService.assignRoleToGroup(groupId, role, tenantId, USER, false));
    }

    @Test
    void assignRoleToGroup_nullGroupId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();

        RoleModel role = new RoleModel();
        role.setId(testId(44).toHexString());
        role.setName("test-role-44-temp");
        role.setLabel("test-role-44temp");
        role.setEnabled(true);
        role.setKeycloakId(testId(60).toHexString());
        role.setUsers(List.of(usersList.get(0)));
        role.setAssociatedGroupId(testId(50).toHexString());
        role.setAssociatedGroupName("test-role-50-temp");
        role.setSearchable(true);
        role.setApplicationRoleKey(testId(70).toHexString());
        role.setApplicationRoleName("test-role-40-temp");

        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.assignRoleToGroup(null, role, tenantId, USER, false));
    }

    @Test
    void assignRoleToGroup_nullRole_shouldThrowIllegalArgumentException() {
        String groupId = groupsList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.assignRoleToGroup(groupId, null, tenantId, USER, false));
    }

    @Test
    void assignRoleToGroup_nonExistingGroupId_shouldThrowResourceNotFoundBusinessException() {
        String groupId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();

        RoleModel role = new RoleModel();
        role.setId(testId(44).toHexString());
        role.setName("test-role-44-temp");
        role.setLabel("test-role-44temp");
        role.setEnabled(true);
        role.setKeycloakId(testId(60).toHexString());
        role.setUsers(List.of(usersList.get(0)));
        role.setAssociatedGroupId(testId(50).toHexString());
        role.setAssociatedGroupName("test-role-50-temp");
        role.setSearchable(true);
        role.setApplicationRoleKey(testId(70).toHexString());
        role.setApplicationRoleName("test-role-40-temp");

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.assignRoleToGroup(groupId, role, tenantId, USER, false));
    }

    @Test
    void assignRoleToGroup_nullDbName_shouldThrowIllegalArgumentException() {
        String groupId = groupsList.get(0).getId();

        RoleModel role = new RoleModel();
        role.setId(testId(44).toHexString());
        role.setName("test-role-44-temp");
        role.setLabel("test-role-44temp");
        role.setEnabled(true);
        role.setKeycloakId(testId(60).toHexString());
        role.setUsers(List.of(usersList.get(0)));
        role.setAssociatedGroupId(testId(50).toHexString());
        role.setAssociatedGroupName("test-role-50-temp");
        role.setSearchable(true);
        role.setApplicationRoleKey(testId(70).toHexString());
        role.setApplicationRoleName("test-role-40-temp");

        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.assignRoleToGroup(groupId, role, null, USER, false));
    }

    @Test
    void assignRoleToGroup_blankDbName_shouldThrowIllegalArgumentException() {
        String groupId = groupsList.get(0).getId();

        RoleModel role = new RoleModel();
        role.setId(testId(44).toHexString());
        role.setName("test-role-44-temp");
        role.setLabel("test-role-44temp");
        role.setEnabled(true);
        role.setKeycloakId(testId(60).toHexString());
        role.setUsers(List.of(usersList.get(0)));
        role.setAssociatedGroupId(testId(50).toHexString());
        role.setAssociatedGroupName("test-role-50-temp");
        role.setSearchable(true);
        role.setApplicationRoleKey(testId(70).toHexString());
        role.setApplicationRoleName("test-role-40-temp");

        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.assignRoleToGroup(groupId, role, "", USER, false));
    }

    @Test
    void removeRoleFromGroup_shouldRemoveRoleFromGroup() {
        String groupId = groupsList.get(1).getId();
        String roleId = rolesList.get(1).getId();
        String tenantId = securityUtils.getRealmNameFromToken();

        GroupModel updatedGroup = identityService.removeRoleFromGroup(groupId, roleId, tenantId, USER, false);

        assertThat(updatedGroup.getChildrenRoles()).hasSize(1);
        assertThat(updatedGroup.getChildrenRoles().stream().noneMatch(r -> r.getId().equals(roleId))).isTrue();
    }

    @Test
    void removeRoleFromGroup_nullGroupId_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.removeRoleFromGroup(null, roleId, tenantId, USER, false));
    }

    @Test
    void removeRoleFromGroup_nullRoleId_shouldThrowIllegalArgumentException() {
        String groupId = groupsList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.removeRoleFromGroup(groupId, null, tenantId, USER, false));
    }

    @Test
    void removeRoleFromGroup_nonExistingGroupId_shouldThrowResourceNotFoundBusinessException() {
        String groupId = testId(999).toHexString(); // Assuming this ID does not exist
        String roleId = rolesList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.removeRoleFromGroup(groupId, roleId, tenantId, USER, false));
    }

    @Test
    void removeRoleFromGroup_nonExistingRoleId_shouldThrowResourceNotFoundBusinessException() {
        String groupId = groupsList.get(0).getId();
        String roleId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.removeRoleFromGroup(groupId, roleId, tenantId, USER, false));
    }

    @Test
    void removeRoleFromGroup_nullDbName_shouldThrowIllegalArgumentException() {
        String groupId = groupsList.get(0).getId();
        String roleId = rolesList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.removeRoleFromGroup(groupId, roleId, null, USER, false));
    }

    @Test
    void removeRoleFromGroup_blankDbName_shouldThrowIllegalArgumentException() {
        String groupId = groupsList.get(0).getId();
        String roleId = rolesList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.removeRoleFromGroup(groupId, roleId, "", USER, false));
    }

    @Test
    void assignUserToRole_shouldAssignUserToRole() {
        String roleId = rolesList.get(0).getId();
        String userId = usersList.get(1).getId();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaProfileModel builtProfile = buildProfile(userId, roleId, rolesList.get(0).getName(), "test-profile-assign-temp");
        SinergiaProfileModel profileModel = identityService.assignUserToRole(builtProfile, tenantId, USER, false);

        RoleModel updatedRole = roleService.getRoleById(profileModel.getRoleId().toHexString(), tenantId);

        assertThat(updatedRole.getUsers()).hasSize(2);
        assertThat(updatedRole.getUsers().stream().anyMatch(u -> u.getId().equals(userId))).isTrue();

        List<SinergiaProfileModel> profile = profileManagementInterface.getProfileByUserId(userId, tenantId);

        assertThat(profile).isNotEmpty();
        assertThat(profile.stream().anyMatch(p -> p.getRoleId().equals(new ObjectId(roleId)))).isTrue();

        identityService.removeUserFromRole(roleId, userId, tenantId, USER, false);

    }

    @Test
    void assignUserToRole_userAlreadyInRole_shouldThrowBusinessRuleViolationException() {
        String roleId = rolesList.get(1).getId();
        String userId = usersList.get(1).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        SinergiaProfileModel builtProfile = buildProfile(userId, roleId, rolesList.get(1).getName(), "test-profile-assign-temp");
        Assertions.assertThrows(BusinessRuleViolationException.class, () -> identityService.assignUserToRole(builtProfile, tenantId, USER, false));
    }

    @Test
    void assignUserToRole_nullRoleId_shouldThrowIllegalArgumentException() {
        String userId = usersList.get(1).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        SinergiaProfileModel builtProfile = buildProfile(userId, userId, "test-role-null-temp", "test-profile-assign-temp");
        builtProfile.setRoleId(null);
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.assignUserToRole(builtProfile, tenantId, USER, false));
    }

    @Test
    void assignUserToRole_nullUserId_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        SinergiaProfileModel builtProfile = buildProfile(roleId, roleId, rolesList.get(0).getName(), "test-profile-assign-temp");
        builtProfile.setUserId(null);
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.assignUserToRole(builtProfile, tenantId, USER, false));
    }

    @Test
    void assignUserToRole_nonExistingRoleId_shouldThrowResourceNotFoundBusinessException() {
        String roleId = testId(999).toHexString(); // Assuming this ID does not exist
        String userId = usersList.get(1).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        SinergiaProfileModel builtProfile = buildProfile(userId, roleId, "test-role-nonexist-temp", "test-profile-assign-temp");
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.assignUserToRole(builtProfile, tenantId, USER, false));
    }

    @Test
    void assignUserToRole_nonExistingUserId_shouldThrowResourceNotFoundBusinessException() {
        String roleId = rolesList.get(0).getId();
        String userId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        SinergiaProfileModel builtProfile = buildProfile(userId, roleId, rolesList.get(0).getName(), "test-profile-assign-temp");
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.assignUserToRole(builtProfile, tenantId, USER, false));
    }

    @Test
    void assignUserToRole_nullDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        String userId = usersList.get(1).getId();
        SinergiaProfileModel builtProfile = buildProfile(userId, roleId, rolesList.get(0).getName(), "test-profile-assign-temp");
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.assignUserToRole(builtProfile, null, USER, false));
    }

    @Test
    void assignUserToRole_blankDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        String userId = usersList.get(1).getId();
        SinergiaProfileModel builtProfile = buildProfile(userId, roleId, rolesList.get(0).getName(), "test-profile-assign-temp");
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.assignUserToRole(builtProfile, "", USER, false));
    }

    @Test
    void removeUserFromRole_shouldRemoveUserFromRole() {
        String roleId = rolesList.get(0).getId();
        String userId = usersList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();

        RoleModel updatedRole = identityService.removeUserFromRole(roleId, userId, tenantId, USER, false);

        assertThat(updatedRole.getUsers()).isEmpty();

        List<SinergiaProfileModel> profile = profileManagementInterface.getProfileByUserId(userId, tenantId);

        assertThat(profile).isEmpty();
    }

    @Test
    void removeUserFromRole_nullRoleId_shouldThrowIllegalArgumentException() {
        String userId = usersList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();

        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.removeUserFromRole(null, userId, tenantId, USER, false));
    }

    @Test
    void removeUserFromRole_nullUser_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.removeUserFromRole(roleId, null, tenantId, USER, false));
    }

    @Test
    void removeUserFromRole_nonExistingRoleId_shouldThrowResourceNotFoundBusinessException() {
        String roleId = testId(999).toHexString(); // Assuming this ID does not exist
        String userId = usersList.get(0).getId();
        String tenantId = securityUtils.getRealmNameFromToken();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.removeUserFromRole(roleId, userId, tenantId, USER, false));
    }

    @Test
    void removeUserFromRole_nullDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        String userId = usersList.get(0).getId();

        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.removeUserFromRole(roleId, userId, null, USER, false));
    }

    @Test
    void removeUserFromRole_blankDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        String userId = usersList.get(0).getId();

        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.removeUserFromRole(roleId, userId, "", USER, false));
    }

    @Test
    void deleteProfileById_shouldDeleteProfile() {
        String profileId = profilesList.get(0).getId().toHexString();
        String tenantId = securityUtils.getRealmNameFromToken();

        identityService.deleteProfileById(profileId, tenantId, USER);

        List<SinergiaProfileModel> profilesByUser = profileManagementInterface.getProfileByUserId(usersList.get(0).getId(), tenantId);

        assertThat(profilesByUser).isEmpty();
        assertThat(profilesByUser).doesNotContain(profilesList.get(0));
    }

    @Test
    void deleteProfileById_nullId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteProfileById(null, tenantId, USER));
    }

    @Test
    void deleteProfileById_nonExistingProfileId_shouldThrowResourceNotFoundBusinessException() {
        String profileId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.deleteProfileById(profileId, tenantId, USER));
    }

    @Test
    void deleteProfileById_nullDbName_shouldThrowIllegalArgumentException() {
        String profileId = profilesList.get(0).getId().toHexString();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteProfileById(profileId, null, USER));
    }

    @Test
    void deleteProfileById_blankDbName_shouldThrowIllegalArgumentException() {
        String profileId = profilesList.get(0).getId().toHexString();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteProfileById(profileId, "", USER));
    }

    @Test
    void deleteGroupById_shouldDeleteTheGroup() {
        ObjectId groupId = testId(51);

        String tenantId = securityUtils.getRealmNameFromToken();
        List<RoleModel> roles = identityService.getRoleByGroupId(groupId.toHexString(), tenantId);

        List<SinergiaProfileModel> profiles = new ArrayList<>();
        for (RoleModel role : roles) {
            profiles.addAll(profileManagementInterface.getProfileByRoleId(role.getId(), tenantId));
        }

        try {
            identityService.deleteGroupById(groupId.toHexString(), tenantId, USER, false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        for (RoleModel role : roles) {
            Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> roleService.getRoleById(role.getId(), tenantId));
        }

        for (SinergiaProfileModel profile : profiles) {
            Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> profileManagementInterface.getProfileById(profile.getId().toHexString(), tenantId));
        }
    }

    @Test
    void deleteGroupById_nullId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteGroupById(null, tenantId, USER, false));
    }

    @Test
    void deleteGroupById_nonExistingGroupId_shouldThrowResourceNotFoundBusinessException() {
        String groupId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.deleteGroupById(groupId, tenantId, USER, false));
    }

    @Test
    void deleteGroupById_nullDbName_shouldThrowIllegalArgumentException() {
        String groupId = groupsList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteGroupById(groupId, null, USER, false));
    }

    @Test
    void deleteGroupById_blankDbName_shouldThrowIllegalArgumentException() {
        String groupId = groupsList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteGroupById(groupId, "", USER, false));
    }

    @Test
    void deleteUserById_shouldDeleteTheUser() {
        ObjectId userId = new ObjectId(usersList.get(1).getId());

        String tenantId = securityUtils.getRealmNameFromToken();
        List<RoleModel> roles = identityService.getRoleByUserId(userId.toHexString(), tenantId);

        List<SinergiaProfileModel> profiles = profileManagementInterface.getProfileByUserId(userId.toHexString(), tenantId);

        identityService.deleteUserById(userId.toHexString(), tenantId, USER, false);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> userService.getUserById(userId.toHexString(), tenantId));

        for (RoleModel role : roles) {
            RoleModel updatedRole = roleService.getRoleById(role.getId(), tenantId);
            assertThat(updatedRole.getUsers().stream().noneMatch(u -> u.getId().equals(userId.toHexString()))).isTrue();
        }

        for (SinergiaProfileModel profile : profiles) {
            Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> profileManagementInterface.getProfileById(profile.getId().toHexString(), tenantId));
        }
    }

    @Test
    void deleteUserById_nullId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteUserById(null, tenantId, USER, false));
    }

    @Test
    void deleteUserById_nonExistingUserId_shouldThrowResourceNotFoundBusinessException() {
        String userId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.deleteUserById(userId, tenantId, USER, false));
    }

    @Test
    void deleteUserById_nullDbName_shouldThrowIllegalArgumentException() {
        String userId = usersList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteUserById(userId, null, USER, false));
    }

    @Test
    void deleteUserById_blankDbName_shouldThrowIllegalArgumentException() {
        String userId = usersList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteUserById(userId, "", USER, false));
    }

    @Test
    void deleteRoleById_shouldDeleteTheRole() {
        ObjectId roleId = new ObjectId(rolesList.get(0).getId());

        String tenantId = securityUtils.getRealmNameFromToken();
        List<SinergiaProfileModel> profiles = profileManagementInterface.getProfileByRoleId(roleId.toHexString(), tenantId);

        identityService.deleteRoleById(roleId.toHexString(), tenantId, USER, false);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> roleService.getRoleById(roleId.toHexString(), tenantId));

        for (SinergiaProfileModel profile : profiles) {
            Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> profileManagementInterface.getProfileById(profile.getId().toHexString(), tenantId));
        }
    }

    @Test
    void deleteRoleById_nullId_shouldThrowIllegalArgumentException() {
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteRoleById(null, tenantId, USER, false));
    }

    @Test
    void deleteRoleById_nonExistingRoleId_shouldThrowResourceNotFoundBusinessException() {
        String roleId = testId(999).toHexString(); // Assuming this ID does not exist
        String tenantId = securityUtils.getRealmNameFromToken();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> identityService.deleteRoleById(roleId, tenantId, USER, false));
    }

    @Test
    void deleteRoleById_nullDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteRoleById(roleId, null, USER, false));
    }

    @Test
    void deleteRoleById_blankDbName_shouldThrowIllegalArgumentException() {
        String roleId = rolesList.get(0).getId();
        Assertions.assertThrows(IllegalArgumentException.class, () -> identityService.deleteRoleById(roleId, "", USER, false));
    }

    @Test
    void updateProfileById_shouldUpdateProfile() throws IOException {
        UserModel user = usersList.get(0);
        SinergiaProfileModel profile = profilesList.get(0);

        user.setDefaultProfile(profile);

        UserModel updatedUser = userService.modifyUser(user.getId(), user, securityUtils.getRealmNameFromToken(), USER, false);

        UserModel newUser = usersList.get(1);
        profile.setUserId(new ObjectId(newUser.getId()));
        SinergiaProfileModel updatedProfile = identityService.updateProfile(profile, securityUtils.getRealmNameFromToken(), USER);

        UserModel fetchedUser = userService.getUserById(updatedUser.getId(), securityUtils.getRealmNameFromToken());
        assertThat(fetchedUser.getProfiles().stream().noneMatch(p -> p.getId().equals(updatedProfile.getId()))).isTrue();
        assertThat(fetchedUser.getDefaultProfile()).isNull();

        assertThat(updatedProfile.getUserId().toHexString()).isEqualTo(newUser.getId());
    }

}
