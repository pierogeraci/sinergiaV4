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
}