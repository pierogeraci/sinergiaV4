package it.csa.sinergia.engine.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class SecurityUtils {

    @Value("${keycloak.realm-claim-name}")
    private String realmClaimName;

    @Value("${keycloak.group-claim-name}")
    private String groupClaimName;

    @Value("${keycloak.role-claim-name}")
    private String rolelaimName;

    @Value("${keycloak.keycloak-claim-name}")
    private String keycloakIdClaimName;

    @Value("${keycloak.username-claim-name}")
    private String usernameClaimName;

    @Value("${keycloak.email-claim-name}")
    private String emailClaimName;

    @Value("${keycloak.fullname-claim-name}")
    private String fullNameClaimName;

    @Value("${keycloak.profile-roles-claim}")
    private String profileRolesClaim;

    //recupero il realm dal token
    public String getRealmNameFromToken() {
        JwtAuthenticationToken authToken = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();

        if (authToken == null || authToken.getToken() == null) {
            throw new IllegalStateException("Token JWT non disponibile!");
        }
        return authToken.getToken().getClaims().get(realmClaimName).toString();
    }

    /**
     * Returns the username using the configured claim name, with sensible Keycloak fallbacks.
     * Order: configured usernameClaimName -> preferred_username -> username -> email -> sub
     */
    public String getUsernameFromToken() {
        JwtAuthenticationToken authToken = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();
        if (authToken == null || authToken.getToken() == null) {
            throw new IllegalStateException("Token JWT not available!");
        }
        Jwt jwt = authToken.getToken();
        Map<String, Object> claims = jwt.getClaims();

        Object value = null;
        if (usernameClaimName != null) {
            value = claims.get(usernameClaimName);
        }
        if (value == null) value = claims.get("preferred_username");
        if (value == null) value = claims.get("username");
        if (value == null) value = claims.get(emailClaimName != null ? emailClaimName : "email");
        if (value == null) value = claims.get(keycloakIdClaimName != null ? keycloakIdClaimName : "sub");
        return value != null ? value.toString() : null;
    }

    /**
     * Identificativo stabile dell'utente autenticato. Per Keycloak e per il
     * JWT locale corrisponde al valore persistito come keycloakId nell'IDM
     * applicativo; non dipende quindi da nome, e-mail o claim facoltativi.
     */
    public String getSubjectFromToken() {
        JwtAuthenticationToken authToken = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();
        if (authToken == null || authToken.getToken() == null) {
            throw new IllegalStateException("Token JWT non disponibile!");
        }
        return authToken.getToken().getSubject();
    }

    public List<String> getGroupsListFromToken() {
        JwtAuthenticationToken authToken = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();

        if (authToken == null || authToken.getToken() == null) {
            throw new IllegalStateException("Token JWT non disponibile!");
        }
        Map<String, Object> claims = authToken.getToken().getClaims();

        List<String> kcUserGroup = (List<String>) claims.get(groupClaimName);

        if (kcUserGroup == null || kcUserGroup.isEmpty()) {
            return new ArrayList<>(); // Restituisce una lista vuota se non ci sono gruppi
        }

        //verificare se il token contiene il campo "groups" o vada configurato lato keycloak il claim
        return kcUserGroup.stream()
                .map(group -> {
                    String cleaned = group.startsWith("/") ? group.substring(1) : group;
                    String[] parts = cleaned.split("/");
                    return parts[parts.length - 1];
                })
                .toList();
    }

    public List<String> getRoleListFromToken() {
        JwtAuthenticationToken authToken = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();

        if (authToken == null || authToken.getToken() == null) {
            throw new IllegalStateException("Token JWT non disponibile!");
        }
        Map<String, Object> claims = authToken.getToken().getClaims();

        //verificare se il token contiene il campo "role" o vada configurato lato keycloak il claim
        return (List<String>) claims.get(rolelaimName);

    }

    // FIX (Piero Geraci): getRoleListFromToken legge il claim "roles" (role-claim-name), non i
    // ruoli di profilo. Questo metodo espone il claim configurato in profile-roles-claim
    // ("profile-roles"), usato per i controlli di autorizzazione admin.
    @SuppressWarnings("unchecked")
    public List<String> getProfileRolesFromToken() {
        JwtAuthenticationToken authToken = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();
        if (authToken == null || authToken.getToken() == null) {
            throw new IllegalStateException("Token JWT non disponibile!");
        }
        Object claim = authToken.getToken().getClaims().get(profileRolesClaim);
        if (claim instanceof List) {
            return ((List<Object>) claim).stream().map(String::valueOf).toList();
        }
        return List.of();
    }

    public Map<String, Object> getCurrentUserInfo() {
        JwtAuthenticationToken authToken = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();

        if (authToken == null || authToken.getToken() == null) {
            throw new IllegalStateException("Token JWT not available!");
        }

        Jwt jwt = authToken.getToken();
        Map<String, Object> claims = jwt.getClaims();

        // You can return specific fields or the entire claim map
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put(usernameClaimName, claims.get(usernameClaimName)); // often available
        userInfo.put(emailClaimName, claims.get(emailClaimName));
        userInfo.put(fullNameClaimName, claims.get(fullNameClaimName));
        userInfo.put(keycloakIdClaimName, claims.get(keycloakIdClaimName)); // subject ID
        userInfo.put(groupClaimName, claims.get(groupClaimName)); // if groups are configured
        userInfo.put(rolelaimName, claims.get(rolelaimName)); // if groups are configured
        userInfo.put(profileRolesClaim, claims.get(profileRolesClaim));
        return userInfo;
    }
}
