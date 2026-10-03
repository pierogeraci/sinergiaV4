package it.csa.sinergia.api.security;

import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import java.util.stream.Collectors;

/** Only locally provisioned RSA keys and explicitly allowed issuers are trusted. */
public class ApiJwtDecoder implements JwtDecoder {
    private final NimbusJwtDecoder delegate;

    public ApiJwtDecoder(String publicKeyPath, String allowedIssuers) throws Exception {
        String pem = Files.readString(Path.of(publicKeyPath))
                .replace("-----BEGIN PUBLIC KEY-----", "").replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s+", "");
        RSAPublicKey key = (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(pem)));
        Set<String> issuers = Arrays.stream(allowedIssuers.split(",")).map(String::trim)
                .filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        if (issuers.isEmpty()) throw new IllegalArgumentException("At least one local JWT issuer is required");
        delegate = NimbusJwtDecoder.withPublicKey(key).build();
        OAuth2TokenValidator<Jwt> identityClaims = jwt -> {
            try {
                boolean valid = jwt.getExpiresAt() != null && text(jwt.getSubject())
                        && text(jwt.getClaimAsString("realm"))
                        && text(jwt.getClaimAsString("preferred_username"))
                        && issuers.contains(jwt.getClaimAsString("iss"));
                if (valid) return OAuth2TokenValidatorResult.success();
            } catch (RuntimeException ignored) {
                // Malformed claim types are invalid credentials, never server errors.
            }
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Required identity claims or issuer are invalid", null));
        };
        delegate.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(), identityClaims));
    }

    private static boolean text(String value) { return value != null && !value.isBlank(); }

    @Override public Jwt decode(String token) throws JwtException { return delegate.decode(token); }
}