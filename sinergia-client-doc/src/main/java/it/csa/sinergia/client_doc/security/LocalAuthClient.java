package it.csa.sinergia.client_doc.security;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import it.csa.sinergia.client_doc.exceptions.KeycloakAuthException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Implementazione di AuthTokenClient per auth.mode=local (Spring Boot 2.6.6).
 * Verifica le credenziali su zoon-user-manager, genera un JWT firmato RS256 localmente.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class LocalAuthClient implements AuthTokenClient, InitializingBean {

    @Value("${local.jwt.private-key-path}")
    private String privateKeyPath;

    @Value("${local.jwt.issuer:http://localhost:8083/local-auth}")
    private String issuer;

    @Value("${local.jwt.expiry-seconds:3600}")
    private long expirySeconds;

    @Value("${local.user-manager.url:http://localhost:8082}")
    private String userManagerUrl;

    // FIX (Piero Geraci): elenco (configurabile) degli utenti locali con ruolo admin.
    // Ora usato SOLO come fallback di bootstrap quando i profili reali dell'utente
    // non sono recuperabili da zoon-engine (che li legge da Mongo).
    @Value("${local-auth.admin-users:testadmin,admin}")
    private List<String> localAdminUsers;

    // zoon-engine espone /public/local-auth/profile-roles (solo auth.mode=local):
    // deriva i profile-roles dai profili applicativi persistiti dell'utente.
    @Value("${local.engine.url:http://localhost:8085}")
    private String engineUrl;

    private RSAPrivateKey privateKey;
    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public void afterPropertiesSet() throws Exception {
        this.privateKey = loadPrivateKey(privateKeyPath);
        log.info("[LocalAuthClient] Inizializzato con chiave privata: {}", privateKeyPath);
    }

    @Override
    public TokenResponse loginWithPassword(String username, String password) {
        Map<?, ?> userInfo = verifyCredentials(username, password);

        String userId  = (String) userInfo.get("userId");
        String email   = userInfo.containsKey("email") ? (String) userInfo.get("email") : "";
        String token   = generateToken(userId, username, email);

        TokenResponse tr = new TokenResponse();
        tr.setAccessToken(token);
        tr.setRefreshToken(token);
        tr.setTokenType("Bearer");
        tr.setExpiresIn(expirySeconds);
        return tr;
    }

    @Override
    public TokenResponse refresh(String refreshToken) {
        TokenResponse tr = new TokenResponse();
        tr.setAccessToken(refreshToken);
        tr.setRefreshToken(refreshToken);
        tr.setTokenType("Bearer");
        tr.setExpiresIn(expirySeconds);
        return tr;
    }

    @Override
    public void logout(String refreshToken) {
        log.debug("[LocalAuthClient] logout: no-op in local mode");
    }

    @SuppressWarnings("unchecked")
    private Map<?, ?> verifyCredentials(String username, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, String> body = Map.of("username", username, "password", password);
        HttpEntity<Map<String, String>> req = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<Map> resp = restTemplate.exchange(
                    // MICROSERVICE_*_URL è solo host:porta - serve il context path del servizio
                    userManagerUrl + "/sinergia-user-manager/api/internal/local-auth/verify",
                    HttpMethod.POST, req, Map.class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                return resp.getBody();
            }
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode().value() == 401) {
                throw new KeycloakAuthException("Credenziali non valide", HttpStatus.UNAUTHORIZED, "invalid_credentials");
            }
            log.error("[LocalAuthClient] verifyCredentials error: {}", e.getMessage());
        } catch (Exception e) {
            log.error("[LocalAuthClient] verifyCredentials error: {}", e.getMessage());
        }
        throw new KeycloakAuthException("Credenziali non valide", HttpStatus.UNAUTHORIZED, "invalid_credentials");
    }

    private String generateToken(String userId, String username, String email) {
        try {
            Date now    = new Date();
            Date expiry = new Date(now.getTime() + expirySeconds * 1000L);

            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(userId)
                    .issuer(issuer)
                    .issueTime(now)
                    .expirationTime(expiry)
                    .claim("preferred_username", username)
                    .claim("email", email)
                    .claim("realm", "master")
                    // given_name / family_name: in local mode non abbiamo first/last name
                    // distinti — usiamo lo username per entrambi (stessa logica di LocalJwtGenerator).
                    .claim("given_name", username)
                    .claim("family_name", username)
                    .claim("groupMembership", List.of())
                    .claim("roles", List.of())
                    // Il claim "profile-roles" riflette i profili applicativi reali dell'utente
                    // (recuperati dall'endpoint local-auth di zoon-engine, che li legge da Mongo).
                    // La lista statica local-auth.admin-users resta solo come fallback di bootstrap.
                    .claim("profile-roles", resolveProfileRoles(username))
                    .claim("name", username)
                    .build();

            SignedJWT signed = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).build(), claims);
            signed.sign(new RSASSASigner(privateKey));
            return signed.serialize();
        } catch (JOSEException e) {
            throw new RuntimeException("[LocalAuthClient] Errore firma JWT: " + e.getMessage(), e);
        }
    }

    /**
     * profile-roles derivati dai profili reali dell'utente via zoon-engine;
     * fallback di bootstrap sulla lista statica se il lookup fallisce.
     */
    @SuppressWarnings("unchecked")
    private List<String> resolveProfileRoles(String username) {
        try {
            ResponseEntity<List> resp = restTemplate.getForEntity(
                    engineUrl + "/public/local-auth/profile-roles?username={u}&realm=master",
                    List.class, username);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                return (List<String>) resp.getBody();
            }
        } catch (Exception e) {
            log.warn("[LocalAuthClient] Lookup profile-roles fallito per {}: {} - fallback bootstrap",
                    username, e.getMessage());
        }
        return localAdminUsers.contains(username) ? List.of("admin") : List.of();
    }

    private RSAPrivateKey loadPrivateKey(String path) throws Exception {
        String pem;
        try {
            pem = Files.readString(Paths.get(path));
        } catch (IOException e) {
            throw new IllegalStateException("[LocalAuthClient] Chiave privata non trovata: " + path, e);
        }
        String keyContent = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replace("-----BEGIN RSA PRIVATE KEY-----", "")
                .replace("-----END RSA PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");
        byte[] keyBytes = Base64.getDecoder().decode(keyContent);
        return (RSAPrivateKey) KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
    }
}
