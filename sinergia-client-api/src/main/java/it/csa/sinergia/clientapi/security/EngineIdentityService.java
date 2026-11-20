package it.csa.sinergia.clientapi.security;

import it.csa.sinergia.clientapi.config.ClientApiProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Verifica sull'engine, a ogni richiesta, che utente e profilo legati alla chiave esistano, siano
 * attivi e si appartengano; ricava ruolo e gruppo correnti. La firma da sola non basta.
 */
@Service
public class EngineIdentityService {
    private final RestTemplate client;
    private final String engine;

    public EngineIdentityService(RestTemplateBuilder builder, ClientApiProperties properties) {
        ClientApiProperties.Engine config = properties.getEngine();
        this.client = builder.setConnectTimeout(Duration.ofMillis(config.getConnectTimeoutMs()))
                .setReadTimeout(Duration.ofMillis(config.getIdentityReadTimeoutMs())).build();
        this.engine = config.getUrl().replaceAll("/+$", "");
    }

    public CallerIdentity resolve(IntegrationCredentials.Credential credential, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set("x-tenant-id", credential.tenantId);
        headers.set("x-profile-id", credential.profileId);
        Map<?, ?> body;
        try {
            body = client.exchange(engine + "/internal/notification-identity", HttpMethod.GET,
                    new HttpEntity<>(headers), Map.class).getBody();
        } catch (HttpStatusCodeException ex) {
            int status = ex.getRawStatusCode();
            if (status == 401) throw new ApiAccessFailure(401, "AUTHENTICATION_REQUIRED");
            if (status == 400 || status == 403 || status == 404 || status == 409)
                throw new ApiAccessFailure(403, "IDENTITY_NOT_ALLOWED");
            throw new ApiAccessFailure(503, "IDENTITY_SERVICE_UNAVAILABLE");
        } catch (RestClientException ex) {
            for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
                if (cause instanceof java.net.SocketTimeoutException)
                    throw new ApiAccessFailure(504, "IDENTITY_SERVICE_TIMEOUT");
            }
            throw new ApiAccessFailure(503, "IDENTITY_SERVICE_UNAVAILABLE");
        }
        if (body == null) throw new ApiAccessFailure(503, "IDENTITY_SERVICE_UNAVAILABLE");
        Map<String, String> values = new LinkedHashMap<>();
        for (String field : List.of("tenantId", "userId", "username", "profileId", "roleId", "groupId")) {
            Object value = body.get(field);
            if (!(value instanceof String) || ((String) value).isBlank())
                throw new ApiAccessFailure(403, "IDENTITY_INCOMPLETE");
            values.put(field, (String) value);
        }
        if (!credential.userId.equals(values.get("userId"))
                || !credential.tenantId.equals(values.get("tenantId"))
                || !credential.username.equals(values.get("username"))
                || !credential.profileId.equals(values.get("profileId")))
            throw new ApiAccessFailure(403, "IDENTITY_MISMATCH");
        return new CallerIdentity(credential.id, values.get("tenantId"), values.get("username"),
                values.get("profileId"), values.get("roleId"), values.get("groupId"));
    }
}
