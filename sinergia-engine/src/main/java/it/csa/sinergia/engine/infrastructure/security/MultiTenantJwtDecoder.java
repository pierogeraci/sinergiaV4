package it.csa.sinergia.engine.infrastructure.security;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtException;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MultiTenantJwtDecoder implements JwtDecoder {
    private final Map<String, JwtDecoder> decoderCache = new ConcurrentHashMap<>();

    @Override
    public Jwt decode(String token) throws JwtException {
        // Decodifica il payload (non verificato) per estrarre il `iss`
        String[] chunks = token.split("\\.");
        if (chunks.length < 2) {
            throw new JwtException("Invalid JWT token");
        }

        String payload = new String(java.util.Base64.getUrlDecoder().decode(chunks[1]));
        String issuer = extractIssuerFromPayload(payload);

        if (issuer == null) {
            throw new JwtException("Issuer not found in token");
        }

        return getDecoderForIssuer(issuer).decode(token);
    }

    private JwtDecoder getDecoderForIssuer(String issuer) {
        return decoderCache.computeIfAbsent(issuer, JwtDecoders::fromIssuerLocation);
    }

    private String extractIssuerFromPayload(String payloadJson) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, Object> claims = mapper.readValue(payloadJson, Map.class);
            return (String) claims.get("iss");
        } catch (Exception e) {
            throw new JwtException("Unable to extract issuer from token", e);
        }
    }
}
