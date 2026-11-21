package it.csa.sinergia.api.rules;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.csa.sinergia.api.config.ApiLimits;
import it.csa.sinergia.api.security.ApiAccessFailure;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Inoltra la chiamata di una regola API direttamente all'engine (senza core ed entity, così i file
 * non attraversano altri servizi) e scrive la risposta al chiamante.
 *
 * <p>Il file è inviato in streaming come corpo binario; i parametri viaggiano nell'header
 * {@code x-rule-input}. La risposta dell'engine è riscritta: solo stato, codice e dati conformi al
 * contratto della regola, oppure il file con {@code Content-Disposition}. Qualunque altra risposta
 * diventa 502, senza esporre corpi o messaggi interni.</p>
 */
@Service
public class RuleGateway {

    static final Pattern CODE = Pattern.compile("[A-Z][A-Z0-9_]{0,63}");
    static final String X_RULE_INPUT = "x-rule-input";
    private static final int MAX_JSON_RESPONSE_BYTES = 16 * 1024 * 1024;
    private static final List<String> IDENTITY_HEADERS =
            List.of("x-tenant-id", "x-username", "x-profile-id", "x-role-id", "x-group-id");

    private final RestTemplate client;
    private final String engine;
    private final ObjectMapper mapper = new ObjectMapper();

    public RuleGateway(ApiLimits limits,
                       @Value("${api.identity.engine-url:http://127.0.0.1:8085}") String engine,
                       @Value("${api.identity.connect-timeout-ms:3000}") int connectTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(limits.getRuleReadTimeoutMs());
        // Stream the request body: a 100 MiB file is never copied into memory.
        factory.setBufferRequestBody(false);
        this.client = new RestTemplate(factory);
        this.client.setErrorHandler(new ResponseErrorHandler() {
            public boolean hasError(ClientHttpResponse response) { return false; }
            public void handleError(ClientHttpResponse response) { }
        });
        this.engine = engine.replaceAll("/+$", "").replaceAll("/ws-impl$", "");
    }

    /** Body of a JSON call (already parsed) or uploaded file to forward. */
    public interface Body {
        void prepare(HttpHeaders headers) throws IOException;
        void write(OutputStream out) throws IOException;
    }

    public static Body json(ObjectMapper mapper, Map<String, Object> input) throws IOException {
        byte[] bytes = mapper.writeValueAsBytes(input == null ? Map.of() : input);
        return new Body() {
            public void prepare(HttpHeaders headers) {
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.setContentLength(bytes.length);
            }
            public void write(OutputStream out) throws IOException { out.write(bytes); }
        };
    }

    public interface FileSource { InputStream open() throws IOException; }

    public static Body file(long size, FileSource source, byte[] parametersJson) {
        String encoded = parametersJson == null ? null
                : Base64.getUrlEncoder().withoutPadding().encodeToString(parametersJson);
        return new Body() {
            public void prepare(HttpHeaders headers) {
                headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
                headers.setContentLength(size);
                if (encoded != null) headers.set(X_RULE_INPUT, encoded);
            }
            public void write(OutputStream out) throws IOException {
                try (InputStream in = source.open()) { in.transferTo(out); }
            }
        };
    }

    public void execute(String ruleName, Map<String, String> identity, String delegationToken, String fileName,
                        Body body, HttpServletResponse response) {
        if (delegationToken == null || delegationToken.isBlank()) {
            fail(response, 403, "INTEGRATION_KEY_REQUIRED");
            return;
        }
        UriComponentsBuilder uri = UriComponentsBuilder.fromHttpUrl(engine).path("/ws-impl/api-rules/{rule}");
        if (fileName != null) uri.queryParam("fileName", "{fileName}");
        Map<String, String> variables = new HashMap<>();
        variables.put("rule", ruleName);
        if (fileName != null) variables.put("fileName", fileName);
        URI target = uri.encode().buildAndExpand(variables).toUri();
        try {
            client.execute(target, HttpMethod.POST, request -> {
                for (String name : IDENTITY_HEADERS) request.getHeaders().set(name, identity.get(name));
                request.getHeaders().setBearerAuth(delegationToken);
                body.prepare(request.getHeaders());
                body.write(request.getBody());
            }, engineResponse -> {
                relay(engineResponse, response);
                return null;
            });
        } catch (ResourceAccessException ex) {
            for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
                if (cause instanceof SocketTimeoutException) { fail(response, 504, "RULE_SERVICE_TIMEOUT"); return; }
            }
            fail(response, 503, "RULE_SERVICE_UNAVAILABLE");
        } catch (RestClientException ex) {
            fail(response, 502, "RULE_SERVICE_INVALID_RESPONSE");
        }
    }

    private void relay(ClientHttpResponse engineResponse, HttpServletResponse response) throws IOException {
        int status = engineResponse.getRawStatusCode();
        HttpHeaders headers = engineResponse.getHeaders();
        String fileName = headers.getFirst("X-File-Name");
        String ruleCode = headers.getFirst("X-Rule-Code");
        MediaType type = headers.getContentType();
        if (status >= 200 && status < 300 && fileName != null && ruleCode != null
                && MediaType.APPLICATION_OCTET_STREAM.equalsTypeAndSubtype(type) && CODE.matcher(ruleCode).matches()) {
            String name = URLDecoder.decode(fileName, StandardCharsets.UTF_8);
            response.setStatus(status);
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            response.setHeader("Cache-Control", "no-store");
            response.setHeader("Content-Disposition", contentDisposition(name));
            response.setHeader("X-Rule-Code", ruleCode);
            if (headers.getContentLength() >= 0) response.setContentLengthLong(headers.getContentLength());
            try (InputStream in = engineResponse.getBody()) {
                in.transferTo(response.getOutputStream());
            }
            return;
        }
        Map<String, Object> result = null;
        if (status >= 200 && status <= 599 && type != null && MediaType.APPLICATION_JSON.isCompatibleWith(type)) {
            byte[] bytes;
            try (InputStream in = engineResponse.getBody()) {
                bytes = in.readNBytes(MAX_JSON_RESPONSE_BYTES + 1);
            }
            if (bytes.length <= MAX_JSON_RESPONSE_BYTES) result = contractBody(bytes);
        }
        if (result == null) { fail(response, 502, "RULE_SERVICE_INVALID_RESPONSE"); return; }
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        mapper.writeValue(response.getOutputStream(), result);
    }

    /** {@code {message: CODE, data: object|null}} or null if the body is not the rule contract. */
    Map<String, Object> contractBody(byte[] bytes) {
        try {
            Object parsed = mapper.readValue(bytes, Object.class);
            if (!(parsed instanceof Map)) return null;
            Map<?, ?> map = (Map<?, ?>) parsed;
            Object message = map.get("message");
            Object data = map.get("data");
            if (!(message instanceof String) || !CODE.matcher((String) message).matches()) return null;
            if (data != null && !(data instanceof Map)) return null;
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("message", message);
            result.put("data", data);
            return result;
        } catch (IOException ex) {
            return null;
        }
    }

    static String contentDisposition(String name) {
        StringBuilder ascii = new StringBuilder();
        for (char c : name.toCharArray()) {
            ascii.append(c >= 0x20 && c < 0x7f && c != '"' && c != '\\' ? c : '_');
        }
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20").replace("*", "%2A");
        return "attachment; filename=\"" + ascii + "\"; filename*=UTF-8''" + encoded;
    }

    static void fail(HttpServletResponse response, int status, String code) {
        if (response.isCommitted()) return;
        try {
            response.reset();
            ApiAccessFailure.write(response, status, code);
        } catch (IOException ignored) {
            // client gone
        }
    }
}
