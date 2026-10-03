package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.application.inputport.GroupManagementInterface;
import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.application.mapper.RoleDto2DomainRoleMapper;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.infrastructure.idm.IdentityManagementAdapter;
import it.csa.sinergia.engine.infrastructure.idm.KcTestUtil;
import it.csa.sinergia.engine.infrastructure.mapper.GroupEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.RoleEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RoleSinergiaDocument;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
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

import java.time.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.BUSINESS_CENTRAL_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Slf4j
class RoleServiceIntegrationTest extends TestContainersManager {

    @Autowired
    RoleService roleService;

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    SecurityUtils securityUtils;

    @Autowired
    private GroupManagementInterface groupService;

    @Autowired
    GroupEntityDocumentMapper groupEntityDocumentMapper;

    @Autowired
    UserManagementInterface userService;

    @Autowired
    RoleEntityDocumentMapper roleEntityDocumentMapper;

    private final List<String> createdRoleId = new ArrayList<>();
    @Autowired
    private MongoDbAdapter<RoleSinergiaDocument> mongoDbAdapter;

    @Autowired
    private MongoDbAdapter<JbpmServerConfigDocument> jbpmServerConfigDocumentmongoDbAdapter;
    @Autowired
    private RoleDto2DomainRoleMapper roleDto2DomainRoleMapper;

    @Autowired
    private IdentityManagementAdapter identityManagementAdapter;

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
    void authenticate() {
        String accessToken = KcTestUtil.obtainAccessToken(
                REALM,
                CLIENT_ID,
                TESTUSER,
                TESTPASSWORD,
                keycloak.getFirstMappedPort() ,
                keycloak.getHost());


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
        if (!createdRoleId.isEmpty()) {
            createdRoleId.forEach(roleId -> {
                try {
                    roleService.deleteRole(roleId, tenantId, "username", false);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            createdRoleId.clear();
        }
        SecurityContextHolder.clearContext();
    }

    private RoleModel createTestRole(String roleName) {
        RoleModel role = new RoleModel();
        //setto random id
        role.setId(new ObjectId(new Date()).toString());
        role.setName(roleName);

        return role;
    }

    private String opUser = "testuser";

    private UserModel createTestUser(String username) {
        UserModel user = new UserModel();
        user.setUsername(username);
        user.setPassword("TestPassword123!");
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
    void getRoleById_happyCase() {
        RoleModel role = createTestRole("roleTest2");
        RoleModel created = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);
        createdRoleId.add(created.getId());
        RoleModel result = roleService.getRoleById(created.getId(), securityUtils.getRealmNameFromToken());
        assertThat(result.getName()).isEqualTo("roleTest2");
    }


    @Test
    void getRoleById_nonExistingId() {
        assertThatThrownBy(() -> roleService.getRoleById("non-existing-id", securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRoleById_idIsBlank() {
        assertThatThrownBy(() -> roleService.getRoleById("", securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRoleById_nullId() {
        assertThatThrownBy(() -> roleService.getRoleById(null, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRoleById_nonExistingTenant() {
        RoleModel role = createTestRole("roleTest3");
        assertThatThrownBy(() -> roleService.getRoleById(role.getId(), "non-existing-tenant"))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void getRoleById_nullTenant() {
        RoleModel role = createTestRole("roleTest4");
        assertThatThrownBy(() -> roleService.getRoleById(role.getId(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRoleByName_happyCase() {
        RoleModel role = createTestRole("roleTest2");
        RoleModel created = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);
        createdRoleId.add(created.getId());
        RoleModel result = roleService.getRoleByName(created.getName(), securityUtils.getRealmNameFromToken());
        assertThat(result.getName()).isEqualTo("roleTest2");
    }

    @Test
    void getRoleByName_nonExistingId() {
        assertThatThrownBy(() -> roleService.getRoleByName("non-existing-id", securityUtils.getRealmNameFromToken()))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void getRoleByName_idIsBlank() {
        assertThatThrownBy(() -> roleService.getRoleByName("", securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRoleByName_nullId() {
        assertThatThrownBy(() -> roleService.getRoleByName(null, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRoleByName_nonExistingTenant() {
        RoleModel role = createTestRole("roleTest3");
        assertThatThrownBy(() -> roleService.getRoleByName(role.getName(), "non-existing-tenant"))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void getRoleByName_nullTenant() {
        RoleModel role = createTestRole("roleTest4");
        assertThatThrownBy(() -> roleService.getRoleByName(role.getName(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getAllRoles_happyCase() {
        RoleModel role3 = createTestRole("roleTest3");

        RoleModel role4 = createTestRole("roleTest4");

        RoleModel created3 = roleService.createRole(role3, securityUtils.getRealmNameFromToken(), "username", false);
        createdRoleId.add(created3.getId());
        RoleModel created4 = roleService.createRole(role4, securityUtils.getRealmNameFromToken(), "username", false);
        createdRoleId.add(created4.getId());
        var allRoles = roleService.getAllRoles(securityUtils.getRealmNameFromToken());
        assertThat(allRoles).isNotEmpty();
    }

    @Test
    void getAllRoles_nullTenant() {
        assertThatThrownBy(() -> roleService.getAllRoles(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRolesByGroup_happyCase() throws Exception {
        GroupModel group = createTestGroup("group1");
        GroupModel createdGroup = groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false);

        assertThat(createdGroup.getId()).isNotNull();
        assertThat(createdGroup.getKeycloakId()).isNotNull();

        RoleModel role1 = createTestRole("role1");
        RoleModel createdRole1 = roleService.createRole(role1, securityUtils.getRealmNameFromToken(), "username", false);

        assertThat(createdRole1.getId()).isNotNull();
        assertThat(createdRole1.getKeycloakId()).isNotNull();

        GroupModel assigned = groupService.assignRoleToGroup(createdGroup.getId(), createdRole1, securityUtils.getRealmNameFromToken(), "username", false);
        assertThat(assigned).isNotNull();
        assertThat(assigned.getChildrenRoles()).isNotEmpty();
        assertThat(assigned.getChildrenRoles()).hasSize(1);
        assertThat(assigned.getChildrenRoles().get(0).getId()).isEqualTo(createdRole1.getId());
        assertThat(assigned.getKeycloakId()).isNotNull();

        List<RoleModel> result = roleService.getRolesByGroup(assigned.getKeycloakId(), securityUtils.getRealmNameFromToken());

        assertThat(result).isNotEmpty();
        assertThat(result.get(0).getName()).isEqualTo("role1");

        try {
            groupService.deleteGroup(createdGroup.getId(), securityUtils.getRealmNameFromToken(), "username", false);
        } catch (Exception ignored) {
        }

    }

    @Test
    void getRolesByGroup_nonExistingGroup() {
        assertThatThrownBy(() -> roleService.getRolesByGroup("non-existing-group", securityUtils.getRealmNameFromToken()))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    void getRolesByGroup_nullGroup() {
        assertThatThrownBy(() -> roleService.getRolesByGroup(null, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    void getRolesByGroup_nonExistingTenant() {
        assertThatThrownBy(() -> roleService.getRolesByGroup("some-group", "non-existing-tenant"))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    void getRolesByGroup_nullTenant() {
        assertThatThrownBy(() -> roleService.getRolesByGroup("some-group", null))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    void createRole_happyCase() {
        RoleModel role = createTestRole("roleTest1");

        RoleModel created = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);
        createdRoleId.add(created.getId());

        assertThat(created.getName()).isEqualTo("roleTest1");
        assertThat(created.getId()).isNotNull();
    }

    @Test
    void createRole_nullRole() {
        assertThatThrownBy(() -> roleService.createRole(null, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createRole_nullTenant() {
        RoleModel role = createTestRole("roleTest2");
        assertThatThrownBy(() -> roleService.createRole(role, null, "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createRole_blankTenant() {
        RoleModel role = createTestRole("roleTest3");
        assertThatThrownBy(() -> roleService.createRole(role, "", "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateRole_happyCase() {
        RoleModel role = createTestRole("role");
        RoleModel oldCreated = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);
        
        createdRoleId.add(oldCreated.getId());

        RoleModel role2 = createTestRole("role");
        role2.setId(oldCreated.getId());
        role2.setName(oldCreated.getName()); //non si sa mai
        role2.setKeycloakId(oldCreated.getKeycloakId());
        role2.setLabel("new_label");
        role2.setAssociatedGroupId("new_associatedGroupId");
        role2.setAssociatedGroupName("new_associatedGroupName");
        role2.setEnabled(false);
        role2.setSearchable(false);
        RoleModel updated = roleService.updateRole(oldCreated.getId(), role2, securityUtils.getRealmNameFromToken(), "username");

        assertThat(updated.getName()).isEqualTo("role");
        assertThat(updated.getId()).isEqualTo(oldCreated.getId());
        assertThat(updated.getKeycloakId()).isEqualTo(oldCreated.getKeycloakId());
        assertThat(updated.getLabel()).isEqualTo(role2.getLabel());
        assertThat(updated.getAssociatedGroupId()).isEqualTo(role2.getAssociatedGroupId());
        assertThat(updated.getAssociatedGroupName()).isEqualTo(role2.getAssociatedGroupName());
        assertThat(updated.getEnabled()).isEqualTo(role2.getEnabled());
        assertThat(updated.getSearchable()).isEqualTo(role2.getSearchable());

        Optional<RoleModel> roleByName = identityManagementAdapter.getRoleByName("role", securityUtils.getRealmNameFromToken());
        assertThat(roleByName).isPresent();
        assertThat(roleByName.get().getName()).isEqualTo("role");
        assertThat(roleByName.get().getKeycloakId()).isEqualTo(oldCreated.getKeycloakId());
        assertThat(roleByName.get().getLabel()).isEqualTo("new_label");
        assertThat(roleByName.get().getEnabled()).isEqualTo(role2.getEnabled());
        assertThat(roleByName.get().getSearchable()).isEqualTo(role2.getSearchable());
    }

    @Test
    void updateRole_differentId() {
        RoleModel role = createTestRole("roleTest");
        RoleModel created = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);
        created.setKeycloakId("keycloak-id");
        createdRoleId.add(created.getId());

        RoleModel role2 = createTestRole("roleTest");
        role2.setKeycloakId("keycloak-id");
        assertThatThrownBy(() -> roleService.updateRole(created.getId(), role2, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void updateRole_differentName() {
        RoleModel role = createTestRole("roleTest1");
        RoleModel created = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);
        created.setKeycloakId("keycloak-id");
        createdRoleId.add(created.getId());

        RoleModel role2 = createTestRole("roleTest2");
        role2.setId(role.getId());
        role2.setKeycloakId("keycloak-id");
        assertThatThrownBy(() -> roleService.updateRole(created.getId(), role2, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void updateRole_differentKeycloakId() {
        RoleModel role = createTestRole("roleTest");
        RoleModel created = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);
        createdRoleId.add(created.getId());

        RoleModel role2 = createTestRole("roleTest");
        role2.setId(role.getId());
        role2.setKeycloakId("different-keycloak-id");
        assertThatThrownBy(() -> roleService.updateRole(created.getId(), role2, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(BusinessRuleViolationException.class);
    }


    @Test
    void updateRole_nonExistingId() {
        RoleModel role = createTestRole("roleTest1");
        assertThatThrownBy(() -> roleService.updateRole("non-existing-id", role, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateRole_idIsBlank() {
        RoleModel role = createTestRole("roleTest5");
        assertThatThrownBy(() -> roleService.updateRole("", role, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateRole_nullId() {
        RoleModel role = createTestRole("roleTest2");
        assertThatThrownBy(() -> roleService.updateRole(null, role, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateRole_nullRole() {
        assertThatThrownBy(() -> roleService.updateRole("some-id", null, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateRole_nonExistingTenant() {
        RoleModel role = createTestRole("roleTest3");
        assertThatThrownBy(() -> roleService.updateRole("some-id", role, "non-existing-tenant", "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateRole_nullTenant() {
        RoleModel role = createTestRole("roleTest4");
        assertThatThrownBy(() -> roleService.updateRole("some-id", role, null, "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteRole_happyCase() {
        RoleModel role = createTestRole("roleToDelete");
        RoleModel created = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);

        roleService.deleteRole(created.getId(), securityUtils.getRealmNameFromToken(), "username", false);

        assertThatThrownBy(() -> roleService.getRoleById(created.getId(), securityUtils.getRealmNameFromToken()))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void deleteRole_nonExistingId() {
        assertThatThrownBy(() -> roleService.deleteRole("non-existing-id", securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteRole_idIsBlank() {
        assertThatThrownBy(() -> roleService.deleteRole("", securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteRole_nullId() {
        assertThatThrownBy(() -> roleService.deleteRole(null, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteRole_nonExistingTenant() {
        RoleModel role = createTestRole("roleTest3");
        assertThatThrownBy(() -> roleService.deleteRole(role.getId(), "non-existing-tenant", "username", false))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void deleteRole_nullTenant() {
        RoleModel role = createTestRole("roleTest4");
        assertThatThrownBy(() -> roleService.deleteRole(role.getId(), null, "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void addUserToRole_happyCase() {
        RoleModel role = createTestRole("roleToAddUser");
        RoleModel created = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);
        createdRoleId.add(created.getId());

        UserModel user = createTestUser("testuser-" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        RoleModel updatedRole = roleService.addUserToRole(created.getId(), createdUser, securityUtils.getRealmNameFromToken(), opUser);
        assertThat(updatedRole.getUsers()).isNotEmpty();

        userService.deleteUser(createdUser.getId(), securityUtils.getRealmNameFromToken(), "username", false);
    }

    @Test
    void addUserToRole_nonExistingRole() {
        UserModel user = createTestUser("testuser-" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        assertThatThrownBy(() -> roleService.addUserToRole("non-existing-role", createdUser, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void addUserToRole_nullRoleId() {
        UserModel user = createTestUser("testuser-" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        assertThatThrownBy(() -> roleService.addUserToRole(null, createdUser, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void addUserToRole_blankRoleId() {
        UserModel user = createTestUser("testuser-" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        assertThatThrownBy(() -> roleService.addUserToRole("", createdUser, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void addUserToRole_nonExistingTenant() {
        UserModel user = createTestUser("testuser-" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        RoleModel role = createTestRole("roleTest3");

        assertThatThrownBy(() -> roleService.addUserToRole(role.getId(), createdUser, "non-existing-tenant", "username"))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void addUserToRole_nullTenant() {
        UserModel user = createTestUser("testuser-" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        RoleModel role = createTestRole("roleTest4");

        assertThatThrownBy(() -> roleService.addUserToRole(role.getId(), createdUser, null, "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void addUserToRole_nullUsername() {
        RoleModel role = createTestRole("roleTest5");
        assertThatThrownBy(() -> roleService.addUserToRole(role.getId(), null, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }


    @Test
    void removeUserFromRole_happyCase() {
        RoleModel role = createTestRole("roleToRemoveUser");
        RoleModel created = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);
        createdRoleId.add(created.getId());

        UserModel user = createTestUser("testuser" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        RoleModel updatedRole = roleService.addUserToRole(created.getId(), createdUser, securityUtils.getRealmNameFromToken(), "username");

        assertThat(updatedRole.getUsers()).isNotEmpty();
        assertThat(updatedRole.getUsers().get(0).getUsername()).isEqualTo(createdUser.getUsername());

        RoleModel roleAfterRemoval = roleService.removeUserFromRole(updatedRole.getId(), createdUser, securityUtils.getRealmNameFromToken(), "username");
        assertThat(roleAfterRemoval.getUsers()).isEmpty();

        userService.deleteUser(createdUser.getId(), securityUtils.getRealmNameFromToken(), "username", false);
    }

    @Test
    void removeUserFromRole_nonExistingRole() {
        UserModel user = createTestUser("testuser" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        assertThatThrownBy(() -> roleService.removeUserFromRole("non-existing-role", createdUser, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void removeUserFromRole_nullRoleId() {
        UserModel user = createTestUser("testuser" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        assertThatThrownBy(() -> roleService.removeUserFromRole(null, createdUser, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void removeUserFromRole_blankRoleId() {
        UserModel user = createTestUser("testuser" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        assertThatThrownBy(() -> roleService.removeUserFromRole("", createdUser, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void removeUserFromRole_nonExistingTenant() {
        RoleModel role = createTestRole("roleTest3");

        UserModel user = createTestUser("testuser" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        assertThatThrownBy(() -> roleService.removeUserFromRole(role.getId(), createdUser, "non-existing-tenant", "username"))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void removeUserFromRole_nullTenant() {
        RoleModel role = createTestRole("roleTest4");
        UserModel user = createTestUser("testuser" + Date.from(Instant.now()).getTime());
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);

        assertThatThrownBy(() -> roleService.removeUserFromRole(role.getId(), createdUser, null, "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void removeUserFromRole_nullUsername() {
        RoleModel role = createTestRole("roleTest5");
        assertThatThrownBy(() -> roleService.removeUserFromRole(role.getId(), null, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }



}
