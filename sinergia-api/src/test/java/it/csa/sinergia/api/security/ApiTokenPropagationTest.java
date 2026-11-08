package it.csa.sinergia.api.security;

import it.csa.sinergia.api.utils.RestTemplateB2B;
import org.junit.jupiter.api.*;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import java.util.Properties;
import static org.junit.jupiter.api.Assertions.*;

class ApiTokenPropagationTest {
    static class Transport extends RestTemplateB2B {
        Transport() { super(new BuildProperties(new Properties()), new org.springframework.web.client.RestTemplate()); }
        HttpHeaders headers() { return getHttpHeaders(new HttpHeaders(), null); }
    }
    @AfterEach void cleanup() {
        SecurityContextHolder.clearContext();
        it.csa.sinergia.utils.utils.RequestContext.clear();
    }
    @Test void forwardsVerifiedBearerToCore() {
        Jwt jwt = Jwt.withTokenValue("verified-token").header("alg", "RS256").subject("user").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        assertEquals("Bearer verified-token", new Transport().headers().getFirst("Authorization"));
    }
    @Test void doesNotInventAnAuthorizationWithoutJwt() {
        assertNull(new Transport().headers().getFirst("Authorization"));
    }
}