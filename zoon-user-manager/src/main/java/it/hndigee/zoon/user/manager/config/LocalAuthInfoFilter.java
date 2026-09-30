package it.hndigee.zoon.user.manager.config;

import it.hndigee.zoon.user.manager.services.LocalAuthService;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

/**
 * In auth.mode=local popola RequestContext.authInfo dall'header x-user-id
 * (jcrUUID utente) interrogando direttamente il database locale.
 */
@Slf4j
@Component
@Order(10)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class LocalAuthInfoFilter implements Filter {

    private final LocalAuthService localAuthService;

    @Value("${headers.userid:x-user-id}")
    private String userIdHeader;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String jcrUuid = httpRequest.getHeader(userIdHeader);
        if (jcrUuid != null && !jcrUuid.isBlank() && RequestContext.getContext().getAuthInfo() == null) {
            try {
                AuthInfoDTO authInfo = localAuthService.getAuthInfo(jcrUuid);
                if (authInfo != null) {
                    RequestContext.getContext().setAuthInfo(authInfo);
                }
            } catch (Exception ex) {
                log.warn("[LocalAuth] Impossibile recuperare AuthInfo per uuid {}: {}", jcrUuid, ex.getMessage());
            }
        }
        chain.doFilter(request, response);
    }
}
