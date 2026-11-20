package it.csa.sinergia.clientapi.security;

import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;

/**
 * Ogni chiamata a /v1/** richiede esattamente una chiave {@code X-API-Key}. L'identità passata
 * all'engine è solo quella risolta dalla chiave: gli header di identità del chiamante non vengono
 * mai inoltrati.
 */
public class IntegrationKeyFilter extends OncePerRequestFilter {
    private final IntegrationCredentials credentials;
    private final InternalTokenIssuer issuer;
    private final EngineIdentityService identities;

    public IntegrationKeyFilter(IntegrationCredentials credentials, InternalTokenIssuer issuer,
                                EngineIdentityService identities) {
        this.credentials = credentials;
        this.issuer = issuer;
        this.identities = identities;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Il servlet path è già decodificato e normalizzato dal container, come nel routing MVC.
        String path = request.getServletPath();
        return !(path.equals("/v1") || path.startsWith("/v1/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            String key = request.getHeader("X-API-Key");
            if (key == null) throw new ApiAccessFailure(401, "INTEGRATION_KEY_REQUIRED");
            if (request.getHeader("Authorization") != null
                    || Collections.list(request.getHeaders("X-API-Key")).size() != 1)
                throw new ApiAccessFailure(401, "AMBIGUOUS_CREDENTIALS");
            // MVC accetta i percorsi anche senza barra finale: il permesso deve valere per entrambi.
            String path = request.getServletPath().endsWith("/")
                    ? request.getServletPath() : request.getServletPath() + "/";
            IntegrationCredentials.Credential credential =
                    credentials.authenticate(key, request.getMethod(), path);
            CallerIdentity identity = identities.resolve(credential, issuer.issue(credential));
            request.setAttribute(CallerIdentity.ATTRIBUTE, identity);
        } catch (ApiAccessFailure ex) {
            ApiAccessFailure.write(response, ex.getStatus(), ex.getMessage());
            return;
        }
        chain.doFilter(request, response);
    }
}
