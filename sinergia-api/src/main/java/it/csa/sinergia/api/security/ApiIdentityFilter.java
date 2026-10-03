package it.csa.sinergia.api.security;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.*;

public class ApiIdentityFilter extends OncePerRequestFilter {
    private final ExternalIdentityService identities;
    public ApiIdentityFilter(ExternalIdentityService identities) { this.identities = identities; }

    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith("/v1/api/")
                || ("POST".equals(request.getMethod())
                    && "/v1/api/authenticate/login/".equals(request.getServletPath()));
    }

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                              FilterChain chain) throws ServletException, IOException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken)) {
            ApiAccessFailure.write(response, 401, "AUTHENTICATION_REQUIRED");
            return;
        }
        var jwt = ((JwtAuthenticationToken) authentication).getToken();
        final Map<String, String> canonical = new LinkedHashMap<>();
        try {
            String boundProfile = (String) request.getAttribute(IntegrationKeyFilter.PROFILE_ATTRIBUTE);
            if (jwt.hasClaim("integration_key_id") && boundProfile == null)
                throw new ApiAccessFailure(401, "INTEGRATION_KEY_REQUIRED");
            if (boundProfile != null) check(request, "x-profile-id", boundProfile);
            check(request, "x-tenant-id", jwt.getClaimAsString("realm"));
            check(request, "x-username", jwt.getClaimAsString("preferred_username"));
            Map<String, String> scope = identities.resolve(jwt,
                    boundProfile == null ? request.getHeader("x-profile-id") : boundProfile);
            if (boundProfile != null && !boundProfile.equals(scope.get("profileId")))
                throw new ApiAccessFailure(403, "IDENTITY_MISMATCH");
            Map<String, String> fields = Map.of("x-tenant-id", "tenantId", "x-username", "username",
                    "x-profile-id", "profileId", "x-role-id", "roleId", "x-group-id", "groupId");
            for (Map.Entry<String, String> entry : fields.entrySet()) {
                String value = scope.get(entry.getValue());
                if (value == null || value.isBlank()) throw new ApiAccessFailure(403, "IDENTITY_INCOMPLETE");
                check(request, entry.getKey(), value);
                canonical.put(entry.getKey(), value);
            }
            if ("PUT".equals(request.getMethod())
                    && request.getServletPath().equals("/v1/api/users/profiles/currentlyUsed/")) {
                String target = request.getHeader("jcrUUID");
                if (target == null || target.isBlank()) throw new ApiAccessFailure(400, "PROFILE_REQUIRED");
                identities.resolve(jwt, target);
            }
        } catch (ApiAccessFailure ex) {
            ApiAccessFailure.write(response, ex.getStatus(), ex.getMessage());
            return;
        }
        // Legacy session hints must not select another principal downstream.
        canonical.put("keysession", null);
        canonical.put("x-api-key", null);
        canonical.put("keyapi", null);
        canonical.put("x-session-key", null);
        canonical.put("domainurl", null);
        canonical.put("token", "Bearer " + jwt.getTokenValue());
        chain.doFilter(new HttpServletRequestWrapper(request) {
            @Override public String getHeader(String name) {
                String key = name.toLowerCase(Locale.ROOT);
                return canonical.containsKey(key) ? canonical.get(key) : super.getHeader(name);
            }
            @Override public Enumeration<String> getHeaders(String name) {
                String key = name.toLowerCase(Locale.ROOT);
                if (!canonical.containsKey(key)) return super.getHeaders(name);
                String value = canonical.get(key);
                return Collections.enumeration(value == null ? List.of() : List.of(value));
            }
            @Override public Enumeration<String> getHeaderNames() {
                Set<String> names = new LinkedHashSet<>();
                Collections.list(super.getHeaderNames()).stream()
                        .filter(n -> !canonical.containsKey(n.toLowerCase(Locale.ROOT))).forEach(names::add);
                canonical.forEach((k, v) -> { if (v != null) names.add(k); });
                return Collections.enumeration(names);
            }
        }, response);
    }

    private void check(HttpServletRequest request, String name, String expected) {
        Enumeration<String> values = request.getHeaders(name);
        while (values.hasMoreElements()) {
            if (!Objects.equals(expected, values.nextElement()))
                throw new ApiAccessFailure(403, "IDENTITY_HEADER_MISMATCH");
        }
    }
}