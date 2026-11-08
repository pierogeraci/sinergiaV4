package it.csa.sinergia.client.service;

import it.csa.sinergia.client_doc.Application;
import it.csa.sinergia.client_doc.model.UserLogin;
import it.csa.sinergia.client_doc.repository.UserLoginRepository;
import it.csa.sinergia.client_doc.services.UserLoginService;
import it.csa.sinergia.client.BuildPropertiesTestConfig;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = Application.class)
@Import(BuildPropertiesTestConfig.class)
@ActiveProfiles("test")
@Testcontainers
class UserLoginServiceTest {

    @Autowired
    private UserLoginService userLoginService;
    @Autowired
    private UserLoginRepository userLoginRepository;

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:14")
            .withDatabaseName("testdb")
            .withUsername("zoon")
            .withPassword("z00n");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @BeforeEach
    void setUp() {
        UserLogin firstUser = new UserLogin(UUID.randomUUID().toString(), "firstUser");
        UserLogin secondUser = new UserLogin(UUID.randomUUID().toString(), "secondUser");
        UserLogin thirdUser = new UserLogin(UUID.randomUUID().toString(), "thirdUser");

        userLoginRepository.save(firstUser);
        userLoginRepository.save(secondUser);
        userLoginRepository.save(thirdUser);
    }

    @AfterEach
    void tearDown() {
        userLoginRepository.deleteAll();
    }

    @Test
    @DisplayName("CountActive - should return the correct number of active user logins")
    void countActiveTest_ShouldReturnOk() {
        long activeCount = userLoginService.countActive();
        assertThat(activeCount).isEqualTo(3);
    }

    @Test
    @DisplayName("CountActive - Zero Active - Should return zero")
    void countActiveTest_ZeroActive_ShouldReturnZero() {
        userLoginRepository.deleteAll();
        long activeCount = userLoginService.countActive();
        assertThat(activeCount).isZero();
    }

    @Test
    @DisplayName("IsUserLogged - User is logged in - Should Return True")
    void isUserLoggedTest_UserIsLoggedIn_ShouldReturnTrue() {
        boolean isLogged = userLoginService.isUserLogged("firstUser");
        assertThat(isLogged).isTrue();
    }

    @Test
    @DisplayName("IsUserLogged - User is not logged in - Should Return False")
    void isUserLoggedTest_UserIsNotLoggedIn_ShouldReturnFalse() {
        boolean isLogged = userLoginService.isUserLogged("nonExistentUser");
        assertThat(isLogged).isFalse();
    }

    @Test
    @DisplayName("Login - New User Login - Should Add New UserLogin")
    void loginTest_NewUserLogin_ShouldAddNewUserLogin() {
        userLoginService.login("newUser");
        boolean isLogged = userLoginService.isUserLogged("newUser");
        assertThat(isLogged).isTrue();
        assertThat(userLoginService.countActive()).isEqualTo(4);
    }

    @Test
    @DisplayName("Login - Existing User Login - Should Not Duplicate")
    void loginTest_ExistingUserLogin_ShouldNotDuplicate() {
        userLoginService.login("firstUser");
        long activeCount = userLoginService.countActive();
        assertThat(activeCount).isEqualTo(3);
    }

    @Test
    @DisplayName("Logout - Existing User Logout - Should Remove UserLogin")
    void logoutTest_ExistingUserLogout_ShouldRemoveUserLogin() {
        userLoginService.logout("secondUser");
        boolean isLogged = userLoginService.isUserLogged("secondUser");
        assertThat(isLogged).isFalse();
        assertThat(userLoginService.countActive()).isEqualTo(2);
    }

    @Test
    @DisplayName("Logout - Non-Existent User Logout - Should Not Affect Active Count")
    void logoutTest_NonExistentUserLogout_ShouldNotAffectActiveCount() {
        userLoginService.logout("nonExistentUser");
        assertThat(userLoginService.countActive()).isEqualTo(3);
    }
}
