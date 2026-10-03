package it.csa.sinergia.user.manager.services;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

/** Validates every operation with the engine. No TTL or stale-profile fallback. */
@Service
@RequiredArgsConstructor
public class NotificationIdentity {
    private final RestTemplate restTemplate;
    @Value("${SINERGIA_ENGINE_API_URL}")
    private String engineUrl;

    @Data
    public static class Scope {
        private String tenantId;
        private String profileId;
        private String userId;
        private String roleId;
        private String username;
    }

    public Scope current() { return resolve(null, null); }
    public Scope recipient(String recipient, String sender) {
        if (recipient == null || sender == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "RECIPIENT_AND_SENDER_REQUIRED");
        return resolve(recipient, sender);
    }

    private Scope resolve(String recipient, String sender) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED");
        HttpHeaders headers = new HttpHeaders();
        for (String name : new String[]{HttpHeaders.AUTHORIZATION, "x-profile-id", "x-tenant-id", "x-internal-api-key"}) {
            String value = attributes.getRequest().getHeader(name);
            if (value != null && !value.isBlank()) headers.set(name, value);
        }
        String api = it.csa.sinergia.utils.utils.EngineEndpoint.resolve(engineUrl);
        var uri = UriComponentsBuilder.fromHttpUrl(api.substring(0, api.length() - "/ws-impl".length()) + "/internal/notification-identity");
        if (recipient != null) uri.queryParam("recipient", recipient).queryParam("sender", sender);
        try {
            Scope scope = restTemplate.exchange(uri.build().encode().toUri(), HttpMethod.GET,
                    new HttpEntity<>(headers), Scope.class).getBody();
            if (scope == null || scope.tenantId == null || scope.profileId == null || scope.userId == null)
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "INVALID_NOTIFICATION_IDENTITY");
            return scope;
        } catch (HttpStatusCodeException ex) {
            HttpStatus status = ex.getStatusCode().is4xxClientError() ? ex.getStatusCode() : HttpStatus.BAD_GATEWAY;
            throw new ResponseStatusException(status, "NOTIFICATION_IDENTITY_REJECTED");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "NOTIFICATION_IDENTITY_UNAVAILABLE");
        }
    }
}