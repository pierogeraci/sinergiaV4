package it.csa.sinergia.engine.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class JwtAuthConverterTest {

    private final JwtAuthConverter converter = new JwtAuthConverter();

    private Jwt createMockJwt(Map<String, Object> claims) {
        return new Jwt(
                "mock-token",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "none"),
                claims
        );
    }

    @Test
    void testConvert_withRealmAndClientRoles() {
        Map<String, Object> claims = new HashMap<>();

        claims.put("realm_access", Map.of(
                "roles", List.of("admin", "user")
        ));

        claims.put("resource_access", Map.of(
                "jbpmn", Map.of("roles", List.of("rest-all", "editor"))
        ));

        claims.put("azp", "jbpmn");

        Jwt jwt = createMockJwt(claims);
        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwt);

        assertNotNull(token);
        List<SimpleGrantedAuthority> authorities = token.getAuthorities().stream()
                .filter(a -> a instanceof SimpleGrantedAuthority)
                .map(a -> (SimpleGrantedAuthority) a)
                .toList();

        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_admin")));
        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_user")));
        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_rest-all")));
        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_editor")));
        assertEquals(4, authorities.size());
    }

    @Test
    void testConvert_withOnlyRealmRoles() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("realm_access", Map.of("roles", List.of("kie-server", "viewer")));
        claims.put("azp", "any-client");

        Jwt jwt = createMockJwt(claims);
        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwt);

        assertNotNull(token);
        var authorities = token.getAuthorities();

        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_kie-server")));
        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_viewer")));
        assertEquals(2, authorities.size());
    }

    @Test
    void testConvert_withOnlyClientRoles() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("azp", "jbpmn");
        claims.put("resource_access", Map.of(
                "jbpmn", Map.of("roles", List.of("uploader", "reader"))
        ));

        Jwt jwt = createMockJwt(claims);
        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwt);

        assertNotNull(token);
        var authorities = token.getAuthorities();

        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_uploader")));
        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_reader")));
        assertEquals(2, authorities.size());
    }

    @Test
    void testConvert_withNoRoles() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("azp", "jbpmn");

        Jwt jwt = createMockJwt(claims);
        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwt);

        assertNotNull(token);
        assertTrue(token.getAuthorities().isEmpty());
    }

    @Test
    void testConvert_withDuplicateRoles() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("realm_access", Map.of("roles", List.of("admin")));
        claims.put("resource_access", Map.of(
                "jbpmn", Map.of("roles", List.of("admin"))
        ));
        claims.put("azp", "jbpmn");

        Jwt jwt = createMockJwt(claims);
        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwt);

        var authorities = token.getAuthorities();
        assertEquals(1, authorities.size());
        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_admin")));
    }
}
