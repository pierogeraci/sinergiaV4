package it.hndigee.zoon.client_ui.utils;

import brave.Span;
import brave.Tracer;
import it.hndigee.zoon.client_ui.security.SecurityUtils;
import it.hndigee.zoon.zoon_utils.utils.BaseConstantsUrl;
import it.hndigee.zoon.zoon_utils.utils.BaseRestTemplateB2B;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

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
    @Value("${headers.traceid}")
    private String headerTraceId;
    @Value("${headers.userid}")
    private String headerUserId;
    @Value("${keycloak.keycloak-claim-name}")
    private String keycloakIdClaimName;
    @Value("${keycloak.username-claim-name}")
    private String usernameClaimName;

    private final RestTemplate restTemplate;
    private final BuildProperties buildProperties;
    private final SecurityUtils securityUtils;
    private final Tracer tracer;

    @Autowired
    public RestTemplateB2B(BuildProperties buildProperties, RestTemplate restTemplate, SecurityUtils securityUtils, Tracer tracer) {
        super();
        this.buildProperties = buildProperties;
        this.restTemplate = restTemplate;
        this.securityUtils = securityUtils;
        this.tracer = tracer;
    }

    @Override
    protected HttpHeaders getHttpHeaders(HttpHeaders requestHeaders, BaseConstantsUrl baseConstantsUrl) {
        if (requestHeaders == null) {
            requestHeaders = new HttpHeaders();
        }
        RequestContext context = RequestContext.getContext();
        requestHeaders.set(ConstantsParameters.TOKEN, context.getHeaderParameter(ConstantsParameters.TOKEN));
        requestHeaders.set(ConstantsParameters.KEY_SESSION, context.getHeaderParameter(ConstantsParameters.KEY_SESSION));
        requestHeaders.set(ConstantsParameters.BASE_URL, context.getHeaderParameter(ConstantsParameters.BASE_URL));
        requestHeaders.set(ConstantsParameters.DOMAIN_URL, context.getHeaderParameter(ConstantsParameters.DOMAIN_URL));
        requestHeaders.set(ConstantsParameters.ZOON_CLIENT, buildProperties.getName());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken) {
            JwtAuthenticationToken jwtAuth = (JwtAuthenticationToken) auth;
            requestHeaders.setBearerAuth(jwtAuth.getToken().getTokenValue());
        }

        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();

        if (requestAttributes instanceof ServletRequestAttributes) {
            ServletRequestAttributes servletRequestAttributes = (ServletRequestAttributes) requestAttributes;
            HttpServletRequest currentRequest = servletRequestAttributes.getRequest();

            copyHeaderIfPresent(currentRequest, requestHeaders, headerUsername);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerProfile);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerRole);
            copyHeaderIfPresent(currentRequest, requestHeaders, headerGroup);
        }

        // Ottieni il trace ID corrente dal Tracer e propagalo
        Span currentSpan = tracer.currentSpan();
        if (currentSpan != null) {
            String traceId = currentSpan.context().traceIdString();
            requestHeaders.set(headerTraceId, traceId);
            log.debug("Propagating trace ID to downstream service: {}", traceId);
        }

        requestHeaders.set(headerUserId, (String)securityUtils.getCurrentUserInfo().get(keycloakIdClaimName));
        requestHeaders.set(headerTenant, (String)securityUtils.getRealmNameFromToken());

        // Identità affidabile: x-username SEMPRE dal JWT verificato (sovrascrive
        // qualsiasi header inviato dal browser), così i servizi a valle possono fidarsi.
        Object jwtUsername = securityUtils.getCurrentUserInfo().get(usernameClaimName);
        if (jwtUsername != null) {
            requestHeaders.set(headerUsername, jwtUsername.toString());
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
