package it.csa.sinergia.clientapi.engine;

import it.csa.sinergia.clientapi.config.ClientApiProperties;
import it.csa.sinergia.clientapi.security.CallerIdentity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Inoltro al canale interno di acquisizione dell'engine. Gli header di identità sono solo quelli
 * risolti dalla chiave. Delle risposte dell'engine si inoltrano stato e codice solo se rientrano nel
 * contratto; tutto il resto diventa un errore generico del servizio.
 */
@Service
public class EngineIntakeClient {
    private static final Logger log = LoggerFactory.getLogger(EngineIntakeClient.class);
    private static final Set<Integer> FORWARDED_STATUSES = Set.of(201, 400, 403, 404, 409, 413, 422);

    private final RestTemplate client;
    private final String engine;
    private final ClientApiProperties.Documents documents;

    public EngineIntakeClient(RestTemplateBuilder builder, ClientApiProperties properties) {
        this.client = builder
                .setConnectTimeout(Duration.ofMillis(properties.getEngine().getConnectTimeoutMs()))
                .setReadTimeout(Duration.ofMillis(properties.getEngine().getReadTimeoutMs()))
                .errorHandler(new ResponseErrorHandler() {
                    @Override public boolean hasError(org.springframework.http.client.ClientHttpResponse r) { return false; }
                    @Override public void handleError(org.springframework.http.client.ClientHttpResponse r) { }
                })
                .build();
        this.engine = properties.getEngine().getUrl().replaceAll("/+$", "");
        this.documents = properties.getDocuments();
    }

    public ResponseEntity<Map<String, Object>> createDocument(CallerIdentity identity, Map<String, Object> payload) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("entityName", documents.getEntityName());
        params.put("keyProperty", documents.getKeyProperty());
        URI uri = uri("/ws-impl/intake/items", params);
        HttpHeaders headers = identityHeaders(identity);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return exchange(uri, new HttpEntity<>(payload, headers), identity, "create");
    }

    public ResponseEntity<Map<String, Object>> attachFile(CallerIdentity identity, String documentId,
                                                          String fileName, byte[] content) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("entityName", documents.getEntityName());
        params.put("keyProperty", documents.getKeyProperty());
        params.put("keyValue", documentId);
        params.put("contentName", documents.getContentName());
        params.put("fileName", fileName);
        params.put("sizeProperty", documents.getSizeProperty());
        params.put("hashProperty", documents.getHashProperty());
        params.put("hashAlgorithmProperty", documents.getHashAlgorithmProperty());
        if (documents.getTitleProperty() != null && !documents.getTitleProperty().isBlank()) {
            params.put("titleProperty", documents.getTitleProperty());
        }
        HttpHeaders headers = identityHeaders(identity);
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentLength(content.length);
        return exchange(uri("/ws-impl/intake/items/content", params), new HttpEntity<>(content, headers), identity, "attach");
    }

    /**
     * I valori passano come variabili del template: così vengono codificati anche i caratteri
     * riservati come '+' e '&amp;' (un '+' letterale verrebbe letto come spazio dall'engine).
     */
    private URI uri(String path, Map<String, String> params) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(engine + path);
        params.keySet().forEach(name -> builder.queryParam(name, "{" + name + "}"));
        return builder.encode().buildAndExpand(params).toUri();
    }

    private ResponseEntity<Map<String, Object>> exchange(URI uri, HttpEntity<?> request, CallerIdentity identity,
                                                         String operation) {
        ResponseEntity<Map> response;
        try {
            response = client.exchange(uri, HttpMethod.POST, request, Map.class);
        } catch (RestClientException ex) {
            for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
                if (cause instanceof java.net.SocketTimeoutException) {
                    // L'esito è ignoto: il chiamante può ripetere, un duplicato riceve 409 con l'id.
                    log.warn("Engine timeout ({}, chiave {})", operation, identity.getIntegrationKeyId());
                    return reply(504, "ENGINE_TIMEOUT", null);
                }
            }
            log.warn("Engine non raggiungibile ({}, chiave {}): {}", operation, identity.getIntegrationKeyId(),
                    ex.getClass().getSimpleName());
            return reply(503, "ENGINE_UNAVAILABLE", null);
        }
        int status = response.getStatusCodeValue();
        Map<?, ?> body = response.getBody();
        Object code = body == null ? null : body.get("message");
        if (!FORWARDED_STATUSES.contains(status) || !(code instanceof String)
                || !((String) code).matches("[A-Z][A-Z_]{0,63}")) {
            log.error("Engine: risposta fuori contratto ({}, status {})", operation, status);
            return reply(502, "ENGINE_ERROR", null);
        }
        Object data = body.get("data");
        log.info("Intake {} -> {} {} (chiave {})", operation, status, code, identity.getIntegrationKeyId());
        return reply(status, (String) code, data instanceof Map ? data : null);
    }

    private static HttpHeaders identityHeaders(CallerIdentity identity) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("x-tenant-id", identity.getTenantId());
        headers.set("x-username", identity.getUsername());
        headers.set("x-profile-id", identity.getProfileId());
        headers.set("x-role-id", identity.getRoleId());
        headers.set("x-group-id", identity.getGroupId());
        return headers;
    }

    static ResponseEntity<Map<String, Object>> reply(int status, String code, Object data) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", code);
        body.put("data", data);
        return ResponseEntity.status(status).header("Cache-Control", "no-store").body(body);
    }
}
