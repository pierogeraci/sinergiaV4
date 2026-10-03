package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_PROFILE_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_USER_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.X_TENANT_ID;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.X_USERNAME;

/**
 * Endpoint /ws-impl/auth/** consumati da zoon-user-manager (B2B):
 * - GET /auth/users/profiles : profili dell'utente corrente
 * - PUT /auth/profiles       : imposta il profilo corrente (defaultProfile)
 */
@Slf4j
@RestController
@RequestMapping("/ws-impl")
@Tag(name = "Auth User Controller", description = "Profili dell'utente autenticato")
@RequiredArgsConstructor
public class AuthUserController {

    private final MongoDbAdapter<UserSinergiaDocument> userAdapter;
    private final MongoDbAdapter<ProfileDocument> profileAdapter;

    @GetMapping("/auth/users/profiles")
    @Operation(summary = "Profili dell'utente corrente", description = "Restituisce la lista dei profili abilitati dell'utente corrente")
    public List<Map<String, Object>> getUserProfiles(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_USERNAME) String currentUser) {
        UserSinergiaDocument user = findUser(currentUser, tenantId);
        List<ProfileDocument> profiles = collectProfiles(user, tenantId);
        String defaultProfileId = user.getDefaultProfile() != null && user.getDefaultProfile().getId() != null
                ? user.getDefaultProfile().getId().toHexString() : null;
        List<Map<String, Object>> result = new ArrayList<>();
        for (ProfileDocument p : profiles) {
            String id = p.getId() != null ? p.getId().toHexString() : null;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("jcrUUID", id);
            m.put("name", p.getName());
            m.put("label", p.getLabel());
            m.put("roleName", p.getRoleName());
            m.put("userFullName", p.getUserFullName());
            m.put("email", p.getEmail());
            m.put("enabled", p.getEnabled());
            m.put("current", id != null && id.equals(defaultProfileId));
            result.add(m);
        }
        return result;
    }

    @PutMapping("/auth/profiles")
    @Operation(summary = "Imposta il profilo corrente", description = "Imposta il profilo corrente (defaultProfile) dell'utente")
    public Boolean setCurrentProfile(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam("jcrUUID") String jcrUUID) {
        UserSinergiaDocument user = findUser(currentUser, tenantId);
        ProfileDocument target = collectProfiles(user, tenantId).stream()
                .filter(p -> p.getId() != null && p.getId().toHexString().equals(jcrUUID))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Profilo " + jcrUUID + " non trovato per l'utente " + currentUser));
        user.setDefaultProfile(target);
        userAdapter.update(user, tenantId, ZOON_USER_COLLECTION);
        log.info("[AuthUser] defaultProfile di {}@{} impostato a {}", currentUser, tenantId, jcrUUID);
        return Boolean.TRUE;
    }

    private UserSinergiaDocument findUser(String username, String tenantId) {
        Optional<UserSinergiaDocument> userOpt = userAdapter.findDocumentByFieldEqualsTo(
                "username", username, tenantId, ZOON_USER_COLLECTION, UserSinergiaDocument.class);
        return userOpt.orElseThrow(() ->
                new IllegalArgumentException("Utente " + username + " non trovato nel tenant " + tenantId));
    }

    /** Unione (senza duplicati per id) dei profili embedded nell'utente e di quelli in ProfileCollection. */
    private List<ProfileDocument> collectProfiles(UserSinergiaDocument user, String tenantId) {
        Set<String> seen = new LinkedHashSet<>();
        List<ProfileDocument> result = new ArrayList<>();
        List<ProfileDocument> fromCollection = user.getId() != null
                ? profileAdapter.findDocumentListByFieldEqualsTo("userId", user.getId(), tenantId, ZOON_PROFILE_COLLECTION, ProfileDocument.class)
                : List.of();
        for (List<ProfileDocument> source : List.of(
                fromCollection,
                user.getProfileList() != null ? user.getProfileList() : List.<ProfileDocument>of())) {
            for (ProfileDocument p : source) {
                if (p == null || Boolean.FALSE.equals(p.getEnabled())) {
                    continue;
                }
                String key = p.getId() != null ? p.getId().toHexString() : ("name:" + p.getName());
                if (seen.add(key)) {
                    result.add(p);
                }
            }
        }
        return result;
    }
}
