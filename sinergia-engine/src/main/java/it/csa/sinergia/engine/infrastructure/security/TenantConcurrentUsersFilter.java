package it.csa.sinergia.engine.infrastructure.security;

import it.csa.sinergia.engine.infrastructure.config.ConcurrentUsersProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class TenantConcurrentUsersFilter extends OncePerRequestFilter {
    private final TenantSessionsRegistry registry;
    private final ConcurrentUsersProperties props;
    private final SecurityUtils securityUtils;

    public TenantConcurrentUsersFilter(TenantSessionsRegistry registry, ConcurrentUsersProperties props, SecurityUtils securityUtils) {
        this.registry = registry;
        this.props = props;
        this.securityUtils = securityUtils;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken auth)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String tenantId = securityUtils.getRealmNameFromToken();
            String username = securityUtils.getUsernameFromToken();
            if (tenantId != null && username != null) {
                Jwt jwt = auth.getToken();
                Long exp = jwt.getExpiresAt() != null ? jwt.getExpiresAt().getEpochSecond() : null;

                int inactivitySeconds = props.getInactivitySecondsForTenant(tenantId);

                boolean isAlreadyActive = registry.users(tenantId, inactivitySeconds).contains(username);
                if (!isAlreadyActive) {
                    int max = props.getMaxForTenant(tenantId);
                    int current = registry.countDistinctUsers(tenantId, inactivitySeconds);
                    if (current >= max) {
                        response.setStatus(429);
                        response.setContentType("application/json");
                        response.getWriter().write("{\"error\":\"MAX_CONCURRENT_USERS_REACHED\",\"tenant\":\"" + tenantId + "\",\"limit\":" + max + "}");
                        return;
                    }
                }
                // Register or touch lastSeen for the user
                registry.registerOrTouch(tenantId, username, exp, inactivitySeconds);
            }
        } catch (Exception ignored) {
            // do not block if something goes wrong parsing token
        }
        logger.info("TenantConcurrentUsersFilter:");
        logger.info("  Tenant: " + securityUtils.getRealmNameFromToken());
        logger.info("  Username: " + securityUtils.getUsernameFromToken());
        logger.info("  ExpiresAt: " + auth.getToken().getExpiresAt());
        logger.info("  InactivitySeconds: " + props.getInactivitySecondsForTenant(securityUtils.getRealmNameFromToken()));
        logger.info("  MaxConcurrentUsers: " + props.getMaxForTenant(securityUtils.getRealmNameFromToken()));
        logger.info("  CurrentConcurrentUsers: " + registry.countDistinctUsers(securityUtils.getRealmNameFromToken()));
        filterChain.doFilter(request, response);
    }
}
