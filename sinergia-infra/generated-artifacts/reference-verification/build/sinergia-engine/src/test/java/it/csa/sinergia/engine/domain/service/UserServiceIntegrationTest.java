package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.idm.IdentityManagementAdapter;
import it.csa.sinergia.engine.infrastructure.idm.KcTestUtil;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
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
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.BUSINESS_CENTRAL_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UserServiceIntegrationTest extends TestContainersManager {

    protected static final String REALM = "master";
    protected static final String CLIENT_ID = "admin-cli";
    protected static final String TESTUSER = "admin";
    protected static final String TESTPASSWORD = "admin";

    @Autowired
    UserManagementInterface userService;

    @Autowired
    RoleManagementInterface roleService;

    @Autowired
    ProfileManagementInterface profileManagementInterface;

    @Autowired
    IdentityManagementAdapter identityManagerAdapter;

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    SecurityUtils securityUtils;

    @Autowired
    MongoDbAdapter<JbpmServerConfigDocument> mongoDbAdapter;

    private  final List<String> createdUserId = new ArrayList<>();
    private final String opUser = "user";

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

        mongoDbAdapter.save(businessCentralTenantConfig, MASTER_DB_NAME, BUSINESS_CENTRAL_CONFIG_COLLECTION);

        // Verify configuration
        Optional<JbpmServerConfigDocument> savedConfig = mongoDbAdapter.findDocumentByFieldEqualsTo(
                "tenantId", REALM, MASTER_DB_NAME, BUSINESS_CENTRAL_CONFIG_COLLECTION, JbpmServerConfigDocument.class);
        if (savedConfig.isEmpty()) {
            throw new RuntimeException("Failed to create/update Business Central configuration for tenant " + REALM);
        }
        log.info("Business Central configuration for tenant {}: {}", REALM, savedConfig.get());
    }

    @BeforeEach
    void authenticate() {
        String accessToken = KcTestUtil.obtainAccessToken(REALM, CLIENT_ID, TESTUSER, TESTPASSWORD, keycloak.getFirstMappedPort(), keycloak.getHost());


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


    @AfterEach
    void clearContext() {
        String tenantId = securityUtils.getRealmNameFromToken();
        if (!createdUserId.isEmpty()) {
            createdUserId.forEach(userId -> identityManagerAdapter.deleteUser(userId, tenantId));
            createdUserId.clear();
        }
        SecurityContextHolder.clearContext();
    }

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    private UserModel createTestUser(String username) {
        UserModel user = new UserModel();
        user.setUsername(username);
        user.setPassword("Password123!");
        user.setEmail(username + "@example.com");
        user.setFirstName("Test");
        user.setLastName("User");
        user.setCreationUser(opUser);
        LocalDateTime dateTime = LocalDateTime.of(2027, Month.JUNE, 1, 13, 39);
        ZonedDateTime ldtZoned = dateTime.atZone(ZoneId.systemDefault());
        ZonedDateTime utcZoned = ldtZoned.withZoneSameInstant(ZoneId.of("UTC"));
        Instant currentInstant = utcZoned.toInstant();
        user.setSearchable(true);
        return user;
    }

    private RoleModel createTestRole(String roleName) {
        RoleModel role = new RoleModel();
        role.setId(new ObjectId().toHexString());
        role.setName(roleName);
        return role;
    }

    @Test
    void getUserById_happyCase() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        SinergiaProfileModel profile = new SinergiaProfileModel();
        profile.setUserId(new ObjectId());
        profile.setRoleId(new ObjectId());
        profile.setRoleName("testprofile1");
        user.setProfiles(List.of(profile));
        profile = new SinergiaProfileModel();
        profile.setUserId(new ObjectId());
        profile.setRoleId(new ObjectId());
        profile.setRoleName("testprofile2");
        user.setDefaultProfile(profile);

        UserModel created = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(created.getId());
        UserModel result = userService.getUserById(created.getId(), securityUtils.getRealmNameFromToken());
        assertThat(result.getUsername()).isEqualTo(username);
        assertThat(result.getProfiles()).hasSize(1);
        assertThat(result.getDefaultProfile()).isNotNull();
        assertThat(result.getDefaultProfile().getRoleName()).isEqualTo("testprofile2");
        assertThat(result.getRoles()).isEmpty();
    }

    @Test
    void getUserById_nonExisting() {
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> userService.getUserById(testId(99).toHexString(), securityUtils.getRealmNameFromToken()));
    }

    @Test
    void modifyUser_happyCase() throws IOException {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel created = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(created.getId());
        created.setEmail("updated@example.com");
        UserModel updated = userService.modifyUser(created.getId(), created, securityUtils.getRealmNameFromToken(), opUser, false);
        assertThat(updated.getEmail()).isEqualTo("updated@example.com");
    }

    @Test
    void modifyUser_nonExisting() {
        UserModel user = createTestUser("user321");
        user.setId(testId(99).toHexString());
        assertThatThrownBy(() -> userService.modifyUser(user.getId(), user, securityUtils.getRealmNameFromToken(), opUser, false)).isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void modifyUser_invalidData() {
        assertThatThrownBy(() -> userService.modifyUser(null, null, securityUtils.getRealmNameFromToken(), opUser, false)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void modifyUser_usernameChange() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel created = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(created.getId());
        created.setUsername("changedUsername");
        assertThatThrownBy(() -> userService.modifyUser(created.getId(), created, securityUtils.getRealmNameFromToken(), opUser, false)).isInstanceOf(BusinessRuleViolationException.class); // or custom exception if username change is restricted
    }

    @Test
    void createUser_happyCase() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel created = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(created.getId());
        assertThat(created.getUsername()).isEqualTo(username);
        assertThat(created.getCreationUser()).isEqualTo(opUser);
    }

    @Test
    void createUser_duplicateUsername() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user1 = createTestUser(username);
        UserModel created = userService.createUser(user1, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(created.getId());
        UserModel user2 = createTestUser(username);
        assertThatThrownBy(() -> userService.createUser(user2, securityUtils.getRealmNameFromToken(), opUser, false)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void createUser_invalidData() {
        UserModel invalidUser = new UserModel();
        assertThatThrownBy(() -> userService.createUser(invalidUser, securityUtils.getRealmNameFromToken(), opUser, false)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void searchUsers_happyCaseNoFilter() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel created = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(created.getId());

        SearchCriteria criteria = new SearchCriteria();
        SearchFilter filter = new SearchFilter("username", SearchOperationType.CONTAINS, SearchLogicalCondition.AND, username);
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        SearchResults<UserModel> result = userService.searchUsers(criteria, securityUtils.getRealmNameFromToken());

        assertThat(result.getItems()).isNotEmpty();
    }


    @Test
    void searchUsers_filterByUsername() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel created = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(created.getId());

        SearchFilter filter = new SearchFilter("username", SearchOperationType.EQ, SearchLogicalCondition.AND, username);

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);
        criteria.setFilters(List.of(filter));

        SearchResults<UserModel> result = userService.searchUsers(criteria, securityUtils.getRealmNameFromToken());

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getUsername()).isEqualTo(username);
    }


    @Test
    void searchUsers_edgeCasePages() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(999); // page too high
        criteria.setPageSize(10);

        SearchResults<UserModel> result = userService.searchUsers(criteria, securityUtils.getRealmNameFromToken());

        assertThat(result.getItems()).isEmpty();
    }


    @Test
    void getAllUsers_happyCase() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel created = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(created.getId());
        var allUsers = userService.getAllUsers(securityUtils.getRealmNameFromToken());
        assertThat(allUsers).isNotEmpty();
    }

    @Test
    void getRolesById_happyCase() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);

        UserModel created = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(created.getId());

        RoleModel role1 = new RoleModel();
        role1.setName("test-role");
        role1.setId(new ObjectId().toHexString());
        try {
            RoleModel createdRole1 = roleService.createRole(role1, securityUtils.getRealmNameFromToken(), opUser, false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        RoleModel role2 = new RoleModel();
        role2.setName("num.2");
        role2.setId(new ObjectId().toHexString());
        try {
            RoleModel createdRole2 = roleService.createRole(role2, securityUtils.getRealmNameFromToken(), opUser, false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        userService.addRoleToUser(new ObjectId(created.getId()), new ObjectId(role1.getId()), securityUtils.getRealmNameFromToken(), opUser);
        userService.addRoleToUser(new ObjectId(created.getId()), new ObjectId(role2.getId()), securityUtils.getRealmNameFromToken(), opUser);

        List<RoleModel> result = userService.getRolesById(created.getId(), securityUtils.getRealmNameFromToken());

        assertThat(result).hasSize(2);
        assertThat(result).anyMatch(roleModel -> roleModel.getName().equals("test-role"));
        assertThat(result).anyMatch(roleModel -> roleModel.getName().equals("num.2"));

    }


    @Test
    void addRoleToUser_happyCase() throws Exception {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());

        RoleModel role = new RoleModel();
        role.setName("roleAddToUser1");
        role.setId(testId(2).toHexString());
        RoleModel createdRole = roleService.createRole(role, securityUtils.getRealmNameFromToken(), opUser, false);

        ObjectId userId = new ObjectId(createdUser.getId());
        ObjectId roleId = new ObjectId(createdRole.getId());

        UserModel updatedUser = userService.addRoleToUser(userId, roleId, securityUtils.getRealmNameFromToken(), opUser);
        SinergiaProfileModel profileModel = new SinergiaProfileModel();
        profileModel.setId(new ObjectId());
        profileModel.setUserId(new ObjectId(user.getId()));
        profileModel.setUserFullName(user.getFirstName() + " " + user.getLastName());
        profileModel.setRoleId(new ObjectId(role.getId()));
        profileModel.setRoleName(role.getName());
        profileModel.setEmail(user.getEmail());

        SinergiaProfileModel createdProfile = profileManagementInterface.createProfile(profileModel, securityUtils.getRealmNameFromToken(), username);
        UserModel userModel = userService.addProfileToUser(new ObjectId(updatedUser.getId()), createdProfile.getId(), securityUtils.getRealmNameFromToken(), username);

        assertThat(userModel.getRoles()).isNotEmpty();
        assertThat(userModel.getRoles()).anyMatch(r -> r.equals(new ObjectId(createdRole.getId())));
        assertThat(userModel.getProfiles()).isNotEmpty();
        assertThat(userModel.getProfiles().get(0).getRoleName()).isEqualTo("roleAddToUser1");
        assertThat(userModel.getProfiles().get(0).getRoleId()).isEqualTo(roleId);

        ObjectId profileId = userModel.getProfiles().get(0).getId();
        assertThat(profileId).isNotNull();

        SinergiaProfileModel profileById = profileManagementInterface.getProfileById(profileId.toHexString(), securityUtils.getRealmNameFromToken());
        assertThat(profileById).isNotNull();
        assertThat(profileById.getRoleName()).isEqualTo("roleAddToUser1");
        assertThat(profileById.getRoleId()).isEqualTo(roleId);
        assertThat(profileById.getUserId()).isEqualTo(userId);
    }


    @Test
    void addRoleToUser_nullUserId() {
        ObjectId roleId = new ObjectId(); // dummy

        assertThatThrownBy(() -> userService.addRoleToUser(null, roleId, securityUtils.getRealmNameFromToken(), opUser)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void addRoleToUser_nullRoleId() {
        ObjectId userId = new ObjectId(); // dummy

        assertThatThrownBy(() -> userService.addRoleToUser(userId, null, securityUtils.getRealmNameFromToken(), opUser)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void addRoleToUser_nonExistingUser() {
        ObjectId fakeUserId = new ObjectId(); // ID non esistente

        RoleModel role = new RoleModel();
        role.setName("roleFakeUser");
        RoleModel createdRole = null;
        try {
            createdRole = roleService.createRole(role, securityUtils.getRealmNameFromToken(), opUser, false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        ObjectId roleId = new ObjectId(createdRole.getId());

        assertThatThrownBy(() -> userService.addRoleToUser(fakeUserId, roleId, securityUtils.getRealmNameFromToken(), opUser)).isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void addRoleToUser_nonExistingRole() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());
        ObjectId userId = new ObjectId(createdUser.getId());

        RoleModel role = new RoleModel();
        role.setName("roleFakeUser");
        role.setId(new ObjectId().toHexString());
        ObjectId roleId = new ObjectId(role.getId());
        assertThatThrownBy(() -> userService.addRoleToUser(userId, roleId, securityUtils.getRealmNameFromToken(), opUser)).isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void addRoleToUser_roleAlreadyAssigned() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        RoleModel role = new RoleModel();
        role.setName(username);
        role.setId(new ObjectId().toHexString());
        RoleModel createdRole = null;
        try {
            createdRole = roleService.createRole(role, securityUtils.getRealmNameFromToken(), opUser, false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }


        ObjectId userId = new ObjectId(createdUser.getId());
        ObjectId roleId = new ObjectId(createdRole.getId());

        // Prima assegnazione
        userService.addRoleToUser(userId, roleId, securityUtils.getRealmNameFromToken(), opUser);

        // Seconda assegnazione
        Assertions.assertThrows(BusinessRuleViolationException.class, () -> userService.addRoleToUser(userId, roleId, securityUtils.getRealmNameFromToken(), opUser));

    }

    @Test
    void removeRoleFromUser_happyCase() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());

        RoleModel role = new RoleModel();
        role.setName("roleToRemove_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli());
        role.setId(testId(160).toHexString());
        RoleModel createdRole = null;
        try {
            createdRole = roleService.createRole(role, securityUtils.getRealmNameFromToken(), opUser, false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        ObjectId userId = new ObjectId(createdUser.getId());
        ObjectId roleId = new ObjectId(createdRole.getId());

        UserModel updatedUser = userService.addRoleToUser(userId, roleId, securityUtils.getRealmNameFromToken(), opUser);
        assertThat(updatedUser.getRoles()).isNotEmpty();
        assertThat(updatedUser.getRoles()).anyMatch(r -> r.equals(roleId));

        SinergiaProfileModel profileModel = new SinergiaProfileModel();
        profileModel.setUserId(new ObjectId(user.getId()));
        profileModel.setUserFullName(user.getFirstName() + " " + user.getLastName());
        profileModel.setRoleId(new ObjectId(role.getId()));
        profileModel.setRoleName(role.getName());
        profileModel.setEmail(user.getEmail());

        SinergiaProfileModel createdProfile = profileManagementInterface.createProfile(profileModel, securityUtils.getRealmNameFromToken(), username);
        UserModel userModel = userService.addProfileToUser(new ObjectId(updatedUser.getId()), createdProfile.getId(), securityUtils.getRealmNameFromToken(), username);

        ObjectId profileId = userModel.getProfiles().get(0).getId();
        assertThat(profileId).isNotNull();

        UserModel result = userService.removeRoleFromUser(userId, roleId, securityUtils.getRealmNameFromToken(), opUser);
        UserModel profileResult = userService.removeProfileFromUser(userId, profileId, securityUtils.getRealmNameFromToken(), opUser);
        assertThat(profileResult.getRoles()).isEmpty();
        assertThat(profileResult.getProfiles()).isEmpty();
    }

    @Test
    void removeRoleFromUser_nonExistingUser() {
        ObjectId fakeUserId = new ObjectId(); // ID non esistente

        RoleModel role = new RoleModel();
        role.setName("roleFakeUser");
        role.setId(new ObjectId().toHexString());
        ObjectId roleId = new ObjectId(role.getId());

        assertThatThrownBy(() -> userService.removeRoleFromUser(fakeUserId, roleId, securityUtils.getRealmNameFromToken(), opUser)).isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void removeRoleFromUser_nonExistingRole() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());

        ObjectId userId = new ObjectId(createdUser.getId());
        RoleModel role = new RoleModel();
        role.setName("roleFakeUser");
        role.setId(new ObjectId().toHexString());
        ObjectId roleId = new ObjectId(role.getId());
        assertThatThrownBy(() -> userService.removeRoleFromUser(userId, roleId, securityUtils.getRealmNameFromToken(), opUser)).isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void removeRoleFromUser_nullUserId() {
        ObjectId roleId = new ObjectId(); // dummy
        assertThatThrownBy(() -> userService.removeRoleFromUser(null, roleId, securityUtils.getRealmNameFromToken(), opUser)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void removeRoleFromUser_nullRoleId() {
        ObjectId userId = new ObjectId(); // dummy
        assertThatThrownBy(() -> userService.removeRoleFromUser(userId, null, securityUtils.getRealmNameFromToken(), opUser)).isInstanceOf(IllegalArgumentException.class);
    }


}
