package it.hndigee.zoon.user.manager.utils;

import it.hndigee.zoon.zoon_utils.utils.BaseConstantsUrl;
import it.hndigee.zoon.zoon_utils.utils.BaseRestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

@Slf4j
@Component
public class RestTemplateB2B extends BaseRestTemplateB2B {

    @Value("${headers.username}")
    private String headerUsername;
    @Value("${headers.tenant}")
    private String headerTenant;
    @Value("${headers.role}")
    private String headerRole;
    @Value("${headers.group}")
    private String headerGroup;
    @Value("${headers.profile}")
    private String headerProfile;
    @Value("${headers.traceid}")
    private String headerTraceId;
    @Value("${headers.userid}")
    private String headerUserId;

    private final RestTemplate restTemplate;

    @Autowired
    public RestTemplateB2B(RestTemplate restTemplate) {
        super();
        this.restTemplate = restTemplate;
    }

    @Override
    protected HttpHeaders getHttpHeaders(HttpHeaders requestHeaders, BaseConstantsUrl baseConstantsUrl) {
        if (requestHeaders == null) {
            requestHeaders = new HttpHeaders();
        }

        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes) {
            ServletRequestAttributes servletRequestAttributes = (ServletRequestAttributes) requestAttributes;
            HttpServletRequest currentRequest = servletRequestAttributes.getRequest();

            copyHeaderIfPresent(currentRequest, requestHeaders, headerTenant);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerUsername);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerProfile);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerRole);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerGroup);
            copyHeaderIfPresent(currentRequest, requestHeaders,headerUserId);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerTraceId);
        }

        return requestHeaders;
    }

    private void copyHeaderIfPresent(HttpServletRequest request, HttpHeaders headers, String headerName) {
        String value = request.getHeader(headerName);
        if (value != null) {
            headers.set(headerName, value);
        }
    }

    public <T> ResponseEntity<T> get(String url, Class<T> responseType) {
        HttpHeaders headers = getHttpHeaders(null, null);
        HttpEntity<?> entity = new HttpEntity<>(headers);
        return restTemplate.exchange(url, HttpMethod.GET, entity, responseType);
    }

    public <T> ResponseEntity<T> post(String url, Object requestBody, Class<T> responseType) {
        HttpHeaders headers = getHttpHeaders(null, null);
        HttpEntity<Object> entity = new HttpEntity<>(requestBody, headers);
        return restTemplate.postForEntity(url, entity, responseType);
    }

    public <T> ResponseEntity<T> put(String url, Object requestBody, Class<T> responseType) {
        HttpHeaders headers = getHttpHeaders(null, null);
        HttpEntity<Object> entity = new HttpEntity<>(requestBody, headers);
        return restTemplate.exchange(url, HttpMethod.PUT, entity, responseType);
    }

    public ResponseEntity<Void> delete(String url) {
        HttpHeaders headers = getHttpHeaders(null, null);
        HttpEntity<?> entity = new HttpEntity<>(headers);
        return restTemplate.exchange(url, HttpMethod.DELETE, entity, Void.class);
    }

}
