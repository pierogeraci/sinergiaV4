package it.csa.sinergia.clientapi.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.csa.sinergia.clientapi.config.ClientApiProperties;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Token RS256 di breve durata con cui il servizio dimostra all'engine l'identità legata alla
 * chiave. Usato solo per la risoluzione dell'identità; non viene mai restituito al chiamante.
 */
@Service
public class InternalTokenIssuer {
    private static final Base64.Encoder URL = Base64.getUrlEncoder().withoutPadding();
    private final String keyPath;
    private final String issuer;
    private final ObjectMapper mapper = new ObjectMapper();

    public InternalTokenIssuer(ClientApiProperties properties) {
        this.keyPath = properties.getIntegrations().getPrivateKeyPath();
        this.issuer = properties.getIntegrations().getIssuer();
    }

    public String issue(IntegrationCredentials.Credential credential) {
        try {
            if (keyPath == null || keyPath.isBlank()) throw new IllegalStateException();
            String pem = Files.readString(Path.of(keyPath)).replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "").replaceAll("\\s+", "");
            PrivateKey key = KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)));
            Instant now = Instant.now();
            Instant expiry = credential.expiresAt.isBefore(now.plusSeconds(30))
                    ? credential.expiresAt : now.plusSeconds(30);
            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("iss", issuer);
            claims.put("sub", credential.userId);
            claims.put("realm", credential.tenantId);
            claims.put("preferred_username", credential.username);
            claims.put("integration_key_id", credential.id);
            claims.put("iat", now.getEpochSecond());
            claims.put("exp", expiry.getEpochSecond());
            claims.put("jti", UUID.randomUUID().toString());
            String signingInput = URL.encodeToString("{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8))
                    + "." + URL.encodeToString(mapper.writeValueAsBytes(claims));
            Signature signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(key);
            signer.update(signingInput.getBytes(StandardCharsets.US_ASCII));
            return signingInput + "." + URL.encodeToString(signer.sign());
        } catch (Exception ex) {
            throw new ApiAccessFailure(503, "INTEGRATION_IDENTITY_UNAVAILABLE");
        }
    }
}
