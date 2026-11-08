package it.csa.sinergia.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

/**
 * Operator-owned registry, re-read for every request: no stale cache after revocation.
 * Secrets are random 256-bit values; only their SHA-256 digest is persisted.
 */
@Service
public class IntegrationCredentials {
    private final Path registry;
    private final ObjectMapper mapper = new ObjectMapper();

    public IntegrationCredentials(@Value("${api.integrations.registry-path:}") String path) {
        registry = path.isBlank() ? null : Path.of(path);
        mapper.findAndRegisterModules();
    }

    public static class Credential {
        public String id, integrationId, secretSha256, tenantId, userId, username, profileId;
        public Instant expiresAt;
        public boolean enabled;
        // Exact "METHOD /v1/api/..." entries. No globs, no implicit read/write grants.
        public Set<String> permissions;
    }

    public Credential authenticate(String key, String method, String path) {
        if (key == null || !key.matches("[A-Za-z0-9_-]{1,64}\\.[A-Za-z0-9_-]{43}"))
            throw new ApiAccessFailure(401, "INVALID_INTEGRATION_KEY");
        if (registry == null) throw new ApiAccessFailure(401, "INVALID_INTEGRATION_KEY");
        List<Credential> entries;
        try {
            if (Files.size(registry) > 1024 * 1024) throw new IllegalArgumentException();
            entries = Arrays.asList(mapper.readValue(Files.readAllBytes(registry), Credential[].class));
            Set<String> ids = new HashSet<>();
            for (Credential entry : entries) {
                if (entry == null || !text(entry.id) || !ids.add(entry.id)
                        || !text(entry.integrationId) || !text(entry.tenantId) || !text(entry.userId)
                        || !text(entry.username) || !text(entry.profileId) || entry.expiresAt == null
                        || entry.secretSha256 == null || !entry.secretSha256.matches("[a-f0-9]{64}")
                        || entry.permissions == null || entry.permissions.isEmpty()
                        || entry.permissions.stream().anyMatch(p -> !allowedPermission(p)))
                    throw new IllegalArgumentException();
            }
        } catch (Exception ex) {
            throw new ApiAccessFailure(503, "INTEGRATION_REGISTRY_UNAVAILABLE");
        }
        String[] parts = key.split("\\.", 2);
        Credential credential = entries.stream().filter(e -> e.id.equals(parts[0])).findFirst().orElse(null);
        String digest;
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(parts[1].getBytes(StandardCharsets.US_ASCII));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) hex.append(String.format("%02x", b & 255));
            digest = hex.toString();
        } catch (Exception ex) { throw new IllegalStateException(ex); }
        if (credential == null || !MessageDigest.isEqual(digest.getBytes(StandardCharsets.US_ASCII),
                credential.secretSha256.getBytes(StandardCharsets.US_ASCII))
                || !credential.enabled || !credential.expiresAt.isAfter(Instant.now()))
            throw new ApiAccessFailure(401, "INVALID_INTEGRATION_KEY");
        if (!credential.permissions.contains(method + " " + path))
            throw new ApiAccessFailure(403, "INTEGRATION_PERMISSION_DENIED");
        return credential;
    }

    private static boolean allowedPermission(String value) {
        if (value == null || !value.matches("(GET|POST|PUT|DELETE) /v1/api/[A-Za-z0-9/_-]+")) return false;
        String path = value.substring(value.indexOf(' ') + 1);
        // Never allow key holders to obtain reusable tokens or change their bound identity.
        return path.startsWith("/v1/api/users/profiles/items/")
                || value.equals("POST /v1/api/hl7/postMessageHL7/");
    }

    private static boolean text(String value) { return value != null && !value.isBlank(); }
}