package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.application.mapper.ProfileDto2DomainProfileMapper;
import it.csa.sinergia.engine.application.mapper.RoleDto2DomainRoleMapper;
import it.csa.sinergia.engine.application.mapper.UserDto2DomainUserMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.CurrentUserContextDto;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_PROFILE_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_USER_COLLECTION;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserManagementControllerCurrentContextTest {

    private MongoDbAdapter mongoAdapter;
    private SecurityUtils securityUtils;
    private UserManagementController controller;

    @BeforeEach
    void setUp() {
        mongoAdapter = mock(MongoDbAdapter.class);
        securityUtils = mock(SecurityUtils.class);
        controller = new UserManagementController(
                mock(UserManagementInterface.class),
                mock(UserDto2DomainUserMapper.class),
                mock(RoleDto2DomainRoleMapper.class),
                mock(ProfileDto2DomainProfileMapper.class),
                securityUtils,
                mongoAdapter);
        when(securityUtils.getRealmNameFromToken()).thenReturn("master");
        when(securityUtils.getSubjectFromToken()).thenReturn("keycloak-user-1");
    }

    @Test
    void returnsConfiguredUserDataAndActiveProfileForAnAuthenticatedUserWithManyProfiles() {
        UserSinergiaDocument user = user("keycloak-user-1");
        ProfileDocument defaultProfile = profile("Default", "Profilo predefinito", "Operatore");
        ProfileDocument managerProfile = profile("Manager", "Responsabile", "Manager");
        user.setDefaultProfile(defaultProfile);
        user.setProfileList(List.of(defaultProfile));

        when(mongoAdapter.findDocumentByFieldEqualsTo(
                "keycloakId", "keycloak-user-1", "master", ZOON_USER_COLLECTION, UserSinergiaDocument.class))
                .thenReturn(Optional.of(user));
        when(mongoAdapter.findDocumentListByFieldEqualsTo(
                "userId", user.getId(), "master", ZOON_PROFILE_COLLECTION, ProfileDocument.class))
                .thenReturn(List.of(defaultProfile, managerProfile));

        ResponseEntity<CurrentUserContextDto> response = controller.getCurrentUserContext();

        assertEquals(200, response.getStatusCode().value());
        assertEquals("Giulia", response.getBody().getUser().getFirstName());
        assertEquals("Bianchi", response.getBody().getUser().getLastName());
        assertEquals("giulia@example.test", response.getBody().getUser().getEmail());
        assertEquals(defaultProfile.getId().toHexString(), response.getBody().getActiveProfile().getId());
        assertEquals("Operatore", response.getBody().getActiveProfile().getRoleName());
        assertEquals(2, response.getBody().getProfiles().size());
    }

    @Test
    void returnsNoActiveProfileWhenTheDefaultProfileIsDisabledOrMissing() {
        UserSinergiaDocument user = user("keycloak-user-1");
        ProfileDocument disabledDefault = profile("Default", "Profilo predefinito", "Operatore");
        disabledDefault.setEnabled(false);
        user.setDefaultProfile(disabledDefault);
        user.setProfileList(List.of(disabledDefault));

        when(mongoAdapter.findDocumentByFieldEqualsTo(
                "keycloakId", "keycloak-user-1", "master", ZOON_USER_COLLECTION, UserSinergiaDocument.class))
                .thenReturn(Optional.of(user));
        when(mongoAdapter.findDocumentListByFieldEqualsTo(
                "userId", user.getId(), "master", ZOON_PROFILE_COLLECTION, ProfileDocument.class))
                .thenReturn(List.of(disabledDefault));

        CurrentUserContextDto context = controller.getCurrentUserContext().getBody();

        assertNull(context.getActiveProfile());
        assertEquals(disabledDefault.getId().toHexString(), context.getDefaultProfile().getId());
        assertEquals(0, context.getProfiles().size());
    }

    @Test
    void doesNotInventAnActiveProfileWhenNoDefaultProfileIsConfigured() {
        UserSinergiaDocument user = user("keycloak-user-1");
        ProfileDocument availableProfile = profile("Manager", "Responsabile", "Manager");
        user.setProfileList(List.of(availableProfile));

        when(mongoAdapter.findDocumentByFieldEqualsTo(
                "keycloakId", "keycloak-user-1", "master", ZOON_USER_COLLECTION, UserSinergiaDocument.class))
                .thenReturn(Optional.of(user));
        when(mongoAdapter.findDocumentListByFieldEqualsTo(
                "userId", user.getId(), "master", ZOON_PROFILE_COLLECTION, ProfileDocument.class))
                .thenReturn(List.of(availableProfile));

        CurrentUserContextDto context = controller.getCurrentUserContext().getBody();

        assertNull(context.getActiveProfile());
        assertNull(context.getDefaultProfile());
        assertEquals(1, context.getProfiles().size());
    }

    private UserSinergiaDocument user(String keycloakId) {
        UserSinergiaDocument user = new UserSinergiaDocument();
        user.setId(new ObjectId());
        user.setKeycloakId(keycloakId);
        user.setFirstName("Giulia");
        user.setLastName("Bianchi");
        user.setEmail("giulia@example.test");
        return user;
    }

    private ProfileDocument profile(String name, String label, String roleName) {
        ProfileDocument profile = new ProfileDocument();
        profile.setId(new ObjectId());
        profile.setName(name);
        profile.setLabel(label);
        profile.setRoleName(roleName);
        profile.setEnabled(true);
        return profile;
    }
}