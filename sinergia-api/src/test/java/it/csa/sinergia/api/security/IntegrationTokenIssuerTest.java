package it.csa.sinergia.api.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.security.*;
import java.time.Instant;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;

class IntegrationTokenIssuerTest {
    @TempDir Path directory;
    @Test void signedDelegationHasBoundClaimsAndShortExpiry() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();
        Path privateKey = directory.resolve("private.pem"), publicKey = directory.resolve("public.pem");
        Files.writeString(privateKey, "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded()) + "\n-----END PRIVATE KEY-----");
        Files.writeString(publicKey, "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()) + "\n-----END PUBLIC KEY-----");
        ApiJwtDecoder decoder = new ApiJwtDecoder(publicKey.toString(), "http://test/issuer");
        IntegrationTokenIssuer issuer = new IntegrationTokenIssuer(decoder, privateKey.toString(), "http://test/issuer");
        IntegrationCredentials.Credential credential = new IntegrationCredentials.Credential();
        credential.id = "key1"; credential.userId = "user"; credential.username = "laboratory";
        credential.tenantId = "tenant"; credential.expiresAt = Instant.now().plusSeconds(300);
        var jwt = issuer.issue(credential);
        assertEquals("user", jwt.getSubject());
        assertEquals("tenant", jwt.getClaimAsString("realm"));
        assertEquals("key1", jwt.getClaimAsString("integration_key_id"));
        assertTrue(jwt.getExpiresAt().getEpochSecond() - jwt.getIssuedAt().getEpochSecond() <= 30);
        credential.expiresAt = Instant.now().plusSeconds(10);
        assertTrue(!issuer.issue(credential).getExpiresAt().isAfter(credential.expiresAt));
        Files.delete(privateKey);
        assertEquals(503, assertThrows(ApiAccessFailure.class, () -> issuer.issue(credential)).getStatus());
    }
}