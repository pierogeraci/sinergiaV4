package it.csa.sinergia.clientapi.engine;

import com.sun.net.httpserver.HttpServer;
import it.csa.sinergia.clientapi.config.ClientApiProperties;
import it.csa.sinergia.clientapi.security.CallerIdentity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Dell'engine passano solo stati e codici previsti; header di identità solo quelli risolti. */
class EngineIntakeClientTest {

    private HttpServer server;
    private final AtomicReference<String> reply = new AtomicReference<>();
    private final AtomicReference<Integer> replyStatus = new AtomicReference<>();
    private final AtomicReference<String> seenQuery = new AtomicReference<>();
    private final AtomicReference<String> seenPath = new AtomicReference<>();
    private final AtomicReference<String> seenProfile = new AtomicReference<>();
    private EngineIntakeClient client;
    private final CallerIdentity identity = new CallerIdentity("k", "master", "svc", "p1", "r1", "g1");

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            seenQuery.set(exchange.getRequestURI().getRawQuery());
            seenPath.set(exchange.getRequestURI().getPath());
            seenProfile.set(exchange.getRequestHeaders().getFirst("x-profile-id"));
            exchange.getRequestBody().readAllBytes();
            byte[] body = reply.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(replyStatus.get(), body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        ClientApiProperties properties = new ClientApiProperties();
        properties.getEngine().setUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/ws-impl/");
        client = new EngineIntakeClient(new RestTemplateBuilder(), properties);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void contractRepliesAreForwarded() {
        replyStatus.set(409);
        reply.set("{\"message\":\"ITEM_ALREADY_EXISTS\",\"data\":{\"itemIds\":[\"a\"]}}");
        ResponseEntity<Map<String, Object>> response = client.createDocument(identity, Map.of("id_documento", "1"));
        assertEquals(409, response.getStatusCodeValue());
        assertEquals("ITEM_ALREADY_EXISTS", response.getBody().get("message"));
        assertEquals(Map.of("itemIds", java.util.List.of("a")), response.getBody().get("data"));
        assertEquals("p1", seenProfile.get());
        assertEquals("/ws-impl/intake/items", seenPath.get());
        assertTrue(seenQuery.get().contains("entityName=document"));
        assertTrue(seenQuery.get().contains("keyProperty=id_documento"));
    }

    @Test
    void serverErrorsAndFreeTextAreHidden() {
        replyStatus.set(500);
        reply.set("{\"message\":\"INTERNAL_ERROR\",\"data\":{\"trace\":\"x\"}}");
        ResponseEntity<Map<String, Object>> response = client.createDocument(identity, Map.of());
        assertEquals(502, response.getStatusCodeValue());
        assertEquals("ENGINE_ERROR", response.getBody().get("message"));
        assertNull(response.getBody().get("data"));

        replyStatus.set(409);
        reply.set("{\"message\":\"java.lang.NullPointerException at ...\"}");
        assertEquals("ENGINE_ERROR", client.createDocument(identity, Map.of()).getBody().get("message"));
    }

    @Test
    void attachSendsTheFileNameEncoded() {
        replyStatus.set(201);
        reply.set("{\"message\":\"FILE_ATTACHED\",\"data\":{}}");
        ResponseEntity<Map<String, Object>> response = client.attachFile(identity, "D 1&x", "a b+c.pdf", new byte[]{1});
        assertEquals(201, response.getStatusCodeValue());
        assertTrue(seenQuery.get().contains("keyValue=D%201%26x"), seenQuery.get());
        assertTrue(seenQuery.get().contains("fileName=a%20b%2Bc.pdf"), seenQuery.get());
    }

    @Test
    void unreachableEngineIsUnavailable() {
        server.stop(0);
        ResponseEntity<Map<String, Object>> response = client.createDocument(identity, Map.of());
        assertEquals(503, response.getStatusCodeValue());
        assertEquals("ENGINE_UNAVAILABLE", response.getBody().get("message"));
    }
}
