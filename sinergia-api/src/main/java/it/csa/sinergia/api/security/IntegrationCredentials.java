package it.csa.sinergia.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Integration keys. The engine store (managed from the Admin screen) is authoritative; the
 * operator-owned file registry is consulted only for key ids the store does not know (emergency
 * fallback). Both are read for every request: no stale cache after revocation or rotation.
 * Secrets are random 256-bit values; only their SHA-256 digest is persisted anywhere.
 *
 * <p>Two grant kinds: exact legacy routes ({@code "METHOD /v1/api/..."}) and API rules, invoked
 * as {@code POST /v1/api/rules/{name}} only when the rule name is granted to the key.</p>
 */
@Service
public class IntegrationCredentials {
    /** Rule endpoint path; the name follows the engine's rule-name syntax. */
    public static final Pattern RULE_PATH = Pattern.compile("/v1/api/rules/([A-Za-z_$][A-Za-z0-9_$]{0,127})/?");

    private final Path registry;
    private final EngineIntegrationKeys store;
    private final ObjectMapper mapper = new ObjectMapper();

    /** File registry only (tests and tools). */
    public IntegrationCredentials(String path) {
        this(path, null);
    }

    @Autowired
    public IntegrationCredentials(@Value("${api.integrations.registry-path:}") String path,
                                  EngineIntegrationKeys store) {
        registry = path == null || path.isBlank() ? null : Path.of(path);
        this.store = store;
        mapper.findAndRegisterModules();
    }

    public static class Credential {
        public String id, integrationId, secretSha256, tenantId, userId, username, profileId;
        public Instant expiresAt;
        public boolean enabled;
        // Exact "METHOD /v1/api/..." entries. No globs, no implicit read/write grants.
        public Set<String> permissions;
        // Names of API rules this key may execute. Not accepted from the file registry.
        public Set<String> rules = Set.of();
    }

    /** Rule name addressed by {@code path}, or null if the path is not the rule endpoint. */
    public static String ruleName(String path) {
        if (path == null) return null;
        Matcher matcher = RULE_PATH.matcher(path);
        return matcher.matches() ? matcher.group(1) : null;
    }

    public Credential authenticate(String key, String method, String path) {
        if (key == null || !key.matches("[A-Za-z0-9_-]{1,64}\\.[A-Za-z0-9_-]{43}"))
            throw new ApiAccessFailure(401, "INVALID_INTEGRATION_KEY");
        String[] parts = key.split("\\.", 2);
        String digest = sha256(parts[1]);

        Credential credential = null;
        if (store != null) credential = store.find(parts[0], digest).orElse(null);
        if (credential == null) credential = fromRegistry(parts[0], digest);

        if (path != null && path.startsWith("/v1/api/rules")) {
            String rule = ruleName(path);
            if (!"POST".equals(method) || rule == null)
                throw new ApiAccessFailure(403, "INTEGRATION_PERMISSION_DENIED");
            if (credential.rules == null || !credential.rules.contains(rule))
                throw new ApiAccessFailure(403, "RULE_NOT_GRANTED");
            return credential;
        }
        String permission = method + " " + path;
        if (credential.permissions == null || !credential.permissions.contains(permission)
                || !allowedPermission(permission))
            throw new ApiAccessFailure(403, "INTEGRATION_PERMISSION_DENIED");
        return credential;
    }

    private Credential fromRegistry(String id, String digest) {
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
                        || entry.permissions.stream().anyMatch(p -> !wellFormedPermission(p)))
                    throw new IllegalArgumentException();
            }
        } catch (Exception ex) {
            throw new ApiAccessFailure(503, "INTEGRATION_REGISTRY_UNAVAILABLE");
        }
        Credential credential = entries.stream().filter(e -> e.id.equals(id)).findFirst().orElse(null);
        if (credential == null || !MessageDigest.isEqual(digest.getBytes(StandardCharsets.US_ASCII),
                credential.secretSha256.getBytes(StandardCharsets.US_ASCII))
                || !credential.enabled || !credential.expiresAt.isAfter(Instant.now()))
            throw new ApiAccessFailure(401, "INVALID_INTEGRATION_KEY");
        // Rule grants come only from the Admin-managed store.
        credential.rules = Set.of();
        return credential;
    }

    static String sha256(String secret) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.US_ASCII));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    /** Registry syntax: an entry outside this set makes the whole file registry unusable. */
    static boolean wellFormedPermission(String value) {
        if (value == null || !value.matches("(GET|POST|PUT|DELETE) /v1/api/[A-Za-z0-9/_-]+")) return false;
        String path = value.substring(value.indexOf(' ') + 1);
        // Never allow key holders to obtain reusable tokens or change their bound identity.
        return path.startsWith("/v1/api/users/profiles/items/")
                || value.equals("POST /v1/api/hl7/postMessageHL7/");
    }

    /**
     * Grants honoured at request time. Generic rule execution runs any rule with the caller's
     * identity, so it is closed to keys even if an older registry still lists it: external
     * systems use only the dedicated endpoint for rules with usage API.
     */
    static boolean allowedPermission(String value) {
        return wellFormedPermission(value)
                && !value.substring(value.indexOf(' ') + 1).startsWith("/v1/api/users/profiles/items/rules");
    }

    private static boolean text(String value) { return value != null && !value.isBlank(); }
}
