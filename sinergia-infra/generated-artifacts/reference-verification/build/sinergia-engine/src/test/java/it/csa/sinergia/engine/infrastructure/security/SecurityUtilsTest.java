package it.csa.sinergia.engine.infrastructure.security;

import it.csa.sinergia.engine.TestContainersManagerLight;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
public class SecurityUtilsTest extends TestContainersManagerLight {

    @Autowired
    SecurityUtils securityUtils;

    @Value("${keycloak.group-claim-name}")
    private String groupClaimName;

    @DisplayName("GroupsListFromToken - should return empty list when no groups are present")
    @Test
    void should_return_empty_list_when_no_groups_are_present() {
        Map<String, Object> claims = new HashMap<>();
        claims.put(groupClaimName, null);

        Jwt jwtMock = mock(Jwt.class);
        when(jwtMock.getClaims()).thenReturn(claims);

        JwtAuthenticationToken authTokenMock = mock(JwtAuthenticationToken.class);
        when(authTokenMock.getToken()).thenReturn(jwtMock);

        SecurityContextHolder.getContext().setAuthentication(authTokenMock);

        List<String> result = securityUtils.getGroupsListFromToken();

        assertThat(result).isEmpty();
    }

    @DisplayName("GroupsListFromToken - should throw exception when token is not available")
    @Test
    void should_throw_exception_when_token_is_not_available() {
        SecurityContextHolder.getContext().setAuthentication(null);

        assertThrows(IllegalStateException.class, () -> securityUtils.getGroupsListFromToken());
    }

    @DisplayName("GroupsListFromToken - should return list with one group")
    @Test
    void should_return_list_with_one_group() {
        Map<String, Object> claims = new HashMap<>();
        claims.put(groupClaimName, List.of("/gruppo"));

        Jwt jwtMock = mock(Jwt.class);
        when(jwtMock.getClaims()).thenReturn(claims);

        JwtAuthenticationToken authTokenMock = mock(JwtAuthenticationToken.class);
        when(authTokenMock.getToken()).thenReturn(jwtMock);

        SecurityContextHolder.getContext().setAuthentication(authTokenMock);

        List<String> result = securityUtils.getGroupsListFromToken();

        assertThat(result).containsExactly("gruppo");
    }

    @DisplayName("GroupsListFromToken - should return list with two groups")
    @Test
    void should_return_list_with_two_groups() {
        Map<String, Object> claims = new HashMap<>();
        claims.put(groupClaimName, List.of("gruppo", "/gruppo/subgrup"));

        Jwt jwtMock = mock(Jwt.class);
        when(jwtMock.getClaims()).thenReturn(claims);

        JwtAuthenticationToken authTokenMock = mock(JwtAuthenticationToken.class);
        when(authTokenMock.getToken()).thenReturn(jwtMock);

        SecurityContextHolder.getContext().setAuthentication(authTokenMock);

        List<String> result = securityUtils.getGroupsListFromToken();

        assertThat(result).containsExactly("gruppo", "subgrup");
    }
}
