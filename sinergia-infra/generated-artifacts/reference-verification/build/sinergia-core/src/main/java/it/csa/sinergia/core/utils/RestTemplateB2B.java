package it.csa.sinergia.core.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.csa.sinergia.utils.model.AuthInfoDTO;
import it.csa.sinergia.utils.model.FrameworkServerConfigDTO;
import it.csa.sinergia.utils.utils.BaseConstantsUrl;
import it.csa.sinergia.utils.utils.BaseRestTemplateB2B;
import it.csa.sinergia.utils.utils.RequestContext;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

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

    ObjectMapper objectMapper = new ObjectMapper();

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR}
     */
    @Autowired
    public RestTemplateB2B() {
        super();
    }

    @SneakyThrows
    @Override
    protected HttpHeaders getHttpHeaders(HttpHeaders requestHeaders, BaseConstantsUrl baseConstantsUrl) {
        if (requestHeaders == null) {
            requestHeaders = new HttpHeaders();
        }
        RequestContext context = RequestContext.getContext();
        String token = context.getHeaderParameter(ConstantsParameters.TOKEN);
        if (!ObjectUtils.isEmpty(token)) {
            requestHeaders.set(ConstantsParameters.TOKEN, token);
        }
        FrameworkServerConfigDTO frameworkServerConfig = context.getFrameworkServerConfig();
        if (frameworkServerConfig != null) {
            requestHeaders.set(FrameworkServerConfigDTO.class.getSimpleName(), objectMapper.writeValueAsString(frameworkServerConfig));
        }
        AuthInfoDTO authInfo = context.getAuthInfo();
        if (authInfo != null) {
            requestHeaders.set(AuthInfoDTO.class.getSimpleName(), objectMapper.writeValueAsString(authInfo));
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
            copyHeaderIfPresent(currentRequest, requestHeaders, HttpHeaders.AUTHORIZATION);
            copyHeaderIfPresent(currentRequest, requestHeaders, "x-internal-api-key");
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

}
