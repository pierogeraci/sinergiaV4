package it.csa.sinergia.api.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.*;

/**
 * Archivio delle chiavi di integrazione gestito dall'engine (schermata Admin «Chiavi di
 * integrazione»). Riceve solo l'id pubblico e l'impronta SHA-256: il segreto non lascia sinergia-api.
 *
 * <p>{@link Optional#empty()} = chiave sconosciuta all'archivio (si può consultare il registro file
 * di emergenza). Archivio irraggiungibile o risposta non conforme = 503, mai un accesso.</p>
 */
@Service
public class EngineIntegrationKeys {

    private final RestTemplate client;
    private final String url;

    public EngineIntegrationKeys(
            @Value("${api.identity.engine-url:http://127.0.0.1:8085}") String engine,
            @Value("${api.identity.connect-timeout-ms:3000}") int connectTimeout,
            @Value("${api.identity.read-timeout-ms:10000}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        this.client = new RestTemplate(factory);
        this.url = engine.replaceAll("/+$", "").replaceAll("/ws-impl$", "") + "/ws-impl/integration-keys/authenticate";
    }

    public Optional<IntegrationCredentials.Credential> find(String keyId, String secretSha256) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, String> request = new LinkedHashMap<>();
        request.put("keyId", keyId);
        request.put("secretSha256", secretSha256);
        Map<?, ?> body;
        try {
            body = client.exchange(url, HttpMethod.POST, new HttpEntity<>(request, headers), Map.class).getBody();
        } catch (HttpStatusCodeException ex) {
            if (ex.getRawStatusCode() == 404) return Optional.empty();
            if (ex.getRawStatusCode() == 401) throw new ApiAccessFailure(401, "INVALID_INTEGRATION_KEY");
            throw new ApiAccessFailure(503, "INTEGRATION_REGISTRY_UNAVAILABLE");
        } catch (RestClientException ex) {
            throw new ApiAccessFailure(503, "INTEGRATION_REGISTRY_UNAVAILABLE");
        }
        return Optional.of(toCredential(keyId, secretSha256, body));
    }

    static IntegrationCredentials.Credential toCredential(String keyId, String secretSha256, Map<?, ?> body) {
        try {
            if (body == null || !keyId.equals(body.get("keyId"))) throw new IllegalArgumentException();
            IntegrationCredentials.Credential credential = new IntegrationCredentials.Credential();
            credential.id = keyId;
            credential.integrationId = text(body.get("name"));
            credential.tenantId = text(body.get("tenantId"));
            credential.userId = text(body.get("userId"));
            credential.username = text(body.get("username"));
            credential.profileId = text(body.get("profileId"));
            credential.expiresAt = Instant.parse(text(body.get("expiresAt")));
            credential.secretSha256 = secretSha256;
            credential.enabled = true;
            credential.permissions = strings(body.get("permissions"));
            credential.rules = strings(body.get("rules"));
            return credential;
        } catch (RuntimeException ex) {
            throw new ApiAccessFailure(503, "INTEGRATION_REGISTRY_UNAVAILABLE");
        }
    }

    private static String text(Object value) {
        if (!(value instanceof String) || ((String) value).isBlank()) throw new IllegalArgumentException();
        return (String) value;
    }

    private static Set<String> strings(Object value) {
        if (value == null) return Set.of();
        if (!(value instanceof Collection)) throw new IllegalArgumentException();
        Set<String> result = new LinkedHashSet<>();
        for (Object item : (Collection<?>) value) result.add(text(item));
        return Collections.unmodifiableSet(result);
    }
}
