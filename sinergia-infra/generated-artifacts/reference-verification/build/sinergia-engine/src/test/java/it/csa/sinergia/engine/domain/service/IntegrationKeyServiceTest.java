package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.infrastructure.persistence.entity.IntegrationKeyDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Archivio chiavi: segreto mai salvato, identità verificata all'emissione, regole concedibili solo
 * con uso API, revoca definitiva, rotazione che invalida il segreto precedente.
 */
class IntegrationKeyServiceTest {

    private static final String TENANT = "master";
    private static final Instant NOW = Instant.parse("2026-11-21T10:00:00Z");

    private final Map<ObjectId, IntegrationKeyDocument> store = new LinkedHashMap<>();
    private MongoDbOutputPort<UserSinergiaDocument> users;
    private MongoDbOutputPort<ProfileDocument> profiles;
    private RuleUseCase rules;
    private IntegrationKeyService service;
    private UserSinergiaDocument user;
    private ProfileDocument profile;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        MongoDbOutputPort<IntegrationKeyDocument> keys = mock(MongoDbOutputPort.class);
        users = mock(MongoDbOutputPort.class);
        profiles = mock(MongoDbOutputPort.class);
        rules = mock(RuleUseCase.class);
        when(keys.save(any(), eq(IntegrationKeyService.DATABASE), eq(IntegrationKeyService.COLLECTION))).thenAnswer(i -> {
            IntegrationKeyDocument doc = i.getArgument(0);
            if (doc.getId() == null) doc.setId(new ObjectId());
            store.put(doc.getId(), doc);
            return doc;
        });
        when(keys.findDocumentListByFieldEqualsTo(anyString(), any(), eq(IntegrationKeyService.DATABASE),
                eq(IntegrationKeyService.COLLECTION), eq(IntegrationKeyDocument.class))).thenAnswer(i -> {
            String field = i.getArgument(0);
            Object value = i.getArgument(1);
            return store.values().stream().filter(d -> Objects.equals(value,
                    "keyId".equals(field) ? d.getKeyId() : d.getTenantId())).toList();
        });
        when(keys.deleteById(any(), eq(IntegrationKeyService.DATABASE), eq(IntegrationKeyService.COLLECTION)))
                .thenAnswer(i -> store.remove(i.<ObjectId>getArgument(0)) != null);
        when(keys.findById(any(), eq(IntegrationKeyService.DATABASE), eq(IntegrationKeyService.COLLECTION),
                eq(IntegrationKeyDocument.class))).thenAnswer(i -> Optional.ofNullable(store.get(i.getArgument(0))));

        user = new UserSinergiaDocument();
        user.setId(new ObjectId());
        user.setKeycloakId("kc-svc");
        user.setUsername("svc");
        user.setEnabled(true);
        profile = new ProfileDocument();
        profile.setId(new ObjectId());
        profile.setUserId(user.getId());
        profile.setName("servizio");
        profile.setEnabled(true);
        when(users.findById(eq(user.getId()), eq(TENANT), eq("UserCollection"), eq(UserSinergiaDocument.class)))
                .thenReturn(Optional.of(user));
        when(profiles.findById(eq(profile.getId()), eq(TENANT), eq("ProfileCollection"), eq(ProfileDocument.class)))
                .thenReturn(Optional.of(profile));
        apiRule("CreaDocumento", Rule.ZoonRuleUsage.API);
        apiRule("LeggiDocumento", Rule.ZoonRuleUsage.API);
        apiRule("AzioneInterna", Rule.ZoonRuleUsage.ACTION);
        when(rules.findByName(eq("Inesistente"), eq(TENANT))).thenThrow(new ResourceNotFoundBusinessException("x", "y"));

        service = new IntegrationKeyService(keys, users, profiles, rules,
                Clock.fixed(NOW, ZoneOffset.UTC), new SecureRandom());
    }

    private void apiRule(String name, Rule.ZoonRuleUsage usage) {
        Rule rule = new Rule();
        rule.setName(name);
        rule.setUsage(usage);
        when(rules.findByName(name, TENANT)).thenReturn(rule);
    }

    private IntegrationKeyService.KeyRequest request(List<String> granted) {
        return new IntegrationKeyService.KeyRequest("Protocollo", user.getId().toHexString(),
                profile.getId().toHexString(), granted, NOW.plus(Duration.ofDays(90)));
    }

    private static String digest(String key) {
        return IntegrationKeyService.sha256(key.substring(key.indexOf('.') + 1));
    }

    @Test
    void ruleDelegationRequiresAnActiveKeyWithTheGrantAndMatchingIdentity() {
        IntegrationKeyService.IssuedKey issued = service.issue(TENANT, request(List.of("CreaDocumento")), "admin");
        String keyId = issued.view().keyId();
        String p = profile.getId().toHexString();

        assertDoesNotThrow(() -> service.authorizeRuleDelegation(keyId, TENANT, "svc", TENANT, "svc", p, "CreaDocumento"));

        assertDelegation(403, "RULE_NOT_GRANTED", keyId, TENANT, "svc", TENANT, "svc", p, "LeggiDocumento");
        assertDelegation(403, "IDENTITY_NOT_ALLOWED", keyId, TENANT, "svc", TENANT, "admin", p, "CreaDocumento");
        assertDelegation(403, "IDENTITY_NOT_ALLOWED", keyId, TENANT, "admin", TENANT, "svc", p, "CreaDocumento");
        assertDelegation(403, "IDENTITY_NOT_ALLOWED", keyId, TENANT, "svc", "altro", "svc", p, "CreaDocumento");
        assertDelegation(403, "IDENTITY_NOT_ALLOWED", keyId, TENANT, "svc", TENANT, "svc", "altro", "CreaDocumento");
        assertDelegation(403, "INTEGRATION_DELEGATION_REQUIRED", null, TENANT, "svc", TENANT, "svc", p, "CreaDocumento");
        assertDelegation(401, "INVALID_INTEGRATION_KEY", "kffffffffffffffffffff", TENANT, "svc", TENANT, "svc", p, "CreaDocumento");

        service.revoke(TENANT, issued.view().id(), "admin");
        assertDelegation(401, "INVALID_INTEGRATION_KEY", keyId, TENANT, "svc", TENANT, "svc", p, "CreaDocumento");
    }

    @Test
    void onlyARevokedNonImportedKeyCanBeDeleted() {
        IntegrationKeyService.IssuedKey issued = service.issue(TENANT, request(List.of("CreaDocumento")), "admin");
        String id = issued.view().id();

        IntakeRejectedException active = assertThrows(IntakeRejectedException.class, () -> service.delete(TENANT, id, "admin"));
        assertEquals(409, active.getStatus());
        assertEquals("KEY_NOT_REVOKED", active.getCode());
        assertEquals(1, store.size());

        assertThrows(IntakeRejectedException.class, () -> service.delete("altro", id, "admin"));
        assertEquals(1, store.size());

        service.revoke(TENANT, id, "admin");
        store.values().iterator().next().setImported(true);
        assertEquals("KEY_IMPORTED_NOT_DELETABLE",
                assertThrows(IntakeRejectedException.class, () -> service.delete(TENANT, id, "admin")).getCode());
        assertEquals(1, store.size());

        store.values().iterator().next().setImported(false);
        service.delete(TENANT, id, "admin");
        assertTrue(store.isEmpty());
        assertEquals("KEY_NOT_FOUND",
                assertThrows(IntakeRejectedException.class, () -> service.delete(TENANT, id, "admin")).getCode());
    }

    private void assertDelegation(int status, String code, String keyId, String tokenTenant, String tokenUser,
                                  String tenant, String user, String profileId, String rule) {
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class, () ->
                service.authorizeRuleDelegation(keyId, tokenTenant, tokenUser, tenant, user, profileId, rule));
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
    }

    @Test
    void issuedKeyAuthenticatesAndOnlyItsDigestIsStored() {
        IntegrationKeyService.IssuedKey issued = service.issue(TENANT, request(List.of("CreaDocumento")), "admin");

        assertTrue(issued.key().matches("[A-Za-z0-9_-]{1,64}\\.[A-Za-z0-9_-]{43}"));
        IntegrationKeyDocument stored = store.values().iterator().next();
        String secret = issued.key().substring(issued.key().indexOf('.') + 1);
        assertNotEquals(secret, stored.getSecretSha256());
        assertFalse(stored.toString().contains(secret));
        assertEquals("kc-svc", stored.getUserId());
        assertEquals(profile.getId().toHexString(), stored.getProfileId());

        IntegrationKeyService.Credential credential =
                service.authenticate(issued.view().keyId(), digest(issued.key())).orElseThrow();
        assertEquals(TENANT, credential.tenantId());
        assertEquals(List.of("CreaDocumento"), credential.rules());
        assertEquals("svc", credential.username());

        assertRejected(401, "INVALID_INTEGRATION_KEY",
                () -> service.authenticate(issued.view().keyId(), IntegrationKeyService.sha256("altro")));
        assertTrue(service.authenticate("ksconosciuta", IntegrationKeyService.sha256("x")).isEmpty());
    }

    @Test
    void viewsNeverExposeSecretOrDigest() {
        IntegrationKeyService.IssuedKey issued = service.issue(TENANT, request(List.of("CreaDocumento")), "admin");
        String stored = store.values().iterator().next().getSecretSha256();
        for (IntegrationKeyService.KeyView view : service.list(TENANT)) {
            assertFalse(view.toString().contains(stored));
            assertFalse(view.toString().contains(issued.key().substring(issued.key().indexOf('.') + 1)));
        }
        assertTrue(service.list("altroTenant").isEmpty());
    }

    @Test
    void onlyExistingApiRulesCanBeGranted() {
        assertRejected(409, "RULES_NOT_GRANTABLE",
                () -> service.issue(TENANT, request(List.of("CreaDocumento", "AzioneInterna")), "admin"));
        assertRejected(409, "RULES_NOT_GRANTABLE",
                () -> service.issue(TENANT, request(List.of("Inesistente")), "admin"));
        assertRejected(400, "RULES_REQUIRED", () -> service.issue(TENANT, request(List.of()), "admin"));
        assertTrue(store.isEmpty());
    }

    @Test
    void identityMustBeAnActiveProfileOwnedByAnActiveUser() {
        ProfileDocument foreign = new ProfileDocument();
        foreign.setId(new ObjectId());
        foreign.setUserId(new ObjectId());
        foreign.setEnabled(true);
        when(profiles.findById(eq(foreign.getId()), eq(TENANT), any(), any())).thenReturn(Optional.of(foreign));
        assertRejected(409, "PROFILE_NOT_OWNED", () -> service.issue(TENANT, new IntegrationKeyService.KeyRequest(
                "x", user.getId().toHexString(), foreign.getId().toHexString(), List.of("CreaDocumento"),
                NOW.plusSeconds(3600)), "admin"));

        user.setEnabled(false);
        assertRejected(409, "USER_DISABLED", () -> service.issue(TENANT, request(List.of("CreaDocumento")), "admin"));
        user.setEnabled(true);
        profile.setEnabled(false);
        assertRejected(409, "PROFILE_DISABLED", () -> service.issue(TENANT, request(List.of("CreaDocumento")), "admin"));
    }

    @Test
    void expiryMustBeInTheFutureAndBounded() {
        assertRejected(400, "EXPIRY_IN_PAST", () -> service.issue(TENANT, new IntegrationKeyService.KeyRequest("x",
                user.getId().toHexString(), profile.getId().toHexString(), List.of("CreaDocumento"), NOW), "admin"));
        assertRejected(400, "EXPIRY_TOO_FAR", () -> service.issue(TENANT, new IntegrationKeyService.KeyRequest("x",
                user.getId().toHexString(), profile.getId().toHexString(), List.of("CreaDocumento"),
                NOW.plus(Duration.ofDays(4000))), "admin"));
    }

    @Test
    void rotationInvalidatesThePreviousSecret() {
        IntegrationKeyService.IssuedKey first = service.issue(TENANT, request(List.of("CreaDocumento")), "admin");
        IntegrationKeyService.IssuedKey second = service.rotate(TENANT, first.view().id(), "admin");

        assertEquals(first.view().keyId(), second.view().keyId());
        assertNotEquals(first.key(), second.key());
        assertRejected(401, "INVALID_INTEGRATION_KEY",
                () -> service.authenticate(first.view().keyId(), digest(first.key())));
        assertTrue(service.authenticate(second.view().keyId(), digest(second.key())).isPresent());
    }

    @Test
    void revocationIsPermanent() {
        IntegrationKeyService.IssuedKey issued = service.issue(TENANT, request(List.of("CreaDocumento")), "admin");
        IntegrationKeyService.KeyView revoked = service.revoke(TENANT, issued.view().id(), "admin");

        assertTrue(revoked.revoked());
        assertFalse(revoked.enabled());
        assertRejected(401, "INVALID_INTEGRATION_KEY",
                () -> service.authenticate(issued.view().keyId(), digest(issued.key())));
        assertRejected(409, "KEY_REVOKED", () -> service.rotate(TENANT, issued.view().id(), "admin"));
        assertRejected(409, "KEY_REVOKED", () -> service.update(TENANT, issued.view().id(),
                request(List.of("CreaDocumento")), "admin"));
    }

    @Test
    void updateChangesGrantsButNotIdentity() {
        IntegrationKeyService.IssuedKey issued = service.issue(TENANT, request(List.of("CreaDocumento")), "admin");
        IntegrationKeyService.KeyView updated = service.update(TENANT, issued.view().id(),
                new IntegrationKeyService.KeyRequest("Nuovo nome", new ObjectId().toHexString(),
                        new ObjectId().toHexString(), List.of("LeggiDocumento"), NOW.plusSeconds(7200)), "admin");

        assertEquals("Nuovo nome", updated.name());
        assertEquals(List.of("LeggiDocumento"), updated.rules());
        assertEquals(profile.getId().toHexString(), updated.profileId());
        assertEquals("kc-svc", updated.userId());
    }

    @Test
    void otherTenantsCannotManageTheKey() {
        IntegrationKeyService.IssuedKey issued = service.issue(TENANT, request(List.of("CreaDocumento")), "admin");
        assertRejected(404, "KEY_NOT_FOUND", () -> service.revoke("altro", issued.view().id(), "admin"));
        assertRejected(404, "KEY_NOT_FOUND", () -> service.rotate("altro", issued.view().id(), "admin"));
    }

    @Test
    void expiredKeysDoNotAuthenticate() {
        IntegrationKeyService.IssuedKey issued = service.issue(TENANT, request(List.of("CreaDocumento")), "admin");
        store.values().iterator().next().setExpiresAt(Date.from(NOW.minusSeconds(1)));
        assertRejected(401, "INVALID_INTEGRATION_KEY",
                () -> service.authenticate(issued.view().keyId(), digest(issued.key())));
    }

    @Test
    void importCopiesDigestsOfTheCurrentTenantOnlyOnce() {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("id", "protocollo");
        entry.put("integrationId", "Protocollo");
        entry.put("secretSha256", IntegrationKeyService.sha256("segreto"));
        entry.put("tenantId", TENANT);
        entry.put("userId", "kc-svc");
        entry.put("username", "svc");
        entry.put("profileId", profile.getId().toHexString());
        entry.put("expiresAt", NOW.plusSeconds(3600).toString());
        entry.put("enabled", true);
        entry.put("permissions", List.of("POST /v1/api/users/profiles/items/search/"));
        Map<String, Object> other = new LinkedHashMap<>(entry);
        other.put("id", "altro");
        other.put("tenantId", "altroTenant");
        Map<String, Object> broken = new LinkedHashMap<>(entry);
        broken.put("id", "rotta");
        broken.put("permissions", List.of("GET /fuori"));

        Map<String, Object> first = service.importRegistry(TENANT, List.of(entry, other, broken), "admin");
        assertEquals(List.of("protocollo"), first.get("imported"));
        assertEquals(Map.of("altro", "OTHER_TENANT", "rotta", "INVALID_ENTRY"), first.get("skipped"));

        Map<String, Object> second = service.importRegistry(TENANT, List.of(entry), "admin");
        assertEquals(List.of(), second.get("imported"));
        assertEquals(Map.of("protocollo", "ALREADY_PRESENT"), second.get("skipped"));

        IntegrationKeyService.Credential credential =
                service.authenticate("protocollo", IntegrationKeyService.sha256("segreto")).orElseThrow();
        assertEquals(List.of(), credential.rules());
        assertEquals(List.of("POST /v1/api/users/profiles/items/search/"), credential.permissions());
    }

    private static void assertRejected(int status, String code, org.junit.jupiter.api.function.Executable action) {
        IntakeRejectedException ex = assertThrows(IntakeRejectedException.class, action);
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
    }
}
