package it.csa.sinergia.api.security;

import org.junit.jupiter.api.*;
import org.springframework.mock.web.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import javax.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiIdentityFilterTest {
    ExternalIdentityService service;
    ApiIdentityFilter filter;
    Jwt jwt;
    MockHttpServletRequest request;
    MockHttpServletResponse response;
    @BeforeEach void setup() {
        service = mock(ExternalIdentityService.class);
        filter = new ApiIdentityFilter(service);
        jwt = Jwt.withTokenValue("test-token").header("alg", "RS256").subject("user-id")
                .claim("realm", "tenant").claim("preferred_username", "user")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        request = new MockHttpServletRequest("GET", "/v1/api/users/profiles/");
        request.setServletPath("/v1/api/users/profiles/");
        response = new MockHttpServletResponse();
        when(service.resolve(jwt, null)).thenReturn(Map.of("tenantId", "tenant", "userId", "user-id",
                "username", "user", "profileId", "profile", "roleId", "role", "groupId", "group"));
    }
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    void rejected(int status) throws Exception {
        AtomicBoolean called = new AtomicBoolean();
        filter.doFilter(request, response, (req, res) -> called.set(true));
        assertFalse(called.get());
        assertEquals(status, response.getStatus());
    }
    @Test void anonymousDenied() throws Exception { SecurityContextHolder.clearContext(); rejected(401); }
    @Test void wrongTenantDeniedBeforeLookup() throws Exception {
        request.addHeader("x-tenant-id", "other"); rejected(403); verifyNoInteractions(service);
    }
    @Test void wrongUsernameDenied() throws Exception { request.addHeader("x-username", "other"); rejected(403); }
    @Test void spoofedRoleDenied() throws Exception { request.addHeader("x-role-id", "admin"); rejected(403); }
    @Test void spoofedGroupDenied() throws Exception { request.addHeader("x-group-id", "admin"); rejected(403); }
    @Test void duplicateTenantDenied() throws Exception {
        request.addHeader("x-tenant-id", "tenant"); request.addHeader("x-tenant-id", "other"); rejected(403);
    }
    @Test void unavailableResolverDenied() throws Exception {
        when(service.resolve(jwt, null)).thenThrow(new ApiAccessFailure(503, "IDENTITY_SERVICE_UNAVAILABLE"));
        rejected(503);
    }
    @Test void foreignProfileDenied() throws Exception {
        request.addHeader("x-profile-id", "foreign");
        when(service.resolve(jwt, "foreign")).thenThrow(new ApiAccessFailure(403, "IDENTITY_NOT_ALLOWED"));
        rejected(403);
    }
    @Test void foreignSwitchTargetDenied() throws Exception {
        request.setMethod("PUT"); request.setServletPath("/v1/api/users/profiles/currentlyUsed/");
        request.addHeader("jcrUUID", "foreign");
        when(service.resolve(jwt, "foreign")).thenThrow(new ApiAccessFailure(403, "IDENTITY_NOT_ALLOWED"));
        rejected(403);
    }
    @Test void canonicalHeadersReplaceSessionHintsCaseInsensitively() throws Exception {
        request.addHeader("KeySession", "foreign-session");
        request.addHeader("x-session-key", "foreign-session");
        AtomicBoolean called = new AtomicBoolean();
        filter.doFilter(request, response, (req, res) -> {
            called.set(true);
            HttpServletRequest http = (HttpServletRequest) req;
            assertEquals("tenant", http.getHeader("X-TENANT-ID"));
            assertEquals("profile", http.getHeader("x-profile-id"));
            assertEquals("role", http.getHeaders("X-ROLE-ID").nextElement());
            assertNull(http.getHeader("KeySession"));
            assertFalse(http.getHeaders("x-session-key").hasMoreElements());
        });
        assertTrue(called.get());
    }
}