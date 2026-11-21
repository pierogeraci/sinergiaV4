package it.csa.sinergia.clientapi;

import it.csa.sinergia.clientapi.engine.EngineIntakeClient;
import it.csa.sinergia.clientapi.security.CallerIdentity;
import it.csa.sinergia.clientapi.security.EngineIdentityService;
import it.csa.sinergia.clientapi.security.InternalTokenIssuer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contratto HTTP del confine: autenticazione per chiave, permessi per operazione, forma delle richieste. */
@SpringBootTest
@AutoConfigureMockMvc
class DocumentApiTest {

    private static final String SECRET = "A".repeat(43);
    private static final String CREATE_KEY = "createkey." + SECRET;
    private static final String READ_KEY = "readkey." + SECRET;
    private static final String FILE_KEY = "filekey." + SECRET;
    private static Path registry;

    /** In Tomcat il servlet path è l'intero percorso dopo il context path; MockMvc lo lascia vuoto. */
    private static final RequestPostProcessor SERVLET_PATH = request -> {
        request.setServletPath(request.getRequestURI());
        return request;
    };

    @Autowired MockMvc mvc;
    @MockBean EngineIdentityService identities;
    @MockBean InternalTokenIssuer issuer;
    @MockBean EngineIntakeClient engine;

    @DynamicPropertySource
    static void registry(DynamicPropertyRegistry properties) throws Exception {
        String digest = sha256(SECRET);
        registry = Files.createTempFile("client-api-registry", ".json");
        Files.writeString(registry, "[" +
                entry("createkey", digest, "\"POST /v1/documents/\"") + "," +
                entry("filekey", digest, "\"POST /v1/documents/file/\"") + "," +
                entry("readkey", digest, "\"GET /v1/documents/\",\"GET /v1/documents/file/\"") + "]");
        properties.add("client-api.integrations.registry-path", () -> registry.toString());
        properties.add("logging.file.name", () -> "");
    }

    @AfterAll
    static void cleanup() throws Exception {
        Files.deleteIfExists(registry);
    }

    @BeforeEach
    void identity() {
        when(issuer.issue(any())).thenReturn("token");
        when(identities.resolve(any(), anyString())).thenAnswer(i -> new CallerIdentity(
                "k", "master", "svc", "p1", "r1", "g1"));
        Map<String, Object> ok = new LinkedHashMap<>();
        ok.put("message", "CREATED");
        ok.put("data", Map.of("itemId", "x"));
        when(engine.createDocument(any(), anyMap())).thenReturn(ResponseEntity.status(201).body(ok));
        when(engine.attachFile(any(), anyString(), anyString(), any())).thenReturn(ResponseEntity.status(201).body(ok));
    }

    @Test
    void keyIsRequired() throws Exception {
        mvc.perform(post("/v1/documents/").with(SERVLET_PATH).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("INTEGRATION_KEY_REQUIRED"));
        verifyNoInteractions(engine);
    }

    @Test
    void wrongSecretIsRejected() throws Exception {
        mvc.perform(post("/v1/documents/").with(SERVLET_PATH).header("X-API-Key", "createkey." + "B".repeat(43))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bearerTogetherWithKeyIsAmbiguous() throws Exception {
        mvc.perform(post("/v1/documents/").with(SERVLET_PATH).header("X-API-Key", CREATE_KEY).header("Authorization", "Bearer x")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("AMBIGUOUS_CREDENTIALS"));
    }

    @Test
    void permissionsAreGrantedPerOperation() throws Exception {
        mvc.perform(post("/v1/documents/").with(SERVLET_PATH).header("X-API-Key", FILE_KEY)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id_documento\":\"1\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("INTEGRATION_PERMISSION_DENIED"));
        verifyNoInteractions(engine);
    }

    @Test
    void createForwardsTheJsonObject() throws Exception {
        mvc.perform(post("/v1/documents").with(SERVLET_PATH).header("X-API-Key", CREATE_KEY)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id_documento\":\"1\",\"altro\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("CREATED"));
        verify(engine).createDocument(any(), eq(Map.of("id_documento", "1", "altro", 2)));
    }

    @Test
    void createRejectsNonObjectsAndDuplicateKeys() throws Exception {
        mvc.perform(post("/v1/documents/").with(SERVLET_PATH).header("X-API-Key", CREATE_KEY)
                        .contentType(MediaType.APPLICATION_JSON).content("[1]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("JSON_OBJECT_REQUIRED"));
        mvc.perform(post("/v1/documents/").with(SERVLET_PATH).header("X-API-Key", CREATE_KEY)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id_documento\":\"1\",\"id_documento\":\"2\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("INVALID_JSON"));
        verifyNoInteractions(engine);
    }

    @Test
    void attachForwardsTheFile() throws Exception {
        byte[] content = "pdf".getBytes(StandardCharsets.UTF_8);
        mvc.perform(multipart("/v1/documents/file/").file(new MockMultipartFile("file", "a.pdf", "application/pdf", content))
                        .param("id_documento", " D-1 ").header("X-API-Key", FILE_KEY).with(SERVLET_PATH))
                .andExpect(status().isCreated());
        verify(engine).attachFile(any(), eq("D-1"), eq("a.pdf"), eq(content));
    }

    @Test
    void attachRequiresExactlyOneFileAndTheDocumentId() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[]{1});
        mvc.perform(multipart("/v1/documents/file/").file(file).header("X-API-Key", FILE_KEY).with(SERVLET_PATH))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("DOCUMENT_ID_REQUIRED"));
        mvc.perform(multipart("/v1/documents/file/").file(file).file(file).param("id_documento", "D-1")
                        .header("X-API-Key", FILE_KEY).with(SERVLET_PATH))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("SINGLE_FILE_REQUIRED"));
        mvc.perform(multipart("/v1/documents/file/").file(new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[0]))
                        .param("id_documento", "D-1").header("X-API-Key", FILE_KEY).with(SERVLET_PATH))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("EMPTY_FILE"));
        verifyNoInteractions(engine);
    }

    @Test
    void readForwardsTheTrimmedDocumentId() throws Exception {
        when(engine.readDocument(any(), anyString())).thenReturn(ResponseEntity.ok(Map.of("message", "DOCUMENT", "data", Map.of())));
        mvc.perform(get("/v1/documents/").param("id_documento", " D-1 ").header("X-API-Key", READ_KEY).with(SERVLET_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("DOCUMENT"));
        verify(engine).readDocument(any(), eq("D-1"));
    }

    @Test
    void downloadForwardsDocumentAndFileIds() throws Exception {
        doReturn(ResponseEntity.ok(new byte[]{1, 2})).when(engine).downloadFile(any(), anyString(), anyString());
        mvc.perform(get("/v1/documents/file/").param("id_documento", "D-1").param("id_file", " F-1 ")
                        .header("X-API-Key", READ_KEY).with(SERVLET_PATH))
                .andExpect(status().isOk());
        verify(engine).downloadFile(any(), eq("D-1"), eq("F-1"));
    }

    @Test
    void readOperationsNeedTheirOwnPermissionAndParameters() throws Exception {
        mvc.perform(get("/v1/documents/").param("id_documento", "D-1").header("X-API-Key", CREATE_KEY).with(SERVLET_PATH))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("INTEGRATION_PERMISSION_DENIED"));
        mvc.perform(get("/v1/documents/file/").param("id_documento", "D-1").header("X-API-Key", READ_KEY).with(SERVLET_PATH))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/v1/documents/").param("id_documento", " ").header("X-API-Key", READ_KEY).with(SERVLET_PATH))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("DOCUMENT_ID_REQUIRED"));
        verifyNoInteractions(engine);
    }

    private static String entry(String id, String digest, String permission) {
        return "{\"id\":\"" + id + "\",\"integrationId\":\"test\",\"secretSha256\":\"" + digest + "\","
                + "\"tenantId\":\"master\",\"userId\":\"u1\",\"username\":\"svc\",\"profileId\":\"p1\","
                + "\"expiresAt\":\"2999-01-01T00:00:00Z\",\"enabled\":true,\"permissions\":[" + permission + "]}";
    }

    private static String sha256(String value) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII)))
            hex.append(String.format("%02x", b & 255));
        return hex.toString();
    }
}
