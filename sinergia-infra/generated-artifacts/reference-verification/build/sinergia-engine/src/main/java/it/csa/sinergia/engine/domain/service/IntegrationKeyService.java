package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.infrastructure.persistence.entity.IntegrationKeyDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Archivio delle chiavi di integrazione di sinergia-api.
 *
 * <ul>
 *   <li>La chiave ha la forma {@code idChiave.segreto}; il segreto (256 bit casuali) è restituito una
 *   sola volta, all'emissione o alla rotazione, e non viene salvato: si conserva solo l'impronta.</li>
 *   <li>Utente e profilo sono verificati all'emissione (esistenti, attivi, profilo dell'utente) e
 *   non cambiano più; sinergia-api li riverifica a ogni chiamata.</li>
 *   <li>Le regole concesse devono esistere con uso API nel tenant.</li>
 *   <li>La revoca è definitiva.</li>
 * </ul>
 */
@Slf4j
public class IntegrationKeyService {

    public static final String DATABASE = "SinergiaEngine";
    public static final String COLLECTION = "IntegrationKeyDocument";
    private static final String USER_COLLECTION = "UserCollection";
    private static final String PROFILE_COLLECTION = "ProfileCollection";

    static final Pattern KEY_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern SHA256 = Pattern.compile("[a-f0-9]{64}");
    private static final Pattern PERMISSION = Pattern.compile("(GET|POST|PUT|DELETE) /v1/api/[A-Za-z0-9/_-]+");
    private static final Duration MAX_VALIDITY = Duration.ofDays(5 * 366);
    private static final int MAX_NAME = 100;
    private static final int MAX_RULES = 200;

    private final MongoDbOutputPort<IntegrationKeyDocument> keys;
    private final MongoDbOutputPort<UserSinergiaDocument> users;
    private final MongoDbOutputPort<ProfileDocument> profiles;
    private final RuleUseCase rules;
    private final Clock clock;
    private final SecureRandom random;

    public IntegrationKeyService(MongoDbOutputPort<IntegrationKeyDocument> keys,
                                 MongoDbOutputPort<UserSinergiaDocument> users,
                                 MongoDbOutputPort<ProfileDocument> profiles,
                                 RuleUseCase rules, Clock clock, SecureRandom random) {
        this.keys = keys;
        this.users = users;
        this.profiles = profiles;
        this.rules = rules;
        this.clock = clock;
        this.random = random;
    }

    /** Dati modificabili dall'Admin. {@code userId}/{@code profileId} valgono solo all'emissione. */
    public record KeyRequest(String name, String userId, String profileId, List<String> rules, Instant expiresAt) {}

    /** Vista di una chiave: mai segreto né impronta. */
    public record KeyView(String id, String keyId, String name, String userId, String username, String profileId,
                          String profileName, List<String> rules, List<String> permissions, boolean enabled,
                          boolean revoked, boolean expired, boolean imported, String expiresAt,
                          String creationDate, String creationUser, String modificationDate,
                          String modificationUser, String rotatedAt, String rotatedBy, String revokedAt,
                          String revokedBy) {}

    /** Chiave appena emessa o ruotata: {@code key} è in chiaro e non sarà più disponibile. */
    public record IssuedKey(KeyView view, String key) {}

    /** Identità e concessioni di una chiave valida, per sinergia-api. */
    public record Credential(String keyId, String name, String tenantId, String userId, String username,
                             String profileId, List<String> rules, List<String> permissions, String expiresAt) {}

    // ------------------------------------------------------------------------------------------
    // Amministrazione
    // ------------------------------------------------------------------------------------------

    public List<KeyView> list(String tenantId) {
        requireTenant(tenantId);
        return keys.findDocumentListByFieldEqualsTo("tenantId", tenantId, DATABASE, COLLECTION,
                        IntegrationKeyDocument.class).stream()
                .sorted(Comparator.comparing((IntegrationKeyDocument k) -> k.getCreationDate() == null
                        ? new Date(0) : k.getCreationDate()).reversed())
                .map(this::view).toList();
    }

    /** Regole che si possono concedere: solo quelle con uso API, in ordine di nome. */
    public List<Map<String, String>> grantableRules(String tenantId) {
        requireTenant(tenantId);
        return rules.findAll(tenantId).stream()
                .filter(r -> r.getUsage() == Rule.ZoonRuleUsage.API && r.getName() != null)
                .sorted(Comparator.comparing(Rule::getName))
                .map(r -> {
                    Map<String, String> row = new LinkedHashMap<>();
                    row.put("name", r.getName());
                    row.put("description", r.getDescription() == null ? "" : r.getDescription());
                    return row;
                }).toList();
    }

    public IssuedKey issue(String tenantId, KeyRequest request, String actor) {
        requireTenant(tenantId);
        if (request == null) throw new IntakeRejectedException(400, "KEY_REQUEST_REQUIRED");
        String name = validName(request.name());
        Instant expiresAt = validExpiry(request.expiresAt());
        List<String> granted = validRules(tenantId, request.rules(), false);

        UserSinergiaDocument user = activeUser(tenantId, request.userId());
        ProfileDocument profile = activeProfile(tenantId, request.profileId());
        if (!user.getId().equals(profile.getUserId())) throw new IntakeRejectedException(409, "PROFILE_NOT_OWNED");

        String keyId = newKeyId();
        String secret = newSecret();
        Date now = Date.from(clock.instant());
        IntegrationKeyDocument doc = new IntegrationKeyDocument();
        doc.setTenantId(tenantId);
        doc.setKeyId(keyId);
        doc.setName(name);
        doc.setUserDocumentId(user.getId().toHexString());
        doc.setUserId(user.getKeycloakId());
        doc.setUsername(user.getUsername());
        doc.setProfileId(profile.getId().toHexString());
        doc.setProfileName(profile.getLabel() != null && !profile.getLabel().isBlank() ? profile.getLabel()
                : profile.getName());
        doc.setRules(new ArrayList<>(granted));
        doc.setPermissions(new ArrayList<>());
        doc.setSecretSha256(sha256(secret));
        doc.setEnabled(true);
        doc.setImported(false);
        doc.setExpiresAt(Date.from(expiresAt));
        doc.setCreationDate(now);
        doc.setCreationUser(actor);
        doc.setModificationDate(now);
        doc.setModificationUser(actor);
        IntegrationKeyDocument saved = keys.save(doc, DATABASE, COLLECTION);
        log.info("Chiave di integrazione emessa: {} (tenant {}, profilo {}, regole {})", keyId, tenantId,
                doc.getProfileId(), granted);
        return new IssuedKey(view(saved), keyId + "." + secret);
    }

    /** Aggiorna nome, regole concesse e scadenza. Identità e segreto restano invariati. */
    public KeyView update(String tenantId, String id, KeyRequest request, String actor) {
        IntegrationKeyDocument doc = owned(tenantId, id);
        requireNotRevoked(doc);
        if (request == null) throw new IntakeRejectedException(400, "KEY_REQUEST_REQUIRED");
        doc.setName(validName(request.name()));
        // Le chiavi importate possono restare con i soli permessi di percorso storici.
        doc.setRules(new ArrayList<>(validRules(tenantId, request.rules(), !nonNull(doc.getPermissions()).isEmpty())));
        doc.setExpiresAt(Date.from(validExpiry(request.expiresAt())));
        touch(doc, actor);
        keys.save(doc, DATABASE, COLLECTION);
        return view(doc);
    }

    /** Nuovo segreto per la stessa chiave: il precedente smette subito di funzionare. */
    public IssuedKey rotate(String tenantId, String id, String actor) {
        IntegrationKeyDocument doc = owned(tenantId, id);
        requireNotRevoked(doc);
        String secret = newSecret();
        doc.setSecretSha256(sha256(secret));
        doc.setRotatedAt(Date.from(clock.instant()));
        doc.setRotatedBy(actor);
        touch(doc, actor);
        keys.save(doc, DATABASE, COLLECTION);
        log.info("Chiave di integrazione ruotata: {} (tenant {})", doc.getKeyId(), tenantId);
        return new IssuedKey(view(doc), doc.getKeyId() + "." + secret);
    }

    /** Revoca definitiva. */
    public KeyView revoke(String tenantId, String id, String actor) {
        IntegrationKeyDocument doc = owned(tenantId, id);
        if (doc.getRevokedAt() == null) {
            doc.setEnabled(false);
            doc.setRevokedAt(Date.from(clock.instant()));
            doc.setRevokedBy(actor);
            touch(doc, actor);
            keys.save(doc, DATABASE, COLLECTION);
            log.info("Chiave di integrazione revocata: {} (tenant {})", doc.getKeyId(), tenantId);
        }
        return view(doc);
    }

    /**
     * Elimina definitivamente una chiave già revocata. Una chiave attiva va prima revocata (409).
     * Una chiave importata dal registro file non si elimina (409): senza il record revocato,
     * sinergia-api tornerebbe a consultare la voce del registro file e la chiave tornerebbe valida.
     */
    public void delete(String tenantId, String id, String actor) {
        IntegrationKeyDocument doc = owned(tenantId, id);
        if (doc.getRevokedAt() == null) throw new IntakeRejectedException(409, "KEY_NOT_REVOKED");
        if (Boolean.TRUE.equals(doc.getImported())) throw new IntakeRejectedException(409, "KEY_IMPORTED_NOT_DELETABLE");
        if (!keys.deleteById(doc.getId(), DATABASE, COLLECTION)) throw new IntakeRejectedException(404, "KEY_NOT_FOUND");
        log.info("Chiave di integrazione eliminata: {} (tenant {}, da {})", doc.getKeyId(), tenantId, actor);
    }

    /**
     * Import una tantum del registro file di sinergia-api (formato di {@code integration-keys.py}).
     * Si importano solo le voci del tenant corrente non ancora presenti; impronta, identità,
     * permessi e scadenza sono copiati senza conoscere i segreti, che restano quelli già distribuiti.
     */
    public Map<String, Object> importRegistry(String tenantId, List<Map<String, Object>> entries, String actor) {
        requireTenant(tenantId);
        if (entries == null) throw new IntakeRejectedException(400, "REGISTRY_REQUIRED");
        List<String> imported = new ArrayList<>();
        Map<String, String> skipped = new LinkedHashMap<>();
        int index = 0;
        for (Map<String, Object> entry : entries) {
            String label = "#" + index++;
            if (entry == null) { skipped.put(label, "INVALID_ENTRY"); continue; }
            String keyId = text(entry.get("id"));
            if (keyId != null) label = keyId;
            String secretSha256 = text(entry.get("secretSha256"));
            String entryTenant = text(entry.get("tenantId"));
            String userId = text(entry.get("userId"));
            String username = text(entry.get("username"));
            String profileId = text(entry.get("profileId"));
            Instant expiresAt = instant(entry.get("expiresAt"));
            List<String> permissions = new ArrayList<>();
            boolean validPermissions = entry.get("permissions") instanceof Collection<?> raw && !raw.isEmpty();
            if (validPermissions) {
                for (Object p : (Collection<?>) entry.get("permissions")) {
                    if (!(p instanceof String s) || !PERMISSION.matcher(s).matches()) { validPermissions = false; break; }
                    permissions.add(s);
                }
            }
            if (keyId == null || !KEY_ID.matcher(keyId).matches() || secretSha256 == null
                    || !SHA256.matcher(secretSha256).matches() || userId == null || username == null
                    || profileId == null || expiresAt == null || !validPermissions) {
                skipped.put(label, "INVALID_ENTRY");
                continue;
            }
            if (!tenantId.equals(entryTenant)) { skipped.put(label, "OTHER_TENANT"); continue; }
            if (findByKeyId(keyId).isPresent()) { skipped.put(label, "ALREADY_PRESENT"); continue; }
            Date now = Date.from(clock.instant());
            IntegrationKeyDocument doc = new IntegrationKeyDocument();
            doc.setTenantId(tenantId);
            doc.setKeyId(keyId);
            doc.setName(Optional.ofNullable(text(entry.get("integrationId"))).orElse(keyId));
            doc.setUserId(userId);
            doc.setUsername(username);
            doc.setProfileId(profileId);
            doc.setRules(new ArrayList<>());
            doc.setPermissions(permissions);
            doc.setSecretSha256(secretSha256);
            doc.setEnabled(Boolean.TRUE.equals(entry.get("enabled")));
            doc.setImported(true);
            doc.setExpiresAt(Date.from(expiresAt));
            doc.setCreationDate(now);
            doc.setCreationUser(actor);
            doc.setModificationDate(now);
            doc.setModificationUser(actor);
            keys.save(doc, DATABASE, COLLECTION);
            imported.add(keyId);
        }
        log.info("Import registro chiavi (tenant {}): importate {}, scartate {}", tenantId, imported, skipped);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("imported", imported);
        result.put("skipped", skipped);
        return result;
    }

    // ------------------------------------------------------------------------------------------
    // Autenticazione (sinergia-api)
    // ------------------------------------------------------------------------------------------

    /**
     * Credenziale per {@code keyId} se l'impronta coincide e la chiave è attiva e non scaduta.
     * {@link Optional#empty()} se la chiave non esiste (sinergia-api può consultare il registro di
     * emergenza); eccezione 401 se esiste ma non è utilizzabile.
     */
    public Optional<Credential> authenticate(String keyId, String secretSha256) {
        if (keyId == null || !KEY_ID.matcher(keyId).matches() || secretSha256 == null
                || !SHA256.matcher(secretSha256).matches()) {
            throw new IntakeRejectedException(401, "INVALID_INTEGRATION_KEY");
        }
        Optional<IntegrationKeyDocument> found = findByKeyId(keyId);
        if (found.isEmpty()) return Optional.empty();
        IntegrationKeyDocument doc = found.get();
        boolean digestMatches = doc.getSecretSha256() != null && MessageDigest.isEqual(
                secretSha256.getBytes(StandardCharsets.US_ASCII),
                doc.getSecretSha256().getBytes(StandardCharsets.US_ASCII));
        if (!digestMatches || !Boolean.TRUE.equals(doc.getEnabled()) || doc.getRevokedAt() != null
                || doc.getExpiresAt() == null || !doc.getExpiresAt().toInstant().isAfter(clock.instant())
                || isBlank(doc.getTenantId()) || isBlank(doc.getUserId()) || isBlank(doc.getUsername())
                || isBlank(doc.getProfileId())) {
            throw new IntakeRejectedException(401, "INVALID_INTEGRATION_KEY");
        }
        return Optional.of(new Credential(doc.getKeyId(), doc.getName(), doc.getTenantId(), doc.getUserId(),
                doc.getUsername(), doc.getProfileId(), List.copyOf(nonNull(doc.getRules())),
                List.copyOf(nonNull(doc.getPermissions())), iso(doc.getExpiresAt())));
    }

    /**
     * Verifica la delega con cui sinergia-api chiede l'esecuzione di una regola API: la chiave
     * indicata nel token deve esistere, essere attiva, avere concessa {@code ruleName} e appartenere
     * a tenant, utente e profilo indicati sia nel token sia negli header della richiesta.
     * Fail-closed: qualunque discordanza nega l'esecuzione.
     */
    public void authorizeRuleDelegation(String keyId, String tokenTenant, String tokenUsername,
                                        String headerTenant, String headerUsername, String headerProfile,
                                        String ruleName) {
        if (keyId == null || !KEY_ID.matcher(keyId).matches()) {
            throw new IntakeRejectedException(403, "INTEGRATION_DELEGATION_REQUIRED");
        }
        IntegrationKeyDocument doc = findByKeyId(keyId)
                .orElseThrow(() -> new IntakeRejectedException(401, "INVALID_INTEGRATION_KEY"));
        if (!Boolean.TRUE.equals(doc.getEnabled()) || doc.getRevokedAt() != null || doc.getExpiresAt() == null
                || !doc.getExpiresAt().toInstant().isAfter(clock.instant())) {
            throw new IntakeRejectedException(401, "INVALID_INTEGRATION_KEY");
        }
        if (isBlank(doc.getTenantId()) || isBlank(doc.getUsername()) || isBlank(doc.getProfileId())
                || !doc.getTenantId().equals(tokenTenant) || !doc.getTenantId().equals(headerTenant)
                || !doc.getUsername().equals(tokenUsername) || !doc.getUsername().equals(headerUsername)
                || !doc.getProfileId().equals(headerProfile)) {
            throw new IntakeRejectedException(403, "IDENTITY_NOT_ALLOWED");
        }
        if (ruleName == null || !nonNull(doc.getRules()).contains(ruleName)) {
            throw new IntakeRejectedException(403, "RULE_NOT_GRANTED");
        }
    }

    // ------------------------------------------------------------------------------------------

    private Optional<IntegrationKeyDocument> findByKeyId(String keyId) {
        List<IntegrationKeyDocument> found = keys.findDocumentListByFieldEqualsTo("keyId", keyId, DATABASE,
                COLLECTION, IntegrationKeyDocument.class);
        if (found.size() > 1) {
            // Mai scegliere fra due chiavi omonime: archivio incoerente, nessuna delle due vale.
            log.error("Chiave di integrazione duplicata nell'archivio: {}", keyId);
            throw new IntakeRejectedException(401, "INVALID_INTEGRATION_KEY");
        }
        return found.stream().findFirst();
    }

    private IntegrationKeyDocument owned(String tenantId, String id) {
        requireTenant(tenantId);
        if (id == null || !ObjectId.isValid(id)) throw new IntakeRejectedException(404, "KEY_NOT_FOUND");
        return keys.findById(new ObjectId(id), DATABASE, COLLECTION, IntegrationKeyDocument.class)
                .filter(k -> tenantId.equals(k.getTenantId()))
                .orElseThrow(() -> new IntakeRejectedException(404, "KEY_NOT_FOUND"));
    }

    private static void requireNotRevoked(IntegrationKeyDocument doc) {
        if (doc.getRevokedAt() != null) throw new IntakeRejectedException(409, "KEY_REVOKED");
    }

    private void touch(IntegrationKeyDocument doc, String actor) {
        doc.setModificationDate(Date.from(clock.instant()));
        doc.setModificationUser(actor);
    }

    private UserSinergiaDocument activeUser(String tenantId, String id) {
        if (id == null || !ObjectId.isValid(id)) throw new IntakeRejectedException(400, "USER_REQUIRED");
        UserSinergiaDocument user = users.findById(new ObjectId(id), tenantId, USER_COLLECTION,
                UserSinergiaDocument.class).orElseThrow(() -> new IntakeRejectedException(404, "USER_NOT_FOUND"));
        if (!Boolean.TRUE.equals(user.getEnabled())) throw new IntakeRejectedException(409, "USER_DISABLED");
        if (isBlank(user.getKeycloakId()) || isBlank(user.getUsername())) {
            throw new IntakeRejectedException(409, "USER_IDENTITY_INCOMPLETE");
        }
        return user;
    }

    private ProfileDocument activeProfile(String tenantId, String id) {
        if (id == null || !ObjectId.isValid(id)) throw new IntakeRejectedException(400, "PROFILE_REQUIRED");
        ProfileDocument profile = profiles.findById(new ObjectId(id), tenantId, PROFILE_COLLECTION,
                ProfileDocument.class).orElseThrow(() -> new IntakeRejectedException(404, "PROFILE_NOT_FOUND"));
        if (!Boolean.TRUE.equals(profile.getEnabled())) throw new IntakeRejectedException(409, "PROFILE_DISABLED");
        return profile;
    }

    private List<String> validRules(String tenantId, List<String> requested, boolean allowEmpty) {
        if (requested == null || requested.isEmpty()) {
            if (allowEmpty) return List.of();
            throw new IntakeRejectedException(400, "RULES_REQUIRED");
        }
        if (requested.size() > MAX_RULES) throw new IntakeRejectedException(400, "TOO_MANY_RULES");
        LinkedHashSet<String> names = new LinkedHashSet<>();
        List<String> invalid = new ArrayList<>();
        for (String name : requested) {
            if (isBlank(name)) { invalid.add(String.valueOf(name)); continue; }
            Rule rule;
            try {
                rule = rules.findByName(name, tenantId);
            } catch (ResourceNotFoundBusinessException e) {
                rule = null;
            }
            if (rule == null || rule.getUsage() != Rule.ZoonRuleUsage.API) invalid.add(name);
            else names.add(name);
        }
        if (!invalid.isEmpty()) throw new IntakeRejectedException(409, "RULES_NOT_GRANTABLE", Map.of("rules", invalid));
        return List.copyOf(names);
    }

    private static String validName(String name) {
        if (isBlank(name)) throw new IntakeRejectedException(400, "NAME_REQUIRED");
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME || trimmed.chars().anyMatch(Character::isISOControl)) {
            throw new IntakeRejectedException(400, "NAME_INVALID");
        }
        return trimmed;
    }

    private Instant validExpiry(Instant expiresAt) {
        if (expiresAt == null) throw new IntakeRejectedException(400, "EXPIRY_REQUIRED");
        Instant now = clock.instant();
        if (!expiresAt.isAfter(now)) throw new IntakeRejectedException(400, "EXPIRY_IN_PAST");
        if (expiresAt.isAfter(now.plus(MAX_VALIDITY))) throw new IntakeRejectedException(400, "EXPIRY_TOO_FAR");
        return expiresAt;
    }

    private String newKeyId() {
        for (int attempt = 0; attempt < 5; attempt++) {
            byte[] bytes = new byte[10];
            random.nextBytes(bytes);
            String candidate = "k" + HexFormat.of().formatHex(bytes);
            if (findByKeyId(candidate).isEmpty()) return candidate;
        }
        throw new IntakeRejectedException(500, "KEY_ID_UNAVAILABLE");
    }

    private String newSecret() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256(String secret) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private KeyView view(IntegrationKeyDocument d) {
        Instant expires = d.getExpiresAt() == null ? null : d.getExpiresAt().toInstant();
        boolean revoked = d.getRevokedAt() != null;
        return new KeyView(d.getId() == null ? null : d.getId().toHexString(), d.getKeyId(), d.getName(),
                d.getUserId(), d.getUsername(), d.getProfileId(), d.getProfileName(),
                List.copyOf(nonNull(d.getRules())), List.copyOf(nonNull(d.getPermissions())),
                Boolean.TRUE.equals(d.getEnabled()) && !revoked, revoked,
                expires == null || !expires.isAfter(clock.instant()), Boolean.TRUE.equals(d.getImported()), iso(d.getExpiresAt()),
                iso(d.getCreationDate()), d.getCreationUser(), iso(d.getModificationDate()),
                d.getModificationUser(), iso(d.getRotatedAt()), d.getRotatedBy(), iso(d.getRevokedAt()),
                d.getRevokedBy());
    }

    /** Date in ISO-8601 UTC: formato stabile per l'Admin, indipendente dalla configurazione Jackson. */
    private static String iso(Date date) { return date == null ? null : date.toInstant().toString(); }

    private static <T> List<T> nonNull(List<T> list) { return list == null ? List.of() : list; }

    private static void requireTenant(String tenantId) {
        if (isBlank(tenantId)) throw new IntakeRejectedException(403, "TENANT_REQUIRED");
    }

    private static boolean isBlank(String value) { return value == null || value.isBlank(); }

    private static String text(Object value) {
        return value instanceof String s && !s.isBlank() ? s : null;
    }

    private static Instant instant(Object value) {
        if (!(value instanceof String s)) return null;
        try { return Instant.parse(s); } catch (Exception e) { return null; }
    }
}
