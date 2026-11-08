package it.csa.sinergia.api.utils;

import it.csa.sinergia.utils.utils.BaseConstantsUrl;
import it.csa.sinergia.utils.utils.BaseRestTemplateB2B;
import it.csa.sinergia.utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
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

/**
 * Class used for calls between MicroServices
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

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     */
    @Autowired
    public RestTemplateB2B(BuildProperties buildProperties, RestTemplate restTemplate) {
        super();
        this.buildProperties = buildProperties;
        this.restTemplate = restTemplate;
        super.restTemplate = restTemplate;
    }

    private final BuildProperties buildProperties;

    @Override
    protected HttpHeaders getHttpHeaders(HttpHeaders requestHeaders, BaseConstantsUrl baseConstantsUrl) {
        if (requestHeaders == null) {
            requestHeaders = new HttpHeaders();
        }
        RequestContext context = RequestContext.getContext();
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken) {
            requestHeaders.setBearerAuth(
                    ((org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken) authentication)
                            .getToken().getTokenValue());
        }
        requestHeaders.set(ConstantsParameters.TOKEN, context.getHeaderParameter(ConstantsParameters.TOKEN));
        requestHeaders.set(ConstantsParameters.KEY_SESSION, context.getHeaderParameter(ConstantsParameters.KEY_SESSION));
        requestHeaders.set(ConstantsParameters.BASE_URL, context.getHeaderParameter(ConstantsParameters.BASE_URL));
        requestHeaders.set(ConstantsParameters.DOMAIN_URL, context.getHeaderParameter(ConstantsParameters.DOMAIN_URL));
        requestHeaders.set(ConstantsParameters.ZOON_CLIENT, buildProperties.getName());

        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes) {
            ServletRequestAttributes servletRequestAttributes = (ServletRequestAttributes) requestAttributes;
            HttpServletRequest currentRequest = servletRequestAttributes.getRequest();

            copyHeaderIfPresent(currentRequest, requestHeaders, headerTenant);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerUsername);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerProfile);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerRole);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerGroup);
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
