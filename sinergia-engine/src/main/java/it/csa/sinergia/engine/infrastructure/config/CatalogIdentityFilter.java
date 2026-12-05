package it.csa.sinergia.engine.infrastructure.config;

import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RoleSinergiaDocument;
import it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.NotificationIdentityController;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.util.*;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_ROLE_COLLECTION;

/** Resolve catalog ACE inputs from authenticated ownership, never browser role/group headers. */
@Component
@Order(6)
@RequiredArgsConstructor
public class CatalogIdentityFilter extends OncePerRequestFilter {
    private final NotificationIdentityController identity;
    private final MongoDbAdapter<RoleSinergiaDocument> roles;

    public static boolean isCatalog(String path) {
        return Set.of("/ws-impl/entitiesCustomList/profile", "/ws-impl/entities/searchable/profile",
                        "/ws-impl/entities/reference-search/profile")
                .contains(path.replaceAll("/+$", ""));
    }
    public static boolean requiresVerifiedIdentity(String path) {
        return isCatalog(path)
                || path.startsWith("/ws-impl/item/hierarchy/breadcrumb/");
    }
    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        return !requiresVerifiedIdentity(request.getServletPath());
    }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        Map<String, String> headers;
        try {
            Map<String, String> scope = identity.resolve(request, null, null);
            String roleId = scope.get("roleId");
            if (roleId == null || !ObjectId.isValid(roleId))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "PROFILE_ROLE_REQUIRED");
            RoleSinergiaDocument role = roles.findDocumentByFieldEqualsTo("_id", new ObjectId(roleId),
                    scope.get("tenantId"), ZOON_ROLE_COLLECTION, RoleSinergiaDocument.class)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "PROFILE_ROLE_UNAVAILABLE"));
            if (!Boolean.TRUE.equals(role.getEnabled()) || role.getAssociatedGroupId() == null)
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "PROFILE_ROLE_DISABLED");
            headers = Map.of("x-tenant-id", scope.get("tenantId"), "x-profile-id", scope.get("profileId"),
                    "x-role-id", roleId, "x-group-id", role.getAssociatedGroupId(), "x-username", scope.get("username"));
        } catch (ResponseStatusException ex) {
            response.setStatus(ex.getStatusCode().value());
            response.setContentType("application/json");
            response.getWriter().write(isCatalog(request.getServletPath())
                    ? "{\"message\":\"CATALOG_IDENTITY_REJECTED\"}"
                    : "{\"message\":\"BREADCRUMB_IDENTITY_REJECTED\"}");
            return;
        }
        chain.doFilter(new HttpServletRequestWrapper(request) {
            @Override public String getHeader(String name) {
                return headers.getOrDefault(name.toLowerCase(Locale.ROOT), super.getHeader(name));
            }
            @Override public Enumeration<String> getHeaders(String name) {
                return headers.containsKey(name.toLowerCase(Locale.ROOT))
                        ? Collections.enumeration(List.of(getHeader(name))) : super.getHeaders(name);
            }
            @Override public Enumeration<String> getHeaderNames() {
                Set<String> names = new LinkedHashSet<>(Collections.list(super.getHeaderNames()));
                names.addAll(headers.keySet()); return Collections.enumeration(names);
            }
        }, response);
    }
}