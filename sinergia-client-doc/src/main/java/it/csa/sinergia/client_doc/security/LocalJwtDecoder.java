package it.csa.sinergia.client_doc.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * JwtDecoder per auth.mode=local (Spring Boot 2.6.6): verifica i JWT RS256
 * firmati da LocalAuthClient usando la chiave pubblica locale.
 */
@Configuration
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class LocalJwtDecoder {

    @Value("${local.jwt.public-key-path}")
    private String publicKeyPath;

    @Bean
    public JwtDecoder jwtDecoder() throws Exception {
        String pem = Files.readString(Paths.get(publicKeyPath))
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
        byte[] der = Base64.getDecoder().decode(pem);
        RSAPublicKey publicKey = (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(der));
        return NimbusJwtDecoder.withPublicKey(publicKey).build();
    }
}
