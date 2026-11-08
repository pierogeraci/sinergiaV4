package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.*;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.assertj.core.api.Assertions.*;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.*;

class NotificationIdentityControllerTest {
    MongoDbAdapter<UserSinergiaDocument> users;
    MongoDbAdapter<ProfileDocument> profiles;
    NotificationIdentityController controller;
    UserSinergiaDocument user;
    ProfileDocument profile;
    MockHttpServletRequest request;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setup() {
        users = mock(MongoDbAdapter.class); profiles = mock(MongoDbAdapter.class);
        SecurityUtils security = mock(SecurityUtils.class);
        when(security.getRealmNameFromToken()).thenReturn("tenant-a");
        controller = new NotificationIdentityController(users, profiles, security);
        user = new UserSinergiaDocument(); user.setId(new ObjectId()); user.setEnabled(true); user.setKeycloakId("actor");
        profile = new ProfileDocument(); profile.setId(new ObjectId()); profile.setUserId(user.getId()); profile.setEnabled(true);
        when(users.findDocumentByFieldEqualsTo(eq("keycloakId"), eq("actor"), eq("tenant-a"), eq(ZOON_USER_COLLECTION), eq(UserSinergiaDocument.class))).thenReturn(Optional.of(user));
        when(users.findDocumentByFieldEqualsTo(eq("_id"), eq(user.getId()), eq("tenant-a"), eq(ZOON_USER_COLLECTION), eq(UserSinergiaDocument.class))).thenReturn(Optional.of(user));
        when(profiles.findDocumentByFieldEqualsTo(eq("_id"), eq(profile.getId()), eq("tenant-a"), eq(ZOON_PROFILE_COLLECTION), eq(ProfileDocument.class))).thenReturn(Optional.of(profile));
        when(profiles.findDocumentListByFieldEqualsTo(eq("userId"), eq(user.getId()), eq("tenant-a"), eq(ZOON_PROFILE_COLLECTION), eq(ProfileDocument.class))).thenReturn(List.of(profile));
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                Jwt.withTokenValue("test").header("alg", "RS256").subject("actor").build()));
        request = new MockHttpServletRequest();
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    @Test void resolvesWithoutSqlProfile() { assertThat(controller.resolve(request, null, null).get("profileId")).isEqualTo(profile.getId().toHexString()); }
    @Test void missingAuthenticationDenied() { SecurityContextHolder.clearContext(); denied(); }
    @Test void unsignedHeaderIdentityDenied() { SecurityContextHolder.clearContext(); request.addHeader("x-username", "admin"); denied(); }
    @Test void tenantSpoofDenied() { request.addHeader("x-tenant-id", "tenant-b"); denied(); }
    @Test void disabledUserDenied() { user.setEnabled(false); denied(); }
    @Test void disabledProfileDenied() { request.addHeader("x-profile-id", profile.getId().toHexString()); profile.setEnabled(false); denied(); }
    @Test void deletedProfileDeniedEvenIfEmbedded() { user.setDefaultProfile(profile); when(profiles.findDocumentByFieldEqualsTo(eq("_id"), any(), eq("tenant-a"), eq(ZOON_PROFILE_COLLECTION), eq(ProfileDocument.class))).thenReturn(Optional.empty()); denied(); }
    @Test void foreignProfileDenied() {
        UserSinergiaDocument other=new UserSinergiaDocument(); other.setId(new ObjectId()); other.setEnabled(true);
        profile.setUserId(other.getId());
        when(users.findDocumentByFieldEqualsTo(eq("_id"), eq(other.getId()), eq("tenant-a"), eq(ZOON_USER_COLLECTION), eq(UserSinergiaDocument.class))).thenReturn(Optional.of(other));
        request.addHeader("x-profile-id", profile.getId().toHexString()); denied();
    }
    @Test void forgedSenderDenied() { assertThatThrownBy(() -> controller.resolve(request, profile.getId().toHexString(), "other")).isInstanceOf(ResponseStatusException.class); }
    @Test void validRecipientAccepted() { assertThat(controller.resolve(request, profile.getId().toHexString(), "actor").get("userId")).isEqualTo("actor"); }
    @Test void anonymousProducerWithoutConfiguredKeyDenied() { SecurityContextHolder.clearContext(); assertThatThrownBy(() -> controller.resolve(request, profile.getId().toHexString(), "actor")).isInstanceOf(ResponseStatusException.class); }
    @Test void explicitProfileSelected() { request.addHeader("x-profile-id", profile.getId().toHexString()); assertThat(controller.resolve(request, null, null).get("profileId")).isEqualTo(profile.getId().toHexString()); }
    void denied() { assertThatThrownBy(() -> controller.resolve(request, null, null)).isInstanceOf(ResponseStatusException.class); }
}