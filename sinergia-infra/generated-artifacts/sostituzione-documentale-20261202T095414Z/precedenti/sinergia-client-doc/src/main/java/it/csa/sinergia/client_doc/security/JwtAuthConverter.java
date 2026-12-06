package it.csa.sinergia.client_doc.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class JwtAuthConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private static final String REALM_ACCESS = "realm_access";
    private static final String ROLES = "roles";
    private static final String RESOURCE_ACCESS = "resource_access";
    // Prefisso per i ruoli (configurabile esternamente)
    private static final String ROLE_PREFIX = "ROLE_";
    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<SimpleGrantedAuthority> authorities = extractAuthorities(jwt);
        return new JwtAuthenticationToken(jwt, authorities);
    }

    private Collection<SimpleGrantedAuthority> extractAuthorities(Jwt jwt) {
        List<String> roles = new ArrayList<>();

        // --- Realm roles ---
        Map<String, Object> realmAccess = jwt.getClaim(REALM_ACCESS);
        if (realmAccess != null && realmAccess.get(ROLES) instanceof List<?>) {
            List<?> realmRoles = (List<?>) realmAccess.get(ROLES);
            for (Object role : realmRoles) {
                if (role instanceof String) {
                    roles.add((String) role);
                }
            }
        }

        // --- Client roles ---
        Map<String, Object> resourceAccess = jwt.getClaim(RESOURCE_ACCESS);
        String clientId = jwt.getClaimAsString(IdTokenClaimNames.AZP); // authorized party (client)
        if (resourceAccess != null && resourceAccess.get(clientId) instanceof Map) {
            Map<?, ?> clientAccess = (Map<?, ?>) resourceAccess.get(clientId);
            Object clientRoles = clientAccess.get(ROLES);
            if (clientRoles instanceof List<?>) {
                List<?> crList = (List<?>) clientRoles;
                for (Object role : crList) {
                    if (role instanceof String) {
                        roles.add((String) role);
                    }
                }
            }
        }

        // --- Rimuovi duplicati ed esponi come authorities ---
        return roles.stream()
                .distinct()
                .map(role -> new SimpleGrantedAuthority(ROLE_PREFIX + role)).collect(Collectors.toList());
    }
}
