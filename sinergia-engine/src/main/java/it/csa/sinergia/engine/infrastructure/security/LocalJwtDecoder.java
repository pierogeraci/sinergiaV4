package it.csa.sinergia.engine.infrastructure.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * JwtDecoder per auth.mode=local.
 * Verifica i JWT firmati con la chiave RSA privata locale,
 * usando la corrispondente chiave pubblica.
 * Non si connette a Keycloak.
 */
@Slf4j
public class LocalJwtDecoder implements JwtDecoder {

    private final NimbusJwtDecoder delegate;

    public LocalJwtDecoder(String publicKeyPath) throws Exception {
        RSAPublicKey publicKey = loadPublicKey(publicKeyPath);
        this.delegate = NimbusJwtDecoder.withPublicKey(publicKey).build();
        log.info("[LocalJwtDecoder] Inizializzato con chiave pubblica: {}", publicKeyPath);
    }

    @Override
    public Jwt decode(String token) throws JwtException {
        return delegate.decode(token);
    }

    private RSAPublicKey loadPublicKey(String path) throws Exception {
        String pem;
        try {
            pem = Files.readString(Paths.get(path));
        } catch (IOException e) {
            throw new IllegalStateException("[LocalJwtDecoder] Impossibile leggere la chiave pubblica da: " + path, e);
        }

        String keyContent = pem
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s+", "");

        byte[] keyBytes = Base64.getDecoder().decode(keyContent);
        X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        return (RSAPublicKey) kf.generatePublic(spec);
    }
}
