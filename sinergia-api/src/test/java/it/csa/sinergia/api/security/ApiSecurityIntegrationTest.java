package it.csa.sinergia.api.security;

import it.csa.sinergia.api.config.SecurityConfig;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Map;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = ApiSecurityIntegrationTest.Config.class,
        properties = {"cors.url=http://localhost:4200,http://localhost:5000",
                "spring.main.allow-bean-definition-overriding=true"})
@AutoConfigureMockMvc
class ApiSecurityIntegrationTest {
    @Configuration @EnableAutoConfiguration @Import({SecurityConfig.class, Probe.class})
    static class Config {}
    @RestController static class Probe {
        @GetMapping("/v1/api/probe")
        Map<String,String> get(HttpServletRequest request) {
            return Map.of("tenant", request.getHeader("x-tenant-id"), "profile", request.getHeader("x-profile-id"));
        }
    }
    @Autowired MockMvc mvc;
    @MockBean(name = "apiJwtDecoder") JwtDecoder decoder;
    @MockBean ExternalIdentityService identity;
    @MockBean IntegrationCredentials credentials;
    @MockBean IntegrationTokenIssuer issuer;
    @BeforeEach void setup() {
        Jwt jwt = Jwt.withTokenValue("valid").header("alg", "RS256").subject("u")
                .claim("realm", "tenant").claim("preferred_username", "user")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
        when(decoder.decode("valid")).thenReturn(jwt);
        when(decoder.decode("invalid")).thenThrow(new BadJwtException("invalid"));
        when(identity.resolve(jwt, null)).thenReturn(Map.of("tenantId", "tenant", "username", "user",
                "profileId", "profile", "roleId", "role", "groupId", "group"));
    }
    @Test void noCredentials401() throws Exception {
        mvc.perform(get("/v1/api/probe").servletPath("/v1/api/probe")).andExpect(status().isUnauthorized());
    }
    @Test void invalidToken401() throws Exception {
        mvc.perform(get("/v1/api/probe").servletPath("/v1/api/probe").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }
    @Test void apiKeyAlone401IncludingHl7() throws Exception {
        mvc.perform(post("/v1/api/hl7/postMessageHL7/")
                .header("keyApi", "not-a-credential")).andExpect(status().isUnauthorized());
    }
    @Test void validPrincipalReachesControllerWithCanonicalHeaders() throws Exception {
        mvc.perform(get("/v1/api/probe").servletPath("/v1/api/probe").header("Authorization", "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tenant").value("tenant"))
                .andExpect(jsonPath("$.profile").value("profile"));
    }
    @Test void forgedTenant403() throws Exception {
        mvc.perform(get("/v1/api/probe").servletPath("/v1/api/probe").header("Authorization", "Bearer valid")
                .header("x-tenant-id", "foreign")).andExpect(status().isForbidden());
    }
    @Test void corsPreflightAllowsConfiguredOrigin() throws Exception {
        mvc.perform(options("/v1/api/probe").header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "authorization")).andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }
    Jwt integration() {
        Jwt jwt = Jwt.withTokenValue("internal-only").header("alg", "RS256").subject("u")
                .claim("realm", "tenant").claim("preferred_username", "user")
                .claim("integration_key_id", "key1")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(30)).build();
        IntegrationCredentials.Credential entry = new IntegrationCredentials.Credential();
        entry.profileId = "profile";
        when(credentials.authenticate("key1.secret", "GET", "/v1/api/probe")).thenReturn(entry);
        when(issuer.issue(entry)).thenReturn(jwt);
        when(identity.resolve(jwt, "profile")).thenReturn(Map.of("tenantId", "tenant", "username", "user",
                "profileId", "profile", "roleId", "role", "groupId", "group"));
        return jwt;
    }
    @Test void apiKeyUsesLiveBoundProfile() throws Exception {
        integration();
        mvc.perform(get("/v1/api/probe").servletPath("/v1/api/probe").header("X-API-Key", "key1.secret"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tenant").value("tenant"))
                .andExpect(jsonPath("$.profile").value("profile"));
    }
    @Test void apiKeyCannotChangeTenantOrProfile() throws Exception {
        integration();
        for (String field : new String[]{"x-tenant-id", "x-profile-id"}) {
            mvc.perform(get("/v1/api/probe").servletPath("/v1/api/probe")
                    .header("X-API-Key", "key1.secret").header(field, "foreign"))
                    .andExpect(status().isForbidden());
        }
    }
    @Test void internalDelegationCannotBeReplayedAsBearer() throws Exception {
        Jwt jwt = integration();
        when(decoder.decode("internal-only")).thenReturn(jwt);
        mvc.perform(get("/v1/api/probe").servletPath("/v1/api/probe")
                .header("Authorization", "Bearer internal-only")).andExpect(status().isUnauthorized());
    }
    @Test void mixedCredentialsNeverFallbackToBearer() throws Exception {
        mvc.perform(get("/v1/api/probe").servletPath("/v1/api/probe")
                .header("Authorization", "Bearer valid").header("X-API-Key", "invalid"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(credentials, issuer, identity);
    }
    @Test void revokedCredentialDoesNotResolveIdentity() throws Exception {
        when(credentials.authenticate(anyString(), anyString(), anyString()))
                .thenThrow(new ApiAccessFailure(401, "INVALID_INTEGRATION_KEY"));
        mvc.perform(get("/v1/api/probe").servletPath("/v1/api/probe")
                .header("X-API-Key", "revoked")).andExpect(status().isUnauthorized());
        verifyNoInteractions(issuer, identity);
    }
    @Test void unavailableIdentityNeverAuthorizesIntegration() throws Exception {
        Jwt jwt = integration();
        when(identity.resolve(jwt, "profile")).thenThrow(new ApiAccessFailure(503, "IDENTITY_SERVICE_UNAVAILABLE"));
        mvc.perform(get("/v1/api/probe").servletPath("/v1/api/probe")
                .header("X-API-Key", "key1.secret")).andExpect(status().isServiceUnavailable());
    }
}