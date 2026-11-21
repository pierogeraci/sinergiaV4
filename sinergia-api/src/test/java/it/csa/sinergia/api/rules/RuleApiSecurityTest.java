package it.csa.sinergia.api.rules;

import it.csa.sinergia.api.config.ApiLimits;
import it.csa.sinergia.api.config.SecurityConfig;
import it.csa.sinergia.api.exceptions.ExceptionHandling;
import it.csa.sinergia.api.security.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * L'endpoint delle regole API è raggiungibile solo con una chiave a cui la regola è concessa e
 * inoltra sempre l'identità canonica della chiave.
 */
@SpringBootTest(classes = RuleApiSecurityTest.Config.class,
        properties = {"cors.url=http://localhost", "spring.main.allow-bean-definition-overriding=true"})
@AutoConfigureMockMvc
class RuleApiSecurityTest {
    @Configuration @EnableAutoConfiguration
    @Import({SecurityConfig.class, ExceptionHandling.class, RuleApiController.class})
    static class Config {
        @Bean ApiLimits limits() { ApiLimits l = new ApiLimits(); l.setRuleParametersBytes(64); return l; }
    }

    @Autowired MockMvc mvc;
    @MockBean(name = "apiJwtDecoder") JwtDecoder decoder;
    @MockBean ExternalIdentityService identity;
    @MockBean IntegrationCredentials credentials;
    @MockBean IntegrationTokenIssuer issuer;
    @MockBean RuleGateway gateway;

    static final String PATH = "/v1/api/rules/CreaDocumento";
    final Map<String, String> scope = Map.of("tenantId", "tenant", "username", "svc",
            "profileId", "profile", "roleId", "role", "groupId", "group");

    @BeforeEach void setup() {
        Jwt user = Jwt.withTokenValue("valid").header("alg", "RS256").subject("u")
                .claim("realm", "tenant").claim("preferred_username", "svc")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
        when(decoder.decode("valid")).thenReturn(user);
        when(identity.resolve(user, null)).thenReturn(scope);

        Jwt delegated = Jwt.withTokenValue("internal").header("alg", "RS256").subject("u")
                .claim("realm", "tenant").claim("preferred_username", "svc").claim("integration_key_id", "k1")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(30)).build();
        IntegrationCredentials.Credential credential = new IntegrationCredentials.Credential();
        credential.profileId = "profile";
        when(credentials.authenticate("k1.secret", "POST", PATH)).thenReturn(credential);
        when(credentials.authenticate("k1.secret", "POST", "/v1/api/rules/Altra"))
                .thenThrow(new ApiAccessFailure(403, "RULE_NOT_GRANTED"));
        when(issuer.issue(credential)).thenReturn(delegated);
        when(identity.resolve(delegated, "profile")).thenReturn(scope);
    }

    @Test void bearerUsersCannotCallRules() throws Exception {
        mvc.perform(post(PATH).servletPath(PATH).header("Authorization", "Bearer valid")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("INTEGRATION_KEY_REQUIRED"));
        verifyNoInteractions(gateway);
    }

    @Test void grantedKeyForwardsCanonicalIdentity() throws Exception {
        mvc.perform(post(PATH).servletPath(PATH).header("X-API-Key", "k1.secret")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":\"D-1\",\"tenantId\":\"altro\"}"))
                .andExpect(status().isOk());
        verify(gateway).execute(eq("CreaDocumento"), eq(Map.of("x-tenant-id", "tenant", "x-username", "svc",
                "x-profile-id", "profile", "x-role-id", "role", "x-group-id", "group")), eq("internal"), isNull(), any(), any());
    }

    @Test void ruleNotGrantedIsRejectedBeforeForwarding() throws Exception {
        mvc.perform(post("/v1/api/rules/Altra").servletPath("/v1/api/rules/Altra").header("X-API-Key", "k1.secret")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.message").value("RULE_NOT_GRANTED"));
        verifyNoInteractions(gateway);
    }

    @Test void forgedProfileIsRejected() throws Exception {
        mvc.perform(post(PATH).servletPath(PATH).header("X-API-Key", "k1.secret").header("x-profile-id", "altro")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(gateway);
    }

    @Test void multipartForwardsFileAndValidatesParameters() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "C:\\docs\\a.pdf", "application/pdf", new byte[]{1, 2});
        mvc.perform(multipart(PATH).file(file).param("parameters", "{\"id\":\"D-1\"}").servletPath(PATH)
                        .header("X-API-Key", "k1.secret"))
                .andExpect(status().isOk());
        verify(gateway).execute(eq("CreaDocumento"), anyMap(), eq("internal"), eq("a.pdf"), any(), any());

        mvc.perform(multipart(PATH).file(file).param("parameters", "[1]").servletPath(PATH)
                        .header("X-API-Key", "k1.secret"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("INVALID_PARAMETERS"));
        mvc.perform(multipart(PATH).file(file).param("parameters", "{\"x\":\"" + "a".repeat(100) + "\"}")
                        .servletPath(PATH).header("X-API-Key", "k1.secret"))
                .andExpect(status().isPayloadTooLarge());
        mvc.perform(multipart(PATH).file(new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[0]))
                        .servletPath(PATH).header("X-API-Key", "k1.secret"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("EMPTY_FILE"));
        verify(gateway, times(1)).execute(any(), any(), any(), any(), any(), any());
    }
}
