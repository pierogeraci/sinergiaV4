package it.hndigee.zoon.log.manager.utils;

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

            setHeaderIfPresent(response, "x-role-id", userInfo.get("role"));
            setHeaderIfPresent(response, "x-group-id", userInfo.get("group"));
            setHeaderIfPresent(response, "x-profile-id", userInfo.get("profile"));
            setHeaderIfPresent(response, "x-tenant-id", userInfo.get("realm"));
            setHeaderIfPresent(response, "x-username", userInfo.get("preferred_username"));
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
