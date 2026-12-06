package it.csa.sinergia.engine.infrastructure.idm;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
public class IdentityManagementAdapterIntegrationTest extends TestContainersManager {

    @Autowired
    IdentityManagementAdapter identityManagerAdapter;

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    SecurityUtils securityUtils;

    private List<String> createdUserKeycloakIds = new ArrayList<>(); 
    

    @BeforeEach
    void authenticate() {
        String accessToken = KcTestUtil.obtainAccessToken(
                REALM,
                CLIENT_ID,
                TESTUSER,
                TESTPASSWORD,
                keycloak.getFirstMappedPort(),
                keycloak.getHost()
        );

        KcTestUtil.authenticateWithAccessToken(jwtDecoder, accessToken);
    }

    @AfterEach
    void clearContext() {
        String tenantId = securityUtils.getRealmNameFromToken();
        // Clean up test user if created
        if (!createdUserKeycloakIds.isEmpty()) {
            createdUserKeycloakIds.forEach(userId -> identityManagerAdapter.deleteUser(userId, tenantId));
            createdUserKeycloakIds.clear();
        }
        SecurityContextHolder.clearContext();
    }

    // Helper: crea un utente di test base
    private UserModel createTestUser(String username) {

        System.setProperty("user.timezone", "Asia/Kolkata");

        Date now = new Date();
        UserModel user = new UserModel();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setEnabled(true);
        return user;
    }

    @Test
    void createUser_whenValidUser_createsSuccessfully() throws Exception {
        UserModel user = new UserModel();
        user.setUsername("testuser");
        user.setEmail("testuser@example.com");
        user.setEnabled(true);
        Optional<UserModel> createdUser = identityManagerAdapter.createUser(user, securityUtils.getRealmNameFromToken());

        assertThat(createdUser).isPresent();
        assertThat(createdUser.get().getUsername()).isEqualTo("testuser");
        assertThat(createdUser.get().getUsername()).isEqualTo("testuser");
        assertThat(createdUser.get().getEmail()).isEqualTo("testuser@example.com");
        assertThat(createdUser.get().getEnabled()).isTrue();
        assertThat(createdUser.get().getId()).isNotNull();

        createdUserKeycloakIds.add(createdUser.get().getKeycloakId());

    }
    //TODO: da sistemare che non c'e' utc date
    @Test
    void createUser_withUTCDate_createsSuccessfully() throws Exception {
        UserModel user = createTestUser("testuser");

        Optional<UserModel> createdUser = identityManagerAdapter.createUser(user, securityUtils.getRealmNameFromToken());

        assertThat(createdUser).isPresent();
        assertThat(createdUser.get().getUsername()).isEqualTo("testuser");
        assertThat(createdUser.get().getUsername()).isEqualTo("testuser");
        assertThat(createdUser.get().getEmail()).isEqualTo("testuser@example.com");
        assertThat(createdUser.get().getEnabled()).isTrue();
        assertThat(createdUser.get().getId()).isNotNull();

        createdUserKeycloakIds.add(createdUser.get().getKeycloakId());

        Optional<UserModel> userById = identityManagerAdapter.getUserById(createdUser.get().getKeycloakId(), securityUtils.getRealmNameFromToken());
        assertThat(userById).isPresent();

    }

    @Test
    void createDuplicateUser_shouldThrowsBusinessRuleViolationException() throws Exception {
        String username = "testuser-" + System.currentTimeMillis();
        UserModel user = createTestUser(username);

        // CREATE
        Optional<UserModel> createdUser = identityManagerAdapter.createUser(user, securityUtils.getRealmNameFromToken());
        assertTrue(createdUser.isPresent());
        createdUserKeycloakIds.add(createdUser.get().getKeycloakId());

        assertThatThrownBy(() -> identityManagerAdapter.createUser(user, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(BusinessRuleViolationException.class)
                .extracting(throwable -> ((BusinessRuleViolationException) throwable).getErrorCode())
                .isEqualTo(USER_ALREADY_EXISTS_ERROR_CODE);
    }

    @Test
    void createUser_withBlankUsername_shouldThowsBusinessRuleViolationException() throws Exception {
        UserModel user = new UserModel();
        user.setUsername(null);
        user.setEmail("testuser@example.com");
        user.setEnabled(true);

        assertThatThrownBy(() -> identityManagerAdapter.createUser(user, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(BusinessRuleViolationException.class)
                .extracting(throwable -> ((BusinessRuleViolationException) throwable).getErrorCode())
                .isEqualTo(ILLEGAL_ARGUMENT_CREATING_USER_ERROR_CODE);

    }

    @Test
    void updateUser_whenExistingUser_updatesSuccessfully() throws Exception {

        UserModel testuser = createTestUser("testuser");

        Optional<UserModel> createdUser = identityManagerAdapter.createUser(testuser, securityUtils.getRealmNameFromToken());
        assertThat(createdUser).isPresent();
        createdUserKeycloakIds.add(createdUser.get().getKeycloakId());

        UserModel userModel = createdUser.get();
        userModel.setEmail("changedeemail@example.com");
        UserModel modifiedUser = identityManagerAdapter.updateUser(userModel.getKeycloakId(), userModel, securityUtils.getRealmNameFromToken());

        assertThat(modifiedUser.getKeycloakId()).isNotNull();
        assertThat(modifiedUser.getKeycloakId()).isEqualTo(userModel.getKeycloakId());
        assertThat(modifiedUser.getEmail()).isEqualTo("changedeemail@example.com");

    }

    @Test
    void updateUser_whenNonExistingUser_shouldThrowsResourceNotFoundBusinessException() {

        UserModel testuser = createTestUser("testuser");
        testuser.setId("non-existing-id");

        assertThatThrownBy(() -> identityManagerAdapter.updateUser(testuser.getId(), testuser, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(ResourceNotFoundBusinessException.class)
                .extracting(throwable -> ((ResourceNotFoundBusinessException) throwable).getErrorCode())
                .isEqualTo(RESOURCE_USER_NOT_FOUND_ERROR_CODE);
    }

    @Test
    void updateUser_whenDuplicateExistingUser_shouldThrowsBusinessRuleViolationException() throws Exception {

        UserModel testuser = createTestUser("testuser");
        Optional<UserModel> createdUser = identityManagerAdapter.createUser(testuser, securityUtils.getRealmNameFromToken());
        assertThat(createdUser).isPresent();
        createdUserKeycloakIds.add(createdUser.get().getKeycloakId());

        UserModel testuser2 = createTestUser("testuser2");
        Optional<UserModel> createdUser2 = identityManagerAdapter.createUser(testuser2, securityUtils.getRealmNameFromToken());
        assertThat(createdUser2).isPresent();
        createdUserKeycloakIds.add(createdUser2.get().getKeycloakId());

        testuser2.setUsername("testuser");

        assertThatThrownBy(() -> identityManagerAdapter.updateUser(createdUser2.get().getKeycloakId(), testuser2, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(BusinessRuleViolationException.class)
                .extracting(throwable -> ((BusinessRuleViolationException) throwable).getErrorCode())
                .isEqualTo(USER_ALREADY_EXISTS_ERROR_CODE);
    }

    @Test
    void getUserById_whenNonExistingUser_shouldRetrunEmptyOptional() {

        Optional<UserModel> user = identityManagerAdapter.getUserById("non-existing-id", securityUtils.getRealmNameFromToken());
        assertThat(user).isEmpty();

    }

    @Test
    void getUserById_whenExistingUser_shouldRetrunUser() throws Exception {

        UserModel testuser = createTestUser("testuser");
        Optional<UserModel> createdUser = identityManagerAdapter.createUser(testuser, securityUtils.getRealmNameFromToken());
        assertThat(createdUser).isPresent();
        createdUserKeycloakIds.add(createdUser.get().getKeycloakId());

        UserModel userModel = createdUser.get();

        Optional<UserModel> user = identityManagerAdapter.getUserById(userModel.getKeycloakId(), securityUtils.getRealmNameFromToken());
        assertThat(user).isPresent();
        assertThat(userModel.getKeycloakId()).isEqualTo(user.get().getKeycloakId());

    }

    @Test
    void deleteExistingUser_returnsTrue() throws Exception {
        UserModel testuser = createTestUser("testuser");
        Optional<UserModel> createdUser = identityManagerAdapter.createUser(testuser, securityUtils.getRealmNameFromToken());
        assertThat(createdUser).isPresent();
        createdUserKeycloakIds.add(createdUser.get().getKeycloakId());
        
        boolean deleted = identityManagerAdapter.deleteUser(createdUser.get().getKeycloakId(), securityUtils.getRealmNameFromToken());
        assertTrue(deleted);
    }

    @Test
    void deleteNonExistingUser_returnsFalse() {
        String fakeUserId = "non-existing-id";
        boolean deleted = identityManagerAdapter.deleteUser(fakeUserId, securityUtils.getRealmNameFromToken());
        assertFalse(deleted);
    }

    @Test
    void getAllUsers_returnsNonEmptyList() throws Exception {
        // Assicurati che ci siano utenti esistenti
        UserModel testuser = createTestUser("testuser");
        Optional<UserModel> createdUser = identityManagerAdapter.createUser(testuser, securityUtils.getRealmNameFromToken());
        assertThat(createdUser).isPresent();
        createdUserKeycloakIds.add(createdUser.get().getId());
        
        // Recupera tutti gli utenti
        List<UserModel> allUsers = identityManagerAdapter.getAllUsers(securityUtils.getRealmNameFromToken());;
        assertThat(allUsers).isNotEmpty();
        assertThat(allUsers.stream().anyMatch(u -> u.getUsername().equals("testuser"))).isTrue();
    }
}
