package it.csa.sinergia.engine.infrastructure.idm;

import it.csa.sinergia.engine.domain.exception.TechnicalException;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.Keycloak;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.net.ssl.SSLContext;
import java.security.NoSuchAlgorithmException;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_SSL_CONTEXT_ERROR_CODE;

@Component
@Slf4j
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
        name = "auth.mode", havingValue = "keycloak", matchIfMissing = true)
public class KeycloakClientFactory {

    @Value("${keycloak.server-url}")
    private String serverUrl;

    @Value("${keycloak.client-id}")
    private String clientId;

    @Value("${keycloak.username}")
    private String adminUsername;

    @Value("${keycloak.password}")
    private String adminPassword;

    @Value("${keycloak.realm}")
    private String realm;

    public Keycloak buildClient() {

        log.debug("Creating Keycloak client for realm: {}", realm);
        log.debug("Keycloak server URL: {}", serverUrl);
        log.debug("Keycloak client ID: {}", clientId);
        log.debug("Keycloak admin username: {}", adminUsername);
        log.debug("Keycloak admin password: {}", adminPassword != null ? adminPassword.charAt(0)+"****"+adminPassword.charAt(adminPassword.length()-1) : "null");

        try {
            return Keycloak.getInstance(serverUrl, realm, adminUsername, adminPassword, clientId);
        } catch (Exception e) {
            log.error("Error creating buildClient", e);
            throw new TechnicalException("Error on get SSL Context", TECHNICAL_ERROR_SSL_CONTEXT_ERROR_CODE, e);
        }
    }
}
