package it.csa.sinergia.engine.infrastructure.idm;

import org.springframework.http.*;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;


import java.util.List;
import java.util.Map;

public class KcTestUtil {

    // Personalizza questi parametri secondo il tuo realm e client!
    public static String obtainAccessToken(
            String realm,
            String clientId,
            String username,
            String password,
            int keycloakPort,
            String host
    ) {
        String tokenEndpoint = String.format(
                "http://%s:%d/realms/%s/protocol/openid-connect/token",
                host, keycloakPort, realm
        );

        RestTemplate restTemplate = new RestTemplate();

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", clientId);
        form.add("username", username);
        form.add("password", password);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(form, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                tokenEndpoint,
                HttpMethod.POST,
                entity,
                Map.class
        );

        if (response.getStatusCode() != HttpStatus.OK || !response.getBody().containsKey("access_token")) {
            throw new RuntimeException("Impossibile ottenere l'access token da Keycloak");
        }

        return (String) response.getBody().get("access_token");
    }

    // Inietta qui il JwtDecoder dal contesto Spring
    public static void authenticateWithAccessToken(JwtDecoder jwtDecoder, String accessToken) {
        Jwt jwt = jwtDecoder.decode(accessToken);
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(jwt, List.of());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }
}
