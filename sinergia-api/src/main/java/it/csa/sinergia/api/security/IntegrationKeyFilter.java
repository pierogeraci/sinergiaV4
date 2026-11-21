package it.csa.sinergia.api.security;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.Collections;

public class IntegrationKeyFilter extends OncePerRequestFilter {
    static final String PROFILE_ATTRIBUTE = IntegrationKeyFilter.class.getName() + ".profile";
    /** Rule name granted to the key for this request (set only on the rule endpoint). */
    public static final String GRANTED_RULE_ATTRIBUTE = IntegrationKeyFilter.class.getName() + ".rule";
    /** Credential of the key, kept to mint the delegation forwarded to the engine (rule endpoint only). */
    public static final String CREDENTIAL_ATTRIBUTE = IntegrationKeyFilter.class.getName() + ".credential";
    private final IntegrationCredentials credentials;
    private final IntegrationTokenIssuer issuer;
    public IntegrationKeyFilter(IntegrationCredentials credentials, IntegrationTokenIssuer issuer) {
        this.credentials = credentials;
        this.issuer = issuer;
    }

    @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String key = req.getHeader("X-API-Key");
        if (key == null) { chain.doFilter(req, res); return; }
        try {
            if (req.getHeader("Authorization") != null || req.getHeader("keyApi") != null
                    || req.getHeader("KeySession") != null
                    || Collections.list(req.getHeaders("X-API-Key")).size() != 1)
                throw new ApiAccessFailure(401, "AMBIGUOUS_CREDENTIALS");
            IntegrationCredentials.Credential credential =
                    credentials.authenticate(key, req.getMethod(), req.getServletPath());
            req.setAttribute(PROFILE_ATTRIBUTE, credential.profileId);
            String rule = IntegrationCredentials.ruleName(req.getServletPath());
            if (rule != null) {
                req.setAttribute(GRANTED_RULE_ATTRIBUTE, rule);
                req.setAttribute(CREDENTIAL_ATTRIBUTE, credential);
            }
            SecurityContextHolder.getContext().setAuthentication(
                    new JwtAuthenticationToken(issuer.issue(credential), java.util.List.of()));
        } catch (ApiAccessFailure ex) {
            ApiAccessFailure.write(res, ex.getStatus(), ex.getMessage());
            return;
        }
        try { chain.doFilter(req, res); }
        finally { SecurityContextHolder.clearContext(); }
    }
}