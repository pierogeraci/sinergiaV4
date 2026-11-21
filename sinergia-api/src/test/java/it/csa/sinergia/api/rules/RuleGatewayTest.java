package it.csa.sinergia.api.rules;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import it.csa.sinergia.api.config.ApiLimits;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.ByteArrayInputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Inoltro all'engine: identità canonica negli header, file in streaming con i parametri
 * nell'header, risposta riscritta secondo il contratto della regola e nient'altro.
 */
class RuleGatewayTest {

    static HttpServer engine;
    static final AtomicReference<Map<String, String>> seen = new AtomicReference<>();
    static final AtomicReference<byte[]> seenBody = new AtomicReference<>();
    static volatile int status;
    static volatile String contentType;
    static volatile Map<String, String> extraHeaders = Map.of();
    static volatile byte[] reply;

    final Map<String, String> identity = new LinkedHashMap<>(Map.of("x-tenant-id", "master", "x-username", "svc",
            "x-profile-id", "p1", "x-role-id", "r1", "x-group-id", "g1"));
    RuleGateway gateway;

    @BeforeAll static void start() throws Exception {
        engine = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        engine.createContext("/", exchange -> {
            Map<String, String> request = new LinkedHashMap<>();
            request.put("uri", exchange.getRequestURI().toString());
            exchange.getRequestHeaders().forEach((k, v) -> request.put(k.toLowerCase(Locale.ROOT), v.get(0)));
            seen.set(request);
            seenBody.set(exchange.getRequestBody().readAllBytes());
            exchange.getResponseHeaders().set("Content-Type", contentType);
            extraHeaders.forEach((k, v) -> exchange.getResponseHeaders().set(k, v));
            exchange.sendResponseHeaders(status, reply.length);
            try { exchange.getResponseBody().write(reply); } finally { exchange.close(); }
        });
        engine.start();
    }

    @AfterAll static void stop() { engine.stop(0); }

    @BeforeEach void setup() {
        ApiLimits limits = new ApiLimits();
        limits.setRuleReadTimeoutMs(5000);
        gateway = new RuleGateway(limits, "http://127.0.0.1:" + engine.getAddress().getPort(), 2000);
        extraHeaders = Map.of();
    }

    void engineReplies(int code, String type, String body) {
        status = code; contentType = type; reply = body.getBytes(StandardCharsets.UTF_8);
    }

    @Test void jsonCallCarriesCanonicalIdentityAndRelaysTheRuleOutcome() throws Exception {
        engineReplies(201, "application/json", "{\"message\":\"CREATED\",\"data\":{\"itemId\":\"abc\"}}");
        MockHttpServletResponse response = new MockHttpServletResponse();

        gateway.execute("CreaDocumento", identity, "delega", null,
                RuleGateway.json(new ObjectMapper(), Map.of("id_documento", "D-1")), response);

        assertEquals(201, response.getStatus());
        assertEquals("{\"message\":\"CREATED\",\"data\":{\"itemId\":\"abc\"}}", response.getContentAsString());
        assertEquals("/ws-impl/api-rules/CreaDocumento", seen.get().get("uri"));
        assertEquals("p1", seen.get().get("x-profile-id"));
        assertEquals("master", seen.get().get("x-tenant-id"));
        assertEquals("Bearer delega", seen.get().get("authorization"));
        assertEquals("{\"id_documento\":\"D-1\"}", new String(seenBody.get(), StandardCharsets.UTF_8));
    }

    @Test void fileIsStreamedWithParametersInTheHeader() throws Exception {
        engineReplies(201, "application/json", "{\"message\":\"FILE_ATTACHED\",\"data\":null}");
        byte[] content = "contenuto del file".getBytes(StandardCharsets.UTF_8);
        byte[] parameters = "{\"id\":\"D-1\"}".getBytes(StandardCharsets.UTF_8);
        MockHttpServletResponse response = new MockHttpServletResponse();

        gateway.execute("Allega", identity, "delega", "relazione finale è.pdf",
                RuleGateway.file(content.length, () -> new ByteArrayInputStream(content), parameters), response);

        assertEquals(201, response.getStatus());
        assertArrayEquals(content, seenBody.get());
        assertEquals("application/octet-stream", seen.get().get("content-type"));
        assertEquals(String.valueOf(content.length), seen.get().get("content-length"));
        assertEquals("{\"id\":\"D-1\"}", new String(Base64.getUrlDecoder().decode(seen.get().get("x-rule-input")),
                StandardCharsets.UTF_8));
        assertTrue(seen.get().get("uri").startsWith("/ws-impl/api-rules/Allega?fileName=relazione%20finale%20"),
                seen.get().get("uri"));
    }

    @Test void downloadBecomesAnAttachment() throws Exception {
        status = 200; contentType = "application/octet-stream"; reply = new byte[]{1, 2, 3};
        extraHeaders = Map.of("X-File-Name", "rapporto+%C3%A8.pdf", "X-Rule-Code", "FILE");
        MockHttpServletResponse response = new MockHttpServletResponse();

        gateway.execute("Scarica", identity, "delega", null, RuleGateway.json(new ObjectMapper(), Map.of()), response);

        assertEquals(200, response.getStatus());
        assertArrayEquals(new byte[]{1, 2, 3}, response.getContentAsByteArray());
        assertEquals("attachment; filename=\"rapporto _.pdf\"; filename*=UTF-8''rapporto%20%C3%A8.pdf",
                response.getHeader("Content-Disposition"));
        assertEquals("FILE", response.getHeader("X-Rule-Code"));
    }

    @Test void ruleErrorsKeepTheirStatusAndCode() throws Exception {
        engineReplies(409, "application/json", "{\"message\":\"DUPLICATE_DOCUMENT\",\"data\":{\"itemId\":\"x\"}}");
        MockHttpServletResponse response = new MockHttpServletResponse();
        gateway.execute("Crea", identity, "delega", null, RuleGateway.json(new ObjectMapper(), Map.of()), response);
        assertEquals(409, response.getStatus());
        assertTrue(response.getContentAsString().contains("DUPLICATE_DOCUMENT"));
    }

    @Test void anythingOutsideTheContractIs502WithoutLeaking() throws Exception {
        for (String body : List.of("{\"timestamp\":1,\"status\":400,\"error\":\"Bad Request\",\"trace\":\"secret\"}",
                "not json", "{\"message\":\"lowercase\",\"data\":null}", "{\"message\":\"OK\",\"data\":[1]}")) {
            engineReplies(400, "application/json", body);
            MockHttpServletResponse response = new MockHttpServletResponse();
            gateway.execute("Crea", identity, "delega", null, RuleGateway.json(new ObjectMapper(), Map.of()), response);
            assertEquals(502, response.getStatus(), body);
            assertFalse(response.getContentAsString().contains("secret"));
        }
        engineReplies(200, "text/html", "<html>");
        MockHttpServletResponse response = new MockHttpServletResponse();
        gateway.execute("Crea", identity, "delega", null, RuleGateway.json(new ObjectMapper(), Map.of()), response);
        assertEquals(502, response.getStatus());
    }

    @Test void unreachableEngineIs503() throws Exception {
        RuleGateway down = new RuleGateway(new ApiLimits(), "http://127.0.0.1:1", 500);
        MockHttpServletResponse response = new MockHttpServletResponse();
        down.execute("Crea", identity, "delega", null, RuleGateway.json(new ObjectMapper(), Map.of()), response);
        assertEquals(503, response.getStatus());
        assertTrue(response.getContentAsString().contains("RULE_SERVICE_UNAVAILABLE"));
    }
}
