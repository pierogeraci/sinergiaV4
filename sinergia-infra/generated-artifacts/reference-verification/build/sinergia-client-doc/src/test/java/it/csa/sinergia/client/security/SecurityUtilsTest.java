package it.csa.sinergia.client.security;

import it.csa.sinergia.client_doc.Application;
import it.csa.sinergia.client_doc.security.SecurityUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest (classes = Application.class)
class SecurityUtilsTest {

    @Autowired
    SecurityUtils securityUtils;
    @MockBean
    BuildProperties buildProperties;

    @Value("${keycloak.group-claim-name}")
    private String groupClaimName;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void putJwtInContext(Map<String, Object> claims) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claims(c -> c.putAll(claims))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @Test
    void should_return_empty_list_when_no_groups_are_present() {
        Map<String, Object> claims = new HashMap<>();
        claims.put(groupClaimName, null);

        putJwtInContext(claims);

        List<String> result = securityUtils.getGroupsListFromToken();
        assertThat(result).isEmpty();
    }

    @Test
    void should_throw_exception_when_token_is_not_available() {
        SecurityContextHolder.clearContext();
        assertThrows(IllegalStateException.class, () -> securityUtils.getGroupsListFromToken());
    }

    @Test
    void should_return_list_with_one_group() {
        Map<String, Object> claims = new HashMap<>();
        claims.put(groupClaimName, List.of("/gruppo"));

        putJwtInContext(claims);

        List<String> result = securityUtils.getGroupsListFromToken();
        assertThat(result).containsExactly("gruppo");
    }

    @Test
    void should_return_list_with_two_groups() {
        Map<String, Object> claims = new HashMap<>();
        claims.put(groupClaimName, List.of("gruppo", "/gruppo/subgrup"));

        putJwtInContext(claims);

        List<String> result = securityUtils.getGroupsListFromToken();
        assertThat(result).containsExactly("gruppo", "subgrup");
    }
}
