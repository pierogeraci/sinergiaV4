package it.csa.sinergia.api.security;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.oauth2.jwt.JwtException;
import java.nio.file.*;
import java.security.*;
import java.security.interfaces.RSAPrivateKey;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ApiJwtDecoderTest {
    @TempDir Path dir;
    KeyPair pair;
    ApiJwtDecoder decoder;
    @BeforeEach void setup() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048); pair = generator.generateKeyPair();
        Path pub = dir.resolve("public.pem");
        Files.writeString(pub, "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getEncoder().encodeToString(pair.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----");
        decoder = new ApiJwtDecoder(pub.toString(), "https://trusted.test");
    }
    String token(String issuer, String tenant, Date expiry, KeyPair key) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder().issuer(issuer).subject("subject")
                .claim("realm", tenant).claim("preferred_username", "user")
                .expirationTime(expiry).issueTime(new Date()).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner((RSAPrivateKey) key.getPrivate()));
        return jwt.serialize();
    }
    @Test void validSignatureAndClaimsAccepted() throws Exception {
        assertEquals("subject", decoder.decode(token("https://trusted.test", "tenant",
                new Date(System.currentTimeMillis()+300000), pair)).getSubject());
    }
    @Test void expiredDenied() throws Exception {
        String value = token("https://trusted.test", "tenant", new Date(System.currentTimeMillis()-300000), pair);
        assertThrows(JwtException.class, () -> decoder.decode(value));
    }
    @Test void unknownIssuerDenied() throws Exception {
        String value = token("https://attacker.test", "tenant", new Date(System.currentTimeMillis()+300000), pair);
        assertThrows(JwtException.class, () -> decoder.decode(value));
    }
    @Test void missingTenantDenied() throws Exception {
        String value = token("https://trusted.test", null, new Date(System.currentTimeMillis()+300000), pair);
        assertThrows(JwtException.class, () -> decoder.decode(value));
    }
    @Test void missingExpiryDenied() throws Exception {
        String value = token("https://trusted.test", "tenant", null, pair);
        assertThrows(JwtException.class, () -> decoder.decode(value));
    }
    @Test void wrongSignatureDenied() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA"); generator.initialize(2048);
        String value = token("https://trusted.test", "tenant", new Date(System.currentTimeMillis()+300000),
                generator.generateKeyPair());
        assertThrows(JwtException.class, () -> decoder.decode(value));
    }
}