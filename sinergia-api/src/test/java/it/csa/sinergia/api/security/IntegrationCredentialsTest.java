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
}