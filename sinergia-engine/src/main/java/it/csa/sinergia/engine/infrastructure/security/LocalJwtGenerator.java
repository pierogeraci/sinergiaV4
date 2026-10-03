package it.csa.sinergia.engine.infrastructure.security;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Date;
import java.util.List;

/**
 * Genera JWT firmati RS256 per auth.mode=local (zona-engine, SB 3.4.4).
 * Usato da LocalAuthController per emettere token per admin-ui.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class LocalJwtGenerator implements InitializingBean {

    @Value("${local.jwt.private-key-path}")
    private String privateKeyPath;

    @Value("${local.jwt.issuer:http://localhost:8085/local-auth}")
    private String issuer;

    @Value("${local.jwt.expiry-seconds:3600}")
    private long expirySeconds;

    private RSAPrivateKey privateKey;

    // FIX (Piero Geraci): elenco (configurabile) degli utenti locali con ruolo admin.
    // Ora usato SOLO come fallback di bootstrap quando l'utente non esiste ancora
    // nel DB applicativo (Mongo); altrimenti i profile-roles derivano dai profili reali.
    @Value("${local-auth.admin-users:testadmin,admin}")
    private List<String> localAdminUsers;

    // Deriva i profile-roles dai profili applicativi persistiti dell'utente.
    @Autowired
    private LocalProfileRolesResolver profileRolesResolver;

    @Override
    public void afterPropertiesSet() throws Exception {
        this.privateKey = loadPrivateKey(privateKeyPath);
        log.info("[LocalJwtGenerator] Inizializzato con chiave privata: {}", privateKeyPath);
    }

    public String generate(String userId, String username, String email,
                           String realm, List<String> groups, List<String> roles) {
        return generate(userId, username, email, realm, groups, roles, null);
    }

    // FIX (Piero Geraci): overload con profileRoles derivati dai profili reali dell'utente.
    // Semantica: null = utente assente nell'IDM locale (bootstrap → fallback configurato
    // local-auth.admin-users); lista (anche vuota) = profili risolti o errore operativo,
    // il fallback NON si applica (fail-closed).
    public String generate(String userId, String username, String email,
                           String realm, List<String> groups, List<String> roles,
                           List<String> profileRoles) {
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
                    .claim("realm", realm)
                    // given_name / family_name: in local mode non abbiamo first/last name
                    // distinti nel DB — usiamo lo username per entrambi così il widget
                    // delle iniziali (given_name[0] + family_name[0]) non crasha.
                    // Da aggiornare se in futuro si aggiunge nom/cognome alla tabella utente.
                    .claim("given_name", username)
                    .claim("family_name", username)
                    .claim("groupMembership", groups != null ? groups : List.of())
                    .claim("roles",           roles  != null ? roles  : List.of())
                    // Il claim "profile-roles" (keycloak.profile-roles-claim) riflette i profili
                    // applicativi reali dell'utente. Se il chiamante ha già risolto i profili
                    // (lista, anche vuota = fail-closed) viene usata quella; se null, li deriva
                    // qui da Mongo con fallback di bootstrap su local-auth.admin-users.
                    .claim("profile-roles",
                            profileRoles != null
                                    ? profileRoles
                                    : resolveProfileRoles(username, realm))
                    .claim("name", username)
                    .build();

            SignedJWT signedJWT = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).build(), claims);
            signedJWT.sign(new RSASSASigner(privateKey));
            return signedJWT.serialize();
        } catch (JOSEException e) {
            throw new RuntimeException("[LocalJwtGenerator] Errore firma JWT: " + e.getMessage(), e);
        }
    }

    /**
     * profile-roles derivati dai profili reali dell'utente; se l'utente non è
     * presente nel DB applicativo, fallback di bootstrap sulla lista statica.
     */
    public List<String> resolveProfileRoles(String username, String realm) {
        List<String> derived = profileRolesResolver.resolveProfileRoles(username, realm)
                .orElse(List.of());
        if (!derived.isEmpty()) {
            return derived;
        }
        // Bootstrap: utente senza profili applicativi (o non ancora presente in Mongo)
        return localAdminUsers.contains(username) ? List.of("admin") : List.of();
    }

    private RSAPrivateKey loadPrivateKey(String path) throws Exception {
        String pem;
        try {
            pem = Files.readString(Paths.get(path));
        } catch (IOException e) {
            throw new IllegalStateException("[LocalJwtGenerator] Chiave privata non trovata: " + path, e);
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
