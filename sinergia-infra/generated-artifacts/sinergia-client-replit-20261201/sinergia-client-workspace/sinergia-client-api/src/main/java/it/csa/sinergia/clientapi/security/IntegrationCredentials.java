package it.csa.sinergia.clientapi.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.csa.sinergia.clientapi.config.ClientApiProperties;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

/**
 * Registro delle chiavi di integrazione gestito dall'operatore, riletto a ogni richiesta (una
 * revoca vale subito). Del segreto si conserva solo l'impronta SHA-256. Stesso formato del registro
 * di sinergia-api, ma con permessi propri di questo servizio: una chiave dell'uno non apre l'altro.
 */
@Service
public class IntegrationCredentials {
    /** Operazioni concedibili, una per voce: nessun permesso implicito o con caratteri jolly. */
    public static final Set<String> GRANTABLE = Set.of("POST /v1/documents/", "POST /v1/documents/file/",
            "GET /v1/documents/", "GET /v1/documents/file/");

    private final Path registry;
    private final ObjectMapper mapper = new ObjectMapper();

    public IntegrationCredentials(ClientApiProperties properties) {
        String path = properties.getIntegrations().getRegistryPath();
        registry = path == null || path.isBlank() ? null : Path.of(path);
        mapper.findAndRegisterModules();
    }

    public static class Credential {
        public String id, integrationId, secretSha256, tenantId, userId, username, profileId;
        public Instant expiresAt;
        public boolean enabled;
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
                        || !GRANTABLE.containsAll(entry.permissions))
                    throw new IllegalArgumentException();
            }
        } catch (Exception ex) {
            throw new ApiAccessFailure(503, "INTEGRATION_REGISTRY_UNAVAILABLE");
        }
        String[] parts = key.split("\\.", 2);
        Credential credential = entries.stream().filter(e -> e.id.equals(parts[0])).findFirst().orElse(null);
        String digest = sha256Hex(parts[1]);
        if (credential == null || !MessageDigest.isEqual(digest.getBytes(StandardCharsets.US_ASCII),
                credential.secretSha256.getBytes(StandardCharsets.US_ASCII))
                || !credential.enabled || !credential.expiresAt.isAfter(Instant.now()))
            throw new ApiAccessFailure(401, "INVALID_INTEGRATION_KEY");
        if (!credential.permissions.contains(method + " " + path))
            throw new ApiAccessFailure(403, "INTEGRATION_PERMISSION_DENIED");
        return credential;
    }

    static String sha256Hex(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static boolean text(String value) { return value != null && !value.isBlank(); }
}
