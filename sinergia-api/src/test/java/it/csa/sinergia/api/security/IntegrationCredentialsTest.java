package it.csa.sinergia.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class IntegrationCredentialsTest {
    @TempDir Path directory;
    Path registry;
    IntegrationCredentials service;
    IntegrationCredentials.Credential entry;
    String secret = "A".repeat(43);
    String route = "/v1/api/hl7/postMessageHL7/";
    ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    @BeforeEach void setup() throws Exception {
        registry = directory.resolve("registry.json");
        service = new IntegrationCredentials(registry.toString());
        entry = new IntegrationCredentials.Credential();
        entry.id = "key1"; entry.integrationId = "laboratory"; entry.tenantId = "tenant";
        entry.userId = "user"; entry.username = "lab"; entry.profileId = "profile";
        entry.enabled = true; entry.expiresAt = Instant.now().plusSeconds(3600);
        entry.permissions = Set.of("POST " + route);
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.US_ASCII)))
            hex.append(String.format("%02x", b & 255));
        entry.secretSha256 = hex.toString();
        save(entry);
    }
    void save(IntegrationCredentials.Credential... entries) throws Exception {
        mapper.writeValue(registry.toFile(), entries);
    }
    IntegrationCredentials.Credential authenticate() { return service.authenticate("key1." + secret, "POST", route); }
    void failure(int status) { assertEquals(status, assertThrows(ApiAccessFailure.class, this::authenticate).getStatus()); }
    @Test void correctKeyReturnsBoundIdentity() {
        assertEquals("tenant", authenticate().tenantId);
        assertEquals("profile", authenticate().profileId);
    }
    @Test void wrongSecretAndUnknownIdDenied() {
        assertEquals(401, assertThrows(ApiAccessFailure.class,
                () -> service.authenticate("key1." + "B".repeat(43), "POST", route)).getStatus());
        assertEquals(401, assertThrows(ApiAccessFailure.class,
                () -> service.authenticate("missing." + secret, "POST", route)).getStatus());
    }
    @Test void exactMethodAndRouteOnly() {
        assertEquals(403, assertThrows(ApiAccessFailure.class,
                () -> service.authenticate("key1." + secret, "GET", route)).getStatus());
        assertEquals(403, assertThrows(ApiAccessFailure.class,
                () -> service.authenticate("key1." + secret, "POST", route + "extra")).getStatus());
    }
    @Test void revocationAndRotationApplyWithoutRestart() throws Exception {
        authenticate();
        entry.enabled = false; save(entry); failure(401);
        entry.enabled = true; entry.id = "key2"; save(entry); failure(401);
        assertEquals("key2", service.authenticate("key2." + secret, "POST", route).id);
    }
    @Test void expiredCredentialDenied() throws Exception {
        entry.expiresAt = Instant.now().minusSeconds(1); save(entry); failure(401);
    }
    @Test void missingCorruptOrDuplicateRegistryFailsClosed() throws Exception {
        Files.delete(registry); failure(503);
        Files.writeString(registry, "{broken"); failure(503);
        save(entry, entry); failure(503);
    }
    @Test void identitySwitchAndTokenIssuanceCannotBeGranted() throws Exception {
        entry.permissions = Set.of("POST /v1/api/authenticate/login/token/"); save(entry); failure(503);
    }
    @Test void missingBindingAndWildcardRejected() throws Exception {
        entry.profileId = ""; save(entry); failure(503);
        entry.profileId = "profile"; entry.permissions = Set.of("POST /v1/api/*"); save(entry); failure(503);
    }
    @Test void emptyConfigurationDoesNotAuthenticate() {
        assertEquals(401, assertThrows(ApiAccessFailure.class,
                () -> new IntegrationCredentials("").authenticate("key1." + secret, "POST", route)).getStatus());
    }

    // ---- engine store and API rules ----

    IntegrationCredentials.Credential engineCredential(Set<String> rules, Set<String> permissions) {
        IntegrationCredentials.Credential c = new IntegrationCredentials.Credential();
        c.id = "kengine"; c.integrationId = "Protocollo"; c.tenantId = "tenant"; c.userId = "user";
        c.username = "svc"; c.profileId = "profile"; c.enabled = true;
        c.expiresAt = Instant.now().plusSeconds(3600); c.rules = rules; c.permissions = permissions;
        return c;
    }

    @Test void engineStoreGrantsOnlyTheNamedRules() {
        EngineIntegrationKeys store = org.mockito.Mockito.mock(EngineIntegrationKeys.class);
        org.mockito.Mockito.when(store.find(org.mockito.ArgumentMatchers.eq("kengine"), org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.of(engineCredential(Set.of("CreaDocumento"), Set.of())));
        IntegrationCredentials withStore = new IntegrationCredentials(registry.toString(), store);
        String key = "kengine." + secret;

        assertEquals("profile", withStore.authenticate(key, "POST", "/v1/api/rules/CreaDocumento").profileId);
        assertEquals("profile", withStore.authenticate(key, "POST", "/v1/api/rules/CreaDocumento/").profileId);
        assertEquals("RULE_NOT_GRANTED", assertThrows(ApiAccessFailure.class,
                () -> withStore.authenticate(key, "POST", "/v1/api/rules/AltraRegola")).getMessage());
        assertEquals(403, assertThrows(ApiAccessFailure.class,
                () -> withStore.authenticate(key, "GET", "/v1/api/rules/CreaDocumento")).getStatus());
        assertEquals(403, assertThrows(ApiAccessFailure.class,
                () -> withStore.authenticate(key, "POST", "/v1/api/rules/Crea/Documento")).getStatus());
        assertEquals(403, assertThrows(ApiAccessFailure.class,
                () -> withStore.authenticate(key, "POST", route)).getStatus());
        org.mockito.Mockito.verify(store, org.mockito.Mockito.atLeastOnce())
                .find("kengine", IntegrationCredentials.sha256(secret));
    }

    @Test void fileRegistryIsOnlyAFallbackAndNeverGrantsRules() throws Exception {
        EngineIntegrationKeys store = org.mockito.Mockito.mock(EngineIntegrationKeys.class);
        org.mockito.Mockito.when(store.find(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.empty());
        entry.rules = Set.of("CreaDocumento"); save(entry);
        IntegrationCredentials withStore = new IntegrationCredentials(registry.toString(), store);
        assertEquals("tenant", withStore.authenticate("key1." + secret, "POST", route).tenantId);
        assertEquals("RULE_NOT_GRANTED", assertThrows(ApiAccessFailure.class,
                () -> withStore.authenticate("key1." + secret, "POST", "/v1/api/rules/CreaDocumento")).getMessage());
    }

    @Test void storeVerdictsAreFinal() {
        EngineIntegrationKeys store = org.mockito.Mockito.mock(EngineIntegrationKeys.class);
        IntegrationCredentials withStore = new IntegrationCredentials(registry.toString(), store);
        org.mockito.Mockito.when(store.find(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString()))
                .thenThrow(new ApiAccessFailure(401, "INVALID_INTEGRATION_KEY"));
        // The registry knows key1, but a revoked/rotated key in the store must not fall back.
        assertEquals(401, assertThrows(ApiAccessFailure.class,
                () -> withStore.authenticate("key1." + secret, "POST", route)).getStatus());
        org.mockito.Mockito.reset(store);
        org.mockito.Mockito.when(store.find(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString()))
                .thenThrow(new ApiAccessFailure(503, "INTEGRATION_REGISTRY_UNAVAILABLE"));
        assertEquals(503, assertThrows(ApiAccessFailure.class,
                () -> withStore.authenticate("key1." + secret, "POST", route)).getStatus());
    }

    @Test void genericRuleExecutionIsClosedToKeysEvenIfStillListed() throws Exception {
        String generic = "/v1/api/users/profiles/items/rules/";
        entry.permissions = Set.of("POST " + route, "POST " + generic); save(entry);
        assertEquals("tenant", authenticate().tenantId);
        assertEquals(403, assertThrows(ApiAccessFailure.class,
                () -> service.authenticate("key1." + secret, "POST", generic)).getStatus());
    }

    @Test void engineResponseMustBeComplete() {
        Map<String, Object> body = new HashMap<>(Map.of("keyId", "k1", "name", "n", "tenantId", "t", "userId", "u",
                "username", "s", "profileId", "p", "expiresAt", "2030-01-01T00:00:00Z",
                "rules", List.of("A"), "permissions", List.of()));
        assertEquals(Set.of("A"), EngineIntegrationKeys.toCredential("k1", "d", body).rules);
        assertEquals(503, assertThrows(ApiAccessFailure.class,
                () -> EngineIntegrationKeys.toCredential("k2", "d", body)).getStatus());
        body.put("profileId", "");
        assertEquals(503, assertThrows(ApiAccessFailure.class,
                () -> EngineIntegrationKeys.toCredential("k1", "d", body)).getStatus());
    }
}
