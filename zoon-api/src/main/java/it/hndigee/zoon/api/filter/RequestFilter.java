package it.hndigee.zoon.api.filter;

import it.hndigee.zoon.api.config.ConfigApiProperties;
import it.hndigee.zoon.api.controllers.AuthenticationController;
import it.hndigee.zoon.api.utils.ConstantsDoc;
import it.hndigee.zoon.api.utils.ConstantsParameters;
import it.hndigee.zoon.zoon_utils.exceptions.ConflictException;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.context.support.WebApplicationContextUtils;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
public class RequestFilter implements Filter {

    @SneakyThrows
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) {
        HttpServletRequest httpServletRequest = (HttpServletRequest) request;
        setRequestContext(httpServletRequest);
        String keyApi = httpServletRequest.getHeader(ConstantsParameters.KEY_API);
        String token = loginForKeyApiRest(keyApi, httpServletRequest);
        if (token != null) {
            RequestContext.getContext().setHeaderParameter(ConstantsParameters.TOKEN, token);
        }
        chain.doFilter(httpServletRequest, response);
        logoutForKeyApiRest(token, httpServletRequest);
    }

    @Override
    public void destroy() {
    }

    @Override
    public void init(FilterConfig arg0) {
    }

    private String loginForKeyApiRest(String keyApi, HttpServletRequest httpServletRequest) throws InterruptedException {
        boolean isHL7 = httpServletRequest.getRequestURI().endsWith(ConstantsParameters.END_WITH_HL7);
        if ((!StringUtils.isEmpty(keyApi) && StringUtils.isEmpty(httpServletRequest.getHeader(ConstantsParameters.HEADER_TOKEN))) || isHL7) {
            ConfigApiProperties configApiProperties = Objects.requireNonNull(WebApplicationContextUtils.getWebApplicationContext(httpServletRequest.getSession().getServletContext())).getBean(ConfigApiProperties.class);
            boolean isActiveRest = configApiProperties.getActiveRest().stream().anyMatch(elem -> httpServletRequest.getRequestURI().endsWith(elem));
            if (isActiveRest && (isHL7 || keyApi.equals(configApiProperties.getKey()))) {
                AuthenticationController authenticationController = Objects.requireNonNull(WebApplicationContextUtils.getWebApplicationContext(httpServletRequest.getSession().getServletContext())).getBean(AuthenticationController.class);
                UserAuthDTO userAuthDTO = new UserAuthDTO();
                userAuthDTO.setUsername(configApiProperties.getUsername());
                userAuthDTO.setPassword(configApiProperties.getPassword());
                userAuthDTO.setLanguage(Multilingual.IT);
                while (true) {
                    try {
                        return (String) authenticationController.userLogin(configApiProperties.getDomainUrl(), userAuthDTO).getBody().getData();
                    } catch (ConflictException ex) {
                        TimeUnit.MILLISECONDS.sleep(200);
                    }
                }
            } else {
                return null;
            }
        }
        return null;
    }

    private void logoutForKeyApiRest(String token, HttpServletRequest httpServletRequest) {
        if (token != null) {
            try {
                AuthenticationController authenticationController = Objects.requireNonNull(WebApplicationContextUtils.getWebApplicationContext(httpServletRequest.getSession().getServletContext())).getBean(AuthenticationController.class);
                authenticationController.userLogoutByToken();
            } catch (Exception ignored) {
            }
        }
    }

    private void setRequestContext(HttpServletRequest httpServletRequest) {
        RequestContext context = RequestContext.getContext();
        context.setHeaderParameter(ConstantsParameters.TOKEN, httpServletRequest.getHeader(ConstantsParameters.HEADER_TOKEN));
        context.setHeaderParameter(ConstantsParameters.KEY_SESSION, httpServletRequest.getHeader(ConstantsParameters.HEADER_KEY_SESSION));
        context.setHeaderParameter(ConstantsParameters.BASE_URL, httpServletRequest.getHeader(ConstantsParameters.ORIGIN));
        context.setHeaderParameter(ConstantsParameters.DOMAIN_URL, httpServletRequest.getHeader(ConstantsParameters.DOMAIN_URL));
    }

}
