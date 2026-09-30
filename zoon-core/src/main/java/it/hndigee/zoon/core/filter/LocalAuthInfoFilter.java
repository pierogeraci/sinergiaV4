package it.hndigee.zoon.core.filter;

import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In auth.mode=local popola RequestContext.authInfo a partire dall'header
 * x-user-id (jcrUUID utente) propagato da zoon-client, interrogando
 * l'endpoint interno di zoon-user-manager. Sostituisce il flusso legacy
 * (framework JCR) non disponibile in locale.
 */
@Slf4j
@Component
@Order(10)
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class LocalAuthInfoFilter implements Filter {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${headers.userid:x-user-id}")
    private String userIdHeader;

    @Value("${url.userManager}")
    private String userManagerBaseUrl;

    /** Cache per jcrUuid -> AuthInfoDTO (evita una chiamata per ogni request). */
    private final Map<String, AuthInfoDTO> cache = new ConcurrentHashMap<>();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String jcrUuid = httpRequest.getHeader(userIdHeader);
        if (jcrUuid != null && !jcrUuid.isBlank() && RequestContext.getContext().getAuthInfo() == null) {
            try {
                AuthInfoDTO authInfo = cache.computeIfAbsent(jcrUuid, this::fetchAuthInfo);
                if (authInfo != null) {
                    RequestContext.getContext().setAuthInfo(authInfo);
                }
            } catch (Exception ex) {
                log.warn("[LocalAuth] Impossibile recuperare AuthInfo per uuid {}: {}", jcrUuid, ex.getMessage());
            }
        }
        chain.doFilter(request, response);
    }

    private AuthInfoDTO fetchAuthInfo(String jcrUuid) {
        String base = userManagerBaseUrl.endsWith("/") ? userManagerBaseUrl : userManagerBaseUrl + "/";
        String url = base + "api/internal/local-auth/auth-info?jcrUuid=" + jcrUuid;
        return restTemplate.getForObject(url, AuthInfoDTO.class);
    }
}
