package it.csa.sinergia.entity.utils;

import it.csa.sinergia.utils.model.AuthInfoDTO;
import it.csa.sinergia.utils.utils.BaseConstantsUrl;
import it.csa.sinergia.utils.utils.BaseRestTemplateB2B;
import it.csa.sinergia.utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Collections;

/**
 * {@value ConstantsDoc#CLASS_REST_TEMPLATE_B2B}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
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
        AuthInfoDTO authInfo = RequestContext.getContext().getAuthInfo();
        if (!requestHeaders.containsKey(HttpHeaders.CONTENT_TYPE)) {
            requestHeaders.setContentType(MediaType.APPLICATION_JSON);
        }
        if (!requestHeaders.containsKey(HttpHeaders.ACCEPT)) {
            requestHeaders.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        }
        if (authInfo != null && authInfo.getJcrToken() != null && !requestHeaders.containsKey(HttpHeaders.AUTHORIZATION)) {
            requestHeaders.set(HttpHeaders.AUTHORIZATION, authInfo.getJcrToken());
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
            copyHeaderIfPresent(currentRequest, requestHeaders, HttpHeaders.AUTHORIZATION);
        }

        if (baseConstantsUrl != null && baseConstantsUrl.getPath().contains("/hierarchy/breadcrumb/")) {
            String authorization = requestHeaders.getFirst(HttpHeaders.AUTHORIZATION);
            log.debug("Breadcrumb forwarding: requestContext={}, authorization={}, bearer={}",
                    requestAttributes instanceof ServletRequestAttributes,
                    authorization != null, authorization != null && authorization.startsWith("Bearer "));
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
