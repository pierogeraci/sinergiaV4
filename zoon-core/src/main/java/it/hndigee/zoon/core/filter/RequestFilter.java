package it.hndigee.zoon.core.filter;

import it.hndigee.zoon.core.services.ConfigService;
import it.hndigee.zoon.core.utils.ApplicationContextUtils;
import it.hndigee.zoon.core.utils.ConstantsDoc;
import it.hndigee.zoon.core.utils.ConstantsParameters;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.stereotype.Component;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Component
public class RequestFilter implements Filter {

    private List<FrameworkServerConfigDTO> frameworkServerConfigDTOList = new ArrayList<>();

    @org.springframework.beans.factory.annotation.Value("${auth.mode:keycloak}")
    private String authMode;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpServletRequest = (HttpServletRequest) request;
        FrameworkServerConfigDTO frameworkServerConfigDTO = loadFrameworkConfig(httpServletRequest);
        setRequestContext(httpServletRequest, frameworkServerConfigDTO);
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }

    @Override
    public void init(FilterConfig arg0) {
    }

    private FrameworkServerConfigDTO loadFrameworkConfig(HttpServletRequest httpServletRequest) {
        String domainUrl = httpServletRequest.getHeader(ConstantsParameters.DOMAIN_URL);
        String stringIdOrganization = httpServletRequest.getHeader(ConstantsParameters.ID_ORGANIZATION);
        Long idOrganization = stringIdOrganization != null ? Long.valueOf(stringIdOrganization) : null;
        FrameworkServerConfigDTO frameworkConfig = getFrameworkConfig(domainUrl, idOrganization);
        if (frameworkConfig == null) {
            ConfigService configService = ApplicationContextUtils.getApplicationContext().getBean(ConfigService.class);
            frameworkServerConfigDTOList = configService.getAllFrameworkServerConfig();
            frameworkConfig = getFrameworkConfig(domainUrl, idOrganization);
        }
        if (frameworkConfig == null && "local".equalsIgnoreCase(authMode) && !frameworkServerConfigDTOList.isEmpty()) {
            // In auth.mode=local non c'è un dominio pubblico che faccia match:
            // si usa la prima configurazione disponibile.
            frameworkConfig = frameworkServerConfigDTOList.get(0);
        }
        return frameworkConfig;
    }

    private FrameworkServerConfigDTO getFrameworkConfig(String domainUrl, Long idOrganization) {
        return frameworkServerConfigDTOList.stream().filter(elem -> elem.getDomainUrl().equals(domainUrl) || elem.getIdOrganization().equals(idOrganization)).findFirst().orElse(null);
    }

    private void setRequestContext(HttpServletRequest httpServletRequest, FrameworkServerConfigDTO frameworkServerConfigDTO) {
        RequestContext context = RequestContext.getContext();
        context.setHeaderParameter(ConstantsParameters.TOKEN, httpServletRequest.getHeader(ConstantsParameters.TOKEN));
        context.setHeaderParameter(ConstantsParameters.KEY_SESSION, httpServletRequest.getHeader(ConstantsParameters.KEY_SESSION));
        context.setHeaderParameter(ConstantsParameters.ZOON_CLIENT, httpServletRequest.getHeader(ConstantsParameters.ZOON_CLIENT));
        context.setFrameworkServerConfig(frameworkServerConfigDTO);
    }

    private void logCallRest(HttpServletRequest httpServletRequest) {
        try {
            List<String> logList = new ArrayList<>();
            String method = httpServletRequest.getMethod();
            logList.add("[METHOD: " + method + "]");
            logList.add("[RequestURI: " + httpServletRequest.getRequestURI() + "]");
            logList.add("[IP: " + httpServletRequest.getHeader("X-Forwarded-For") + "]");
            Enumeration<String> headerNames = httpServletRequest.getHeaderNames();
            List<String> logHeaderList = new ArrayList<>();
            if (headerNames != null) {
                while (headerNames.hasMoreElements()) {
                    String headerNameParameter = headerNames.nextElement();
                    String headerValueParameter = httpServletRequest.getHeader(headerNameParameter);
                    logHeaderList.add("(" + headerNameParameter + ": " + headerValueParameter + ")");
                }
            }
            logList.add("[HeaderParameters: " + String.join(",", logHeaderList) + "]");

            Enumeration<String> parameterNames = httpServletRequest.getParameterNames();
            List<String> logParameterList = new ArrayList<>();
            if (parameterNames != null) {
                while (parameterNames.hasMoreElements()) {
                    String queryNameParameter = parameterNames.nextElement();
                    String queryValueParameter = httpServletRequest.getParameter(queryNameParameter);
                    logParameterList.add("(" + queryNameParameter + ": " + queryValueParameter + ")");
                }
            }
            logList.add("[QueryParameters: " + String.join(",", logParameterList) + "]");

            logList.add("[Body: " + IOUtils.toString(httpServletRequest.getReader()) + "]");
            String logDetails = String.join(",", logList);
            log.info(logDetails);
        } catch (Exception ignored) {
        }
    }

}
