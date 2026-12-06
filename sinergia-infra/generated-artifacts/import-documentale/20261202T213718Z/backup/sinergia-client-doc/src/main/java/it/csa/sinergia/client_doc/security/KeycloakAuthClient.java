package it.csa.sinergia.client_doc.security;

import it.csa.sinergia.client_doc.config.KeycloakProperties;
import it.csa.sinergia.client_doc.exceptions.KeycloakAuthException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
        name = "auth.mode", havingValue = "keycloak", matchIfMissing = true)
public class KeycloakAuthClient implements AuthTokenClient {
    private final KeycloakProperties props;
    private final RestTemplate keycloakRestTemplate;

    public TokenResponse loginWithPassword(String username, String password) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "password");
        form.add("client_id", props.getClientId());
        if (props.getClientSecret() != null && !props.getClientSecret().isBlank()) {
            form.add("client_secret", props.getClientSecret());
        }
        form.add("username", username);
        form.add("password", password);
        return postForm(form);
    }

    public TokenResponse refresh(String refreshToken) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "refresh_token");
        form.add("client_id", props.getClientId());
        if (props.getClientSecret() != null && !props.getClientSecret().isBlank()) {
            form.add("client_secret", props.getClientSecret());
        }
        form.add("refresh_token", refreshToken);
        return postForm(form);
    }

    public void logout(String refreshToken) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("client_id", props.getClientId());
        if (props.getClientSecret() != null && !props.getClientSecret().isBlank()) {
            form.add("client_secret", props.getClientSecret());
        }
        form.add("refresh_token", refreshToken);

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        var req = new HttpEntity<>(form, headers);

        try {
            var resp = keycloakRestTemplate.exchange(
                    props.logout(), HttpMethod.POST, req, Void.class);
            if (resp.getStatusCode().is2xxSuccessful()) {
                return;
            }
            log.warn("Unexpected response from Keycloak on logout: " + resp.getStatusCode());
        } catch (HttpStatusCodeException e) {
            String body = e.getResponseBodyAsString();
            log.warn("Keycloak logout request failed: {} - {} body={}",
                    e.getStatusCode(), e.getStatusText(), body);
        }
    }

    private TokenResponse postForm(MultiValueMap<String, String> form) {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        var req = new HttpEntity<>(form, headers);

        try {
            var resp = keycloakRestTemplate.exchange(
                    props.getToken(), HttpMethod.POST, req, TokenResponse.class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                return resp.getBody();
            }
            throw new IllegalStateException("Unexpected response from Keycloak: " + resp.getStatusCode());
        } catch (HttpStatusCodeException e) {
            String body = e.getResponseBodyAsString();
            log.warn("Keycloak token request failed: {} - {} body={}",
                    e.getStatusCode(), e.getStatusText(), body);

            if (e.getStatusCode().value() == 401) {
                if (body.contains("invalid_grant")) {
                    throw new KeycloakAuthException(
                            "Credenziali non valide (username o password errati).",
                            HttpStatus.UNAUTHORIZED,
                            "INVALID_CREDENTIALS"
                    );
                } else if (body.contains("invalid_client")) {
                    throw new KeycloakAuthException(
                            "Client non valido: configurazione client_id/client_secret errata.",
                            HttpStatus.UNAUTHORIZED,
                            "INVALID_CLIENT"
                    );
                } else if (body.contains("unauthorized_client")) {
                    throw new KeycloakAuthException(
                            "Client non autorizzato per il grant richiesto (abilita Direct Access Grants).",
                            HttpStatus.UNAUTHORIZED,
                            "UNAUTHORIZED_CLIENT"
                    );
                }
                else {
                    throw new KeycloakAuthException(
                            "Autenticazione fallita",
                            HttpStatus.UNAUTHORIZED,
                            "UNAUTHORIZED_CLIENT"
                    );
                }
            }
            throw new KeycloakAuthException(
                    "Autenticazione Keycloak fallita: " + e.getStatusCode(),
                    e.getStatusCode(),
                    "KC_GENERIC"
            );
        }
    }

}
