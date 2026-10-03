package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.application.mapper.ProfileDto2DomainProfileMapper;
import it.csa.sinergia.engine.application.mapper.RoleDto2DomainRoleMapper;
import it.csa.sinergia.engine.application.mapper.UserDto2DomainUserMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * FIX (Piero Geraci): test mirati sull'autorizzazione del reset password.
 * L'endpoint deve essere strettamente role-based (claim profile-roles),
 * senza fallback sull'username "admin".
 */
class UserManagementControllerResetPasswordTest {

    private UserManagementInterface userManagementInterface;
    private SecurityUtils securityUtils;
    private UserManagementController controller;

    @BeforeEach
    void setUp() {
        userManagementInterface = mock(UserManagementInterface.class);
        securityUtils = mock(SecurityUtils.class);
        controller = new UserManagementController(
                userManagementInterface,
                mock(UserDto2DomainUserMapper.class),
                mock(RoleDto2DomainRoleMapper.class),
                mock(ProfileDto2DomainProfileMapper.class),
                securityUtils,
                mock(MongoDbAdapter.class));
        when(securityUtils.getRealmNameFromToken()).thenReturn("master");
    }

    private void stubUser(String username, List<String> profileRoles) {
        when(securityUtils.getCurrentUserInfo()).thenReturn(Map.of("preferred_username", username));
        when(securityUtils.getProfileRolesFromToken()).thenReturn(profileRoles);
    }

    @Test
    void resetAllowedForUserWithAdminProfileRole() {
        stubUser("testadmin", List.of("admin"));
        ResponseEntity<Void> response = controller.resetPasswordTemp("user-1", "NewPwd1!");
        assertEquals(204, response.getStatusCode().value());
        verify(userManagementInterface).resetPasswordByAdminTemp("user-1", "master", "testadmin", "NewPwd1!");
    }

    @Test
    void resetDeniedForUsernameAdminWithoutAdminRole() {
        // il solo username "admin" NON deve bastare
        stubUser("admin", List.of());
        assertThrows(IllegalArgumentException.class,
                () -> controller.resetPasswordTemp("user-1", "NewPwd1!"));
        verify(userManagementInterface, never()).resetPasswordByAdminTemp(any(), any(), any(), any());
    }

    @Test
    void resetDeniedWhenProfileRolesClaimMissing() {
        when(securityUtils.getCurrentUserInfo()).thenReturn(Map.of("preferred_username", "someone"));
        when(securityUtils.getProfileRolesFromToken()).thenThrow(new IllegalStateException("Token JWT non disponibile!"));
        assertThrows(IllegalArgumentException.class,
                () -> controller.resetPasswordTemp("user-1", "NewPwd1!"));
        verify(userManagementInterface, never()).resetPasswordByAdminTemp(any(), any(), any(), any());
    }

    @Test
    void resetDeniedForNonAdminRoles() {
        stubUser("mario", List.of("operator", "viewer"));
        assertThrows(IllegalArgumentException.class,
                () -> controller.resetPasswordTemp("user-1", "NewPwd1!"));
        verify(userManagementInterface, never()).resetPasswordByAdminTemp(any(), any(), any(), any());
    }
}
