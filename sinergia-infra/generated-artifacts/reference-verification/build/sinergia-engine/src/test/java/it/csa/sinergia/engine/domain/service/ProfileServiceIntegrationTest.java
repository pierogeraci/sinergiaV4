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
import it.csa.sinergia.engine.infrastructure.idm.IdentityManagementAdapter;
import it.csa.sinergia.engine.infrastructure.idm.KcTestUtil;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.PropertySource;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.*;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@PropertySource("classpath:application-test.properties")
public class ProfileServiceIntegrationTest extends TestContainersManager {

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    SecurityUtils securityUtils;

    @Autowired
    IdentityManagementAdapter identityManagerAdapter;

    @Autowired
    UserManagementInterface userService;

    @Autowired
    RoleManagementInterface roleService;

    @Autowired
    private ProfileManagementInterface profileManagementInterface;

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

        createdProfileId = new ArrayList<>(0);
    }

    private List<ObjectId> createdProfileId = new ArrayList<>(0);
    private final String opUser = "user";
    private List<String> createdUserId = new ArrayList<>();

    @AfterEach
    void clearContext() {
        String tenantId = securityUtils.getRealmNameFromToken();
        if (!createdProfileId.isEmpty()) {
            createdProfileId.forEach(userId -> identityManagerAdapter.deleteUser(userId.toHexString(), tenantId));
            createdProfileId.clear();
        }
        SecurityContextHolder.clearContext();
    }

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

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

    private SinergiaProfileModel createDummyProfile() {
        SinergiaProfileModel profile = new SinergiaProfileModel();
        profile.setId(new ObjectId());
        profile.setUserId(new ObjectId());
        profile.setRoleId(new ObjectId());
        profile.setName("Test" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli());
        profile.setRoleName("Test Role");
        profile.setUserFullName("Test User");
        profile.setEmail("mail di test");
        profile.setLabel("Test Label");

        return profile;
    }

    @Test
    void createProfile_happyCase() {
        SinergiaProfileModel profile = createDummyProfile();
        createdProfileId.add(profile.getId());
        profileManagementInterface.createProfile(profile, securityUtils.getRealmNameFromToken(), "username");

        assertThat(profile.getId()).isNotNull();
        assertThat(profile.getUserId()).isNotNull();
        assertThat(profile.getRoleId()).isNotNull();
        assertThat(profile.getRoleName()).isEqualTo("Test Role");
        assertThat(profile.getUserFullName()).isEqualTo("Test User");
        assertThat(profile.getEmail()).isEqualTo("mail di test");
        assertThat(profile.getLabel()).isEqualTo("Test Label");

    }

    @Test
    void createProfile_nullProfile() {
        assertThatThrownBy(() -> profileManagementInterface.createProfile(null, securityUtils.getRealmNameFromToken(), "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createProfile_nullTenant() {
        SinergiaProfileModel profile = createDummyProfile();
        assertThatThrownBy(() -> profileManagementInterface.createProfile(profile, null, "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createProfile_blankTenant() {
        SinergiaProfileModel profile = createDummyProfile();
        assertThatThrownBy(() -> profileManagementInterface.createProfile(profile, "", "username"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getProfileById_happyCase() {
        SinergiaProfileModel profile = createDummyProfile();
        createdProfileId.add(profile.getId());
        profileManagementInterface.createProfile(profile, securityUtils.getRealmNameFromToken(), "username");

        SinergiaProfileModel retrievedProfile = profileManagementInterface.getProfileById(profile.getId().toHexString(), securityUtils.getRealmNameFromToken());

        assertThat(retrievedProfile).isNotNull();
        assertThat(retrievedProfile.getId()).isEqualTo(profile.getId());
        assertThat(retrievedProfile.getUserId()).isEqualTo(profile.getUserId());
        assertThat(retrievedProfile.getRoleId()).isEqualTo(profile.getRoleId());
        assertThat(retrievedProfile.getRoleName()).isEqualTo("Test Role");
        assertThat(retrievedProfile.getUserFullName()).isEqualTo("Test User");
        assertThat(retrievedProfile.getEmail()).isEqualTo("mail di test");
        assertThat(retrievedProfile.getLabel()).isEqualTo("Test Label");
    }

    @Test
    void getProfileById_nonExistingProfile() {
        String fakeProfileId = new ObjectId().toHexString(); // ID non esistente
        assertThatThrownBy(() -> profileManagementInterface.getProfileById(fakeProfileId, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void getProfileById_nullProfileId() {
        assertThatThrownBy(() -> profileManagementInterface.getProfileById(null, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getProfileById_nullTenant() {
        SinergiaProfileModel profile = createDummyProfile();
        createdProfileId.add(profile.getId());
        profileManagementInterface.createProfile(profile, securityUtils.getRealmNameFromToken(), "username");

        assertThatThrownBy(() -> profileManagementInterface.getProfileById(profile.getId().toHexString(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getProfileById_blankTenant() {
        SinergiaProfileModel profile = createDummyProfile();
        createdProfileId.add(profile.getId());
        profileManagementInterface.createProfile(profile, securityUtils.getRealmNameFromToken(), "username");

        assertThatThrownBy(() -> profileManagementInterface.getProfileById(profile.getId().toHexString(), ""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findByUserIdAndRoleId_happyCase() {
        ObjectId userId = new ObjectId();
        ObjectId roleId = new ObjectId();

        SinergiaProfileModel profileModel = createDummyProfile();
        profileModel.setUserId(userId);
        profileModel.setRoleId(roleId);

        profileManagementInterface.createProfile(profileModel, securityUtils.getRealmNameFromToken(), "username");
        createdProfileId.add(profileModel.getId());

        SinergiaProfileModel foundProfile = profileManagementInterface.findByUserIdAndRoleId(userId.toHexString(), roleId.toHexString(), securityUtils.getRealmNameFromToken());

        assertThat(foundProfile).isNotNull();
        assertThat(foundProfile.getUserId()).isEqualTo(userId);
        assertThat(foundProfile.getRoleId()).isEqualTo(roleId);
        assertThat(foundProfile.getId()).isEqualTo(profileModel.getId());
    }

    @Test
    void findByUserIdAndRoleId_nonExisting() {
        String fakeUserId = new ObjectId().toHexString();
        String roleId = testId(1).toHexString();
        assertThatThrownBy(() -> profileManagementInterface.findByUserIdAndRoleId(fakeUserId, roleId, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }


    @Test
    void findByUserIdAndRoleId_nullTenant() {
        String userId = new ObjectId().toHexString();
        String roleId = testId(1).toHexString();
        assertThatThrownBy(() -> profileManagementInterface.findByUserIdAndRoleId(userId, roleId, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findByUserIdAndRoleId_blankTenant() {
        String userId = new ObjectId().toHexString();
        String roleId = testId(1).toHexString();
        assertThatThrownBy(() -> profileManagementInterface.findByUserIdAndRoleId(userId, roleId, ""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findByUserIdAndRoleId_nullUserId() {
        String roleId = testId(1).toHexString();
        assertThatThrownBy(() -> profileManagementInterface.findByUserIdAndRoleId(null, roleId, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findByUserIdAndRoleId_nullRoleId() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());

        assertThatThrownBy(() -> profileManagementInterface.findByUserIdAndRoleId(createdUser.getId(), null, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteProfile_happyCase() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());

        assertThat(createdUser.getId()).isNotNull();
        assertThat(createdUser.getUsername()).isEqualTo(user.getUsername());

        RoleModel role = new RoleModel();
        role.setName("roleToDeleteProfile_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli());
        role.setId(testId(1).toHexString());
        RoleModel createdRole = null;
        try {
            createdRole = roleService.createRole(role, securityUtils.getRealmNameFromToken(), opUser, false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        assertThat(role.getId()).isNotNull();
        assertThat(createdRole.getId()).isEqualTo(role.getId());

        ObjectId userId = new ObjectId(createdUser.getId());
        ObjectId roleId = new ObjectId(createdRole.getId());

        UserModel updatedUser = userService.addRoleToUser(userId, roleId, securityUtils.getRealmNameFromToken(), opUser);
        assertThat(updatedUser.getRoles()).isNotEmpty();
        assertThat(updatedUser.getRoles()).anyMatch(r -> r.equals(roleId));

        SinergiaProfileModel profileModel = createDummyProfile();
        profileModel.setUserId(new ObjectId(user.getId()));
        profileModel.setRoleId(new ObjectId(role.getId()));
        profileModel.setUserFullName(user.getFirstName() + " " + user.getLastName());
        profileModel.setRoleName(role.getName());
        profileModel.setEmail(user.getEmail());

        SinergiaProfileModel createdProfile = profileManagementInterface.createProfile(profileModel, securityUtils.getRealmNameFromToken(), username);
        userService.addProfileToUser(new ObjectId(updatedUser.getId()), createdProfile.getId(), securityUtils.getRealmNameFromToken(), username);

        profileManagementInterface.deleteProfile(createdProfile.getId().toHexString(), securityUtils.getRealmNameFromToken(), username);

        assertThatThrownBy(() -> profileManagementInterface.getProfileById(createdProfile.getId().toHexString(), securityUtils.getRealmNameFromToken()))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void deleteProfile_nonExistingProfile() {
        String fakeProfileId = new ObjectId().toHexString();
        assertThatThrownBy(() -> profileManagementInterface.deleteProfile(fakeProfileId, securityUtils.getRealmNameFromToken(), opUser))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void deleteProfile_nullProfileId() {
        assertThatThrownBy(() -> profileManagementInterface.deleteProfile(null, securityUtils.getRealmNameFromToken(), opUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteProfile_nullTenant() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());

        SinergiaProfileModel profileModel = createDummyProfile();
        profileModel.setUserId(new ObjectId(user.getId()));
        profileModel.setRoleId(new ObjectId());
        profileModel.setUserFullName(user.getFirstName() + " " + user.getLastName());
        profileModel.setRoleName("Test Role");
        profileModel.setEmail(user.getEmail());

        SinergiaProfileModel createdProfile = profileManagementInterface.createProfile(profileModel, securityUtils.getRealmNameFromToken(), username);

        assertThatThrownBy(() -> profileManagementInterface.deleteProfile(createdProfile.getId().toHexString(), null, username))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteProfile_blankTenant() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());

        SinergiaProfileModel profileModel = createDummyProfile();
        profileModel.setUserId(new ObjectId(user.getId()));
        profileModel.setRoleId(new ObjectId());
        profileModel.setUserFullName(user.getFirstName() + " " + user.getLastName());
        profileModel.setRoleName("Test Role");
        profileModel.setEmail(user.getEmail());

        SinergiaProfileModel createdProfile = profileManagementInterface.createProfile(profileModel, securityUtils.getRealmNameFromToken(), username);

        assertThatThrownBy(() -> profileManagementInterface.deleteProfile(createdProfile.getId().toHexString(), "", username))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void update_happyCase() {
        SinergiaProfileModel profileModel = createDummyProfile();
        SinergiaProfileModel createdProfile = profileManagementInterface.createProfile(profileModel, securityUtils.getRealmNameFromToken(), "username");

        String oldProfileId = createdProfile.getId().toHexString();

        createdProfile.setLabel("Updated Profile Label");
        ObjectId newUserId = new ObjectId();
        createdProfile.setUserId(newUserId);

        SinergiaProfileModel updated = profileManagementInterface.update(createdProfile, securityUtils.getRealmNameFromToken(), "username");

        SinergiaProfileModel updatedProfile = profileManagementInterface.getProfileById(updated.getId().toHexString(), securityUtils.getRealmNameFromToken());

        assertThat(updatedProfile).isNotNull();
        assertThat(updatedProfile.getId().toHexString()).isEqualTo(oldProfileId);
        assertThat(updatedProfile.getLabel()).contains("Updated Profile Label");
        assertThat(updatedProfile.getUserId()).isEqualTo(newUserId);
        assertThat(updatedProfile.getRoleId()).isEqualTo(profileModel.getRoleId());
    }

    @Test
    void updateProfile_nullTenant() {
        SinergiaProfileModel profile = createDummyProfile();
        profileManagementInterface.createProfile(profile, securityUtils.getRealmNameFromToken(), null);
        createdProfileId.add(profile.getId());

        assertThatThrownBy(() -> profileManagementInterface.update(profile, null, opUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateProfile_blankTenant() {
        SinergiaProfileModel profile = createDummyProfile();
        profileManagementInterface.createProfile(profile, securityUtils.getRealmNameFromToken(), null);
        createdProfileId.add(profile.getId());

        assertThatThrownBy(() -> profileManagementInterface.update(profile, "", opUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateProfile_nonExistingProfile() {
        SinergiaProfileModel profile = createDummyProfile();

        assertThatThrownBy(() -> profileManagementInterface.update(profile, securityUtils.getRealmNameFromToken(), opUser))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void updateProfile_nullProfile() {
        assertThatThrownBy(() -> profileManagementInterface.update(null, securityUtils.getRealmNameFromToken(), opUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateProfile_nullId() {
        SinergiaProfileModel profile = createDummyProfile();
        profile.setId(null);
        assertThatThrownBy(() -> profileManagementInterface.update(profile, securityUtils.getRealmNameFromToken(), opUser))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateProfile_changeName() {
        SinergiaProfileModel profile = createDummyProfile();
        profileManagementInterface.createProfile(profile, securityUtils.getRealmNameFromToken(), null);
        createdProfileId.add(profile.getId());

        profile.setName("A very new name");

        assertThatThrownBy(() -> profileManagementInterface.update(profile, securityUtils.getRealmNameFromToken(), opUser))
                .isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void getProfileByRoleId_happyCase() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());

        RoleModel role = new RoleModel();
        role.setName("roleToGetProfile_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli());
        role.setId(testId(18).toHexString());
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
        profileModel.setRoleId(new ObjectId(role.getId()));
        profileModel.setUserFullName(user.getFirstName() + " " + user.getLastName());
        profileModel.setRoleName(role.getName());
        profileModel.setEmail(user.getEmail());

        SinergiaProfileModel createdProfile = profileManagementInterface.createProfile(profileModel, securityUtils.getRealmNameFromToken(), username);
        userService.addProfileToUser(new ObjectId(updatedUser.getId()), createdProfile.getId(), securityUtils.getRealmNameFromToken(), username);

        List<SinergiaProfileModel> profilesByRole = profileManagementInterface.getProfileByRoleId(roleId.toHexString(), securityUtils.getRealmNameFromToken());

        assertThat(profilesByRole).isNotEmpty();
        assertThat(profilesByRole).anyMatch(p -> p.getRoleName().equals(role.getName()));
        assertThat(profilesByRole).anyMatch(p -> p.getUserFullName().equals(user.getFirstName() + " " + user.getLastName()));
        assertThat(profilesByRole).anyMatch(p -> p.getEmail().equals(user.getEmail()));
        assertThat(profilesByRole).anyMatch(p -> p.getUserId().equals(userId));
        assertThat(profilesByRole).anyMatch(p -> p.getRoleId().equals(roleId));
    }

    @Test
    void getProfileByRoleId_nonExistingRole() {
        String fakeRoleId = "non-existing-role-id";
        assertThatThrownBy(() -> profileManagementInterface.getProfileByRoleId(fakeRoleId, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getProfileByRoleId_nullRoleId() {
        assertThatThrownBy(() -> profileManagementInterface.getProfileByRoleId(null, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getProfileByRoleId_emptyRoleId() {
        assertThatThrownBy(() -> profileManagementInterface.getProfileByRoleId("", securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getProfileByRoleId_nullTenant() {
        String roleId = testId(18).toHexString(); // ID di un ruolo fittizio
        assertThatThrownBy(() -> profileManagementInterface.getProfileByRoleId(roleId, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getProfileByRoleId_blankTenant() {
        String roleId = testId(18).toHexString(); // ID di un ruolo fittizio
        assertThatThrownBy(() -> profileManagementInterface.getProfileByRoleId(roleId, ""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getSearchable_Test() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());

        SinergiaProfileModel profileModel = createDummyProfile();
        profileModel.setUserId(new ObjectId(createdUser.getId()));
        profileModel.setRoleId(new ObjectId());
        profileModel.setUserFullName(user.getFirstName() + " " + user.getLastName());
        profileModel.setRoleName("Test Role");
        profileModel.setEmail(user.getEmail());
        profileModel.setSearchable(true);

        SinergiaProfileModel createdProfile = profileManagementInterface.createProfile(profileModel, securityUtils.getRealmNameFromToken(), username);

        SinergiaProfileModel result = profileManagementInterface.getProfileById(createdProfile.getId().toHexString(), securityUtils.getRealmNameFromToken());

        assertThat(result.getRoleId()).isEqualTo(createdProfile.getRoleId());
        assertThat(result.getUserId()).isEqualTo(createdProfile.getUserId());
        assertThat(result.getSearchable()).isTrue();
    }

    @Test
    void getEnabled_Test() {
        String username = "user-test_" + LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        UserModel user = createTestUser(username);
        UserModel createdUser = userService.createUser(user, securityUtils.getRealmNameFromToken(), opUser, false);
        createdUserId.add(createdUser.getId());

        SinergiaProfileModel profileModel = createDummyProfile();
        profileModel.setUserId(new ObjectId(createdUser.getId()));
        profileModel.setRoleId(new ObjectId());
        profileModel.setUserFullName(user.getFirstName() + " " + user.getLastName());
        profileModel.setRoleName("Test Role");
        profileModel.setEmail(user.getEmail());
        profileModel.setEnabled(true);

        SinergiaProfileModel createdProfile = profileManagementInterface.createProfile(profileModel, securityUtils.getRealmNameFromToken(), username);

        SinergiaProfileModel result = profileManagementInterface.getProfileById(createdProfile.getId().toHexString(), securityUtils.getRealmNameFromToken());

        assertThat(result.getRoleId()).isEqualTo(createdProfile.getRoleId());
        assertThat(result.getUserId()).isEqualTo(createdProfile.getUserId());
        assertThat(result.getEnabled()).isTrue();
    }
}

