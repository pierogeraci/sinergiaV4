package it.csa.sinergia.api.security;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import java.nio.file.*;
import java.security.*;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.*;

/** Internal short-lived delegation only; never returned to the integration caller. */
@Service
public class IntegrationTokenIssuer {
    private final String keyPath, issuer;
    private final JwtDecoder decoder;
    public IntegrationTokenIssuer(JwtDecoder decoder,
            @Value("${api.integrations.private-key-path:}") String keyPath,
            @Value("${api.integrations.issuer:http://localhost:8085/local-auth}") String issuer) {
        this.decoder = decoder;
        this.keyPath = keyPath;
        this.issuer = issuer;
    }

    public Jwt issue(IntegrationCredentials.Credential credential) {
        try {
            if (keyPath.isBlank()) throw new IllegalStateException();
            String pem = Files.readString(Path.of(keyPath)).replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "").replaceAll("\\s+", "");
            RSAPrivateKey key = (RSAPrivateKey) KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)));
            Instant now = Instant.now();
            Instant expiry = credential.expiresAt.isBefore(now.plusSeconds(30))
                    ? credential.expiresAt : now.plusSeconds(30);
            SignedJWT token = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256),
                    new JWTClaimsSet.Builder().issuer(issuer).subject(credential.userId)
                            .claim("realm", credential.tenantId).claim("preferred_username", credential.username)
                            .claim("integration_key_id", credential.id)
                            .issueTime(Date.from(now)).expirationTime(Date.from(expiry))
                            .jwtID(UUID.randomUUID().toString()).build());
            token.sign(new RSASSASigner(key));
            return decoder.decode(token.serialize());
        } catch (Exception ex) {
            throw new ApiAccessFailure(503, "INTEGRATION_IDENTITY_UNAVAILABLE");
        }
    }
}