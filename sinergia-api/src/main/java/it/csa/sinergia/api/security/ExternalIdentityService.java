package it.csa.sinergia.api.security;

import it.csa.sinergia.utils.model.UserAuthDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import java.time.Duration;
import java.util.*;

/** Resolves live ownership in the Engine; signed roles alone do not establish profile ownership. */
@Service
public class ExternalIdentityService {
    private final RestTemplate client;
    private final String engine;
    private final JwtDecoder decoder;

    public ExternalIdentityService(RestTemplateBuilder builder, JwtDecoder decoder,
            @Value("${api.identity.engine-url:http://127.0.0.1:8085}") String engine,
            @Value("${api.identity.connect-timeout-ms:3000}") int connectTimeout,
            @Value("${api.identity.read-timeout-ms:10000}") int readTimeout) {
        this.client = builder.setConnectTimeout(Duration.ofMillis(connectTimeout))
                .setReadTimeout(Duration.ofMillis(readTimeout)).build();
        this.engine = engine.replaceAll("/+$", "").replaceAll("/ws-impl$", "");
        this.decoder = decoder;
    }

    public Map<String, String> resolve(Jwt jwt, String profileId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwt.getTokenValue());
        headers.set("x-tenant-id", jwt.getClaimAsString("realm"));
        if (profileId != null) headers.set("x-profile-id", profileId);
        Map<?, ?> body = exchange(engine + "/internal/notification-identity", HttpMethod.GET,
                new HttpEntity<>(headers));
        Map<String, String> result = new LinkedHashMap<>();
        for (String field : List.of("tenantId", "userId", "username", "profileId", "roleId", "groupId")) {
            Object value = body.get(field);
            if (!(value instanceof String) || ((String) value).isBlank())
                throw new ApiAccessFailure(403, "IDENTITY_INCOMPLETE");
            result.put(field, (String) value);
        }
        if (!jwt.getSubject().equals(result.get("userId"))
                || !jwt.getClaimAsString("realm").equals(result.get("tenantId"))
                || !jwt.getClaimAsString("preferred_username").equals(result.get("username")))
            throw new ApiAccessFailure(403, "IDENTITY_MISMATCH");
        return result;
    }

    public String login(UserAuthDTO credentials, String tenant) {
        if (tenant == null || tenant.isBlank() || credentials.getUsername() == null
                || credentials.getUsername().isBlank() || credentials.getPassword() == null
                || credentials.getPassword().isBlank())
            throw new ApiAccessFailure(400, "LOGIN_FIELDS_REQUIRED");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<?, ?> response = exchange(engine + "/public/local-auth/login", HttpMethod.POST,
                new HttpEntity<>(Map.of("username", credentials.getUsername(),
                        "password", credentials.getPassword(), "realm", tenant), headers));
        if (!Boolean.TRUE.equals(response.get("success")) || !(response.get("accessToken") instanceof String))
            throw new ApiAccessFailure(401, "INVALID_CREDENTIALS");
        String token = (String) response.get("accessToken");
        final Jwt jwt;
        try { jwt = decoder.decode(token); }
        catch (JwtException ex) { throw new ApiAccessFailure(503, "IDENTITY_SERVICE_UNAVAILABLE"); }
        if (!tenant.equals(jwt.getClaimAsString("realm")))
            throw new ApiAccessFailure(403, "TENANT_MISMATCH");
        resolve(jwt, null); // Never issue an API login to a tenant with no active, owned profile.
        return token;
    }

    private Map<?, ?> exchange(String url, HttpMethod method, HttpEntity<?> request) {
        try {
            Map<?, ?> body = client.exchange(url, method, request, Map.class).getBody();
            if (body == null) throw new ApiAccessFailure(503, "IDENTITY_SERVICE_UNAVAILABLE");
            return body;
        } catch (HttpStatusCodeException ex) {
            int status = ex.getRawStatusCode();
            if (status == 401) throw new ApiAccessFailure(401, "AUTHENTICATION_REQUIRED");
            // Limite di utenti contemporanei del tenant: anche l'utente di servizio della chiave occupa un posto.
            if (status == 429) throw new ApiAccessFailure(429, "MAX_CONCURRENT_USERS_REACHED");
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
    }
}