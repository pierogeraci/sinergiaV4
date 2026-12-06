package it.csa.sinergia.engine.infrastructure.security;

import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_PROFILE_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_USER_COLLECTION;

/**
 * Deriva i profile-roles dell'utente per il login locale (auth.mode=local)
 * dai profili applicativi realmente persistiti in MongoDB (UserCollection /
 * ProfileCollection), invece di usare una lista statica di utenti admin.
 *
 * Restituisce l'elenco dei roleName dei profili abilitati dell'utente.
 * Se l'utente non esiste nel DB applicativo restituisce Optional.empty(),
 * lasciando al chiamante il fallback di bootstrap sulla lista statica.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class LocalProfileRolesResolver {

    private final MongoDbAdapter<UserSinergiaDocument> userAdapter;
    private final MongoDbAdapter<ProfileDocument> profileAdapter;

    /**
     * @param username username locale (preferred_username)
     * @param tenantId realm/tenant (database Mongo)
     * @return Optional.empty() se l'utente non è presente nel DB applicativo
     *         (o il lookup fallisce); altrimenti la lista (eventualmente vuota)
     *         dei roleName dei profili abilitati dell'utente.
     */
    public Optional<List<String>> resolveProfileRoles(String username, String tenantId) {
        if (StringUtils.isBlank(username) || StringUtils.isBlank(tenantId)) {
            return Optional.empty();
        }
        try {
            Optional<UserSinergiaDocument> userOpt = userAdapter.findDocumentByFieldEqualsTo(
                    "username", username, tenantId, ZOON_USER_COLLECTION, UserSinergiaDocument.class);
            if (userOpt.isEmpty()) {
                log.debug("[LocalProfileRolesResolver] Utente {} non trovato in {}: fallback bootstrap", username, tenantId);
                return Optional.empty();
            }
            UserSinergiaDocument user = userOpt.get();

            Set<String> roles = new LinkedHashSet<>();
            collectRoleNames(user.getProfileList(), roles);

            // I profili possono vivere anche solo in ProfileCollection (fonte autoritativa)
            if (user.getId() != null) {
                List<ProfileDocument> profiles = profileAdapter.findDocumentListByFieldEqualsTo(
                        "userId", user.getId(), tenantId, ZOON_PROFILE_COLLECTION, ProfileDocument.class);
                collectRoleNames(profiles, roles);
            }
            log.info("[LocalProfileRolesResolver] profile-roles per {}@{}: {}", username, tenantId, roles);
            return Optional.of(new ArrayList<>(roles));
        } catch (Exception e) {
            log.warn("[LocalProfileRolesResolver] Lookup profili fallito per {}: {} - fallback bootstrap",
                    username, e.getMessage());
            return Optional.empty();
        }
    }

    private void collectRoleNames(List<ProfileDocument> profiles, Set<String> roles) {
        if (profiles == null) {
            return;
        }
        for (ProfileDocument p : profiles) {
            if (p == null || Boolean.FALSE.equals(p.getEnabled())) {
                continue;
            }
            if (StringUtils.isNotBlank(p.getRoleName())) {
                roles.add(p.getRoleName());
            }
        }
    }
}
