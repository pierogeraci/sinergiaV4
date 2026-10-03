package it.csa.sinergia.engine.infrastructure.rest.adapter;

import it.csa.sinergia.engine.application.outputport.RestTemplateOutputPort;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;
import java.util.Map;


public class RestTemplateService implements RestTemplateOutputPort {

    private final RestTemplate restTemplate;

    public RestTemplateService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    private HttpHeaders buildHeaders(Map<String, String> headersMap) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            headers.setBearerAuth(jwtAuth.getToken().getTokenValue());
        }

        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes servletRequestAttributes) {
            HttpServletRequest currentRequest = servletRequestAttributes.getRequest();

            copyHeaderIfPresent(currentRequest, headers, "x-tenant-id");
            copyHeaderIfPresent(currentRequest, headers, "x-username");
            copyHeaderIfPresent(currentRequest, headers, "x-role-id");
            copyHeaderIfPresent(currentRequest, headers, "x-group-id");
            copyHeaderIfPresent(currentRequest, headers, "x-profile-id");
            copyHeaderIfPresent(currentRequest, headers, "x-session-key");
        }

        if (headersMap != null) {
            headersMap.forEach(headers::set);
        }

        return headers;
    }

    private void copyHeaderIfPresent(HttpServletRequest request, HttpHeaders headers, String headerName) {
        String value = request.getHeader(headerName);
        if (value != null) {
            headers.set(headerName, value);
        }
    }


    @Override
    public <T> ResponseEntity<T> post(String serviceUrl, Map<String, String> headersMap, Object requestBody, Class<T> responseType) {
        HttpEntity<Object> request = new HttpEntity<>(requestBody, buildHeaders(headersMap));
        return restTemplate.postForEntity(serviceUrl, request, responseType);
    }

    @Override
    public <T> ResponseEntity<T> get(String serviceUrl, Class<T> responseType, Map<String, String> headersMap) {
        HttpEntity<Void> request = new HttpEntity<>(buildHeaders(headersMap));
        return restTemplate.exchange(serviceUrl, HttpMethod.GET, request, responseType);
    }

    @Override
    public <T> ResponseEntity<T> put(String serviceUrl, Map<String, String> headersMap, Object requestBody, Class<T> responseType) {
        HttpEntity<Object> request = new HttpEntity<>(requestBody, buildHeaders(headersMap));
        return restTemplate.exchange(serviceUrl, HttpMethod.PUT, request, responseType);
    }

    @Override
    public ResponseEntity<Void> delete(String serviceUrl, Map<String, String> headersMap) {
        HttpEntity<Void> request = new HttpEntity<>(buildHeaders(headersMap));
        return restTemplate.exchange(serviceUrl, HttpMethod.DELETE, request, Void.class);
    }
}
