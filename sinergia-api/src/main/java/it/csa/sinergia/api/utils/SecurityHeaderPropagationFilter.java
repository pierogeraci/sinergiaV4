package it.csa.sinergia.api.utils;

import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

public class SecurityHeaderPropagationFilter extends OncePerRequestFilter {

    private final SecurityUtils securityUtils;

    public SecurityHeaderPropagationFilter(SecurityUtils securityUtils) {
        this.securityUtils = securityUtils;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws IOException, ServletException {
        try {
            Map<String, Object> userInfo = securityUtils.getCurrentUserInfo();

            setHeaderIfPresent(response, "x-role-id", request.getHeader("x-role-id"));
            setHeaderIfPresent(response, "x-group-id", request.getHeader("x-group-id"));
            setHeaderIfPresent(response, "x-profile-id", request.getHeader("x-profile-id"));
            setHeaderIfPresent(response, "x-tenant-id", request.getHeader("x-tenant-id"));
            setHeaderIfPresent(response, "x-username", request.getHeader("x-username"));
            setHeaderIfPresent(response, "x-session-key", request.getHeader("x-session-key"));
        } catch (Exception ignored) {
        }

        filterChain.doFilter(request, response);
    }

    private void setHeaderIfPresent(HttpServletResponse response, String name, Object value) {
        if (value != null) {
            response.setHeader(name, value.toString());
        }
    }
}
