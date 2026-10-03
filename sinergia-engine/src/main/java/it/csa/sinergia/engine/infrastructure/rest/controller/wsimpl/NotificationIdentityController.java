package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Comparator;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.*;

/** Notification identity is resolved from live records, never from embedded profile snapshots. */
@RestController
@RequiredArgsConstructor
public class NotificationIdentityController {
    private final MongoDbAdapter<UserSinergiaDocument> users;
    private final MongoDbAdapter<ProfileDocument> profiles;
    private final SecurityUtils securityUtils;
    @org.springframework.beans.factory.annotation.Autowired
    private MongoDbAdapter<it.csa.sinergia.engine.infrastructure.persistence.entity.RoleSinergiaDocument> roles;
    @Value("${security.internal.api-key:}")
    private String internalApiKey;

    @GetMapping("/internal/notification-identity")
    public Map<String, String> resolve(HttpServletRequest request,
            @RequestParam(required = false) String recipient,
            @RequestParam(required = false) String sender) {
        String tenant;
        UserSinergiaDocument actor;
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) {
            tenant = securityUtils.getRealmNameFromToken();
            require(tenant != null && !tenant.isBlank(), HttpStatus.FORBIDDEN, "TENANT_REQUIRED");
            String requestedTenant = request.getHeader("x-tenant-id");
            require(requestedTenant == null || tenant.equals(requestedTenant), HttpStatus.FORBIDDEN, "TENANT_MISMATCH");
            actor = userBy("keycloakId", jwt.getToken().getSubject(), tenant);
            if (sender != null) {
                require(sender.equals(actor.getKeycloakId()) || sender.equals(actor.getId().toHexString()),
                        HttpStatus.FORBIDDEN, "SENDER_MISMATCH");
            }
        } else {
            // Only producers can use the service credential; it never grants mailbox read access.
            require(recipient != null && sender != null, HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED");
            String supplied = request.getHeader("x-internal-api-key");
            require(internalApiKey != null && !internalApiKey.isBlank() && supplied != null
                    && MessageDigest.isEqual(internalApiKey.getBytes(StandardCharsets.UTF_8),
                                             supplied.getBytes(StandardCharsets.UTF_8)),
                    HttpStatus.UNAUTHORIZED, "SERVICE_AUTHENTICATION_REQUIRED");
            tenant = request.getHeader("x-tenant-id");
            require(tenant != null && !tenant.isBlank(), HttpStatus.BAD_REQUEST, "TENANT_REQUIRED");
            actor = ObjectId.isValid(sender) ? userBy("_id", new ObjectId(sender), tenant)
                    : userBy("keycloakId", sender, tenant);
        }
        require(Boolean.TRUE.equals(actor.getEnabled()), HttpStatus.FORBIDDEN, "USER_DISABLED");
        String selected = recipient != null ? recipient : request.getHeader("x-profile-id");
        if (selected == null || selected.isBlank()) {
            if (actor.getDefaultProfile() != null && actor.getDefaultProfile().getId() != null) {
                selected = actor.getDefaultProfile().getId().toHexString();
            } else {
                selected = profiles.findDocumentListByFieldEqualsTo("userId", actor.getId(), tenant,
                        ZOON_PROFILE_COLLECTION, ProfileDocument.class).stream()
                        .filter(p -> Boolean.TRUE.equals(p.getEnabled()) && p.getId() != null)
                        .map(p -> p.getId().toHexString()).sorted(Comparator.naturalOrder()).findFirst()
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "ACTIVE_PROFILE_REQUIRED"));
            }
        }
        require(ObjectId.isValid(selected), HttpStatus.BAD_REQUEST, "INVALID_PROFILE_ID");
        ProfileDocument profile = profiles.findDocumentByFieldEqualsTo("_id", new ObjectId(selected),
                tenant, ZOON_PROFILE_COLLECTION, ProfileDocument.class)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "PROFILE_UNAVAILABLE"));
        require(Boolean.TRUE.equals(profile.getEnabled()), HttpStatus.FORBIDDEN, "PROFILE_DISABLED");
        UserSinergiaDocument owner = userBy("_id", profile.getUserId(), tenant);
        require(Boolean.TRUE.equals(owner.getEnabled()), HttpStatus.FORBIDDEN, "PROFILE_OWNER_DISABLED");
        if (recipient == null) {
            require(actor.getId().equals(profile.getUserId()), HttpStatus.FORBIDDEN, "PROFILE_NOT_OWNED");
        }
        Map<String, String> result = new java.util.HashMap<>(Map.of("tenantId", tenant,
                "profileId", profile.getId().toHexString(), "userId", actor.getKeycloakId()));
        if (profile.getRoleId() != null) {
            var role = roles.findDocumentByFieldEqualsTo("_id", profile.getRoleId(), tenant,
                    ZOON_ROLE_COLLECTION, it.csa.sinergia.engine.infrastructure.persistence.entity.RoleSinergiaDocument.class)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "PROFILE_ROLE_UNAVAILABLE"));
            require(Boolean.TRUE.equals(role.getEnabled()), HttpStatus.FORBIDDEN, "PROFILE_ROLE_DISABLED");
            result.put("roleId", profile.getRoleId().toHexString());
            if (role.getAssociatedGroupId() != null) result.put("groupId", role.getAssociatedGroupId());
        }
        if (actor.getUsername() != null) result.put("username", actor.getUsername());
        return result;
    }

    private UserSinergiaDocument userBy(String field, Object value, String tenant) {
        require(value != null, HttpStatus.FORBIDDEN, "USER_UNAVAILABLE");
        return users.findDocumentByFieldEqualsTo(field, value, tenant, ZOON_USER_COLLECTION,
                UserSinergiaDocument.class).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN, "USER_UNAVAILABLE"));
    }

    private static void require(boolean valid, HttpStatus status, String reason) {
        if (!valid) throw new ResponseStatusException(status, reason);
    }
}