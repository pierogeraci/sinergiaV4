package it.csa.sinergia.log.manager.services;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;
import javax.servlet.http.HttpServletRequest;
import java.time.Duration;

/** History ownership comes from the verified engine profile, never the numeric SQL mirror. */
@Service
public class HistoryIdentity {
    private final RestTemplate http;
    private final String url;
    public HistoryIdentity(RestTemplateBuilder builder, @Value("${SINERGIA_ENGINE_API_URL}") String api) {
        http = builder.setConnectTimeout(Duration.ofSeconds(5)).setReadTimeout(Duration.ofSeconds(15)).build();
        String base = api.trim().replaceAll("/+$", "");
        java.net.URI uri = java.net.URI.create(base);
        if (!java.util.Set.of("http", "https").contains(uri.getScheme()) || uri.getHost() == null
                || !"/ws-impl".equals(uri.getPath()) || uri.getUserInfo() != null
                || uri.getQuery() != null || uri.getFragment() != null)
            throw new IllegalArgumentException("Invalid SINERGIA_ENGINE_API_URL");
        url = base.substring(0, base.length() - "/ws-impl".length()) + "/internal/notification-identity";
    }
    @Data
    public static class Scope {
        private String tenantId;
        private String profileId;
        private String username;
    }
    public Scope resolve(HttpServletRequest request) {
        String bearer = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (bearer == null || !bearer.startsWith("Bearer "))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "HISTORY_AUTHENTICATION_REQUIRED");
        HttpHeaders headers = new HttpHeaders();
        for (String name : new String[]{HttpHeaders.AUTHORIZATION, "x-profile-id", "x-tenant-id"}) {
            String value = request.getHeader(name);
            if (value != null) headers.set(name, value);
        }
        try {
            Scope scope = http.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), Scope.class).getBody();
            if (scope == null || scope.getTenantId() == null || scope.getProfileId() == null)
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "INVALID_HISTORY_IDENTITY");
            return scope;
        } catch (HttpStatusCodeException ex) {
            throw new ResponseStatusException(ex.getStatusCode().is4xxClientError()
                    ? ex.getStatusCode() : HttpStatus.BAD_GATEWAY, "HISTORY_IDENTITY_REJECTED");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "HISTORY_IDENTITY_UNAVAILABLE");
        }
    }
}