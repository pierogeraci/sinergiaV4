package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.model.localauth.LocalAuthRequest;
import it.hndigee.zoon.user.manager.model.localauth.LocalAuthResponse;
import it.hndigee.zoon.user.manager.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class LocalAuthServiceImpl implements LocalAuthService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public LocalAuthResponse verify(LocalAuthRequest request) {
        if (request.getUsername() == null || request.getPassword() == null) {
            return LocalAuthResponse.fail("Username o password mancante");
        }

        // Cerca l'utente per username (tra tutte le organizzazioni)
        List<User> users = entityManager
                .createQuery("SELECT u FROM User u WHERE u.username = :username", User.class)
                .setParameter("username", request.getUsername())
                .setMaxResults(1)
                .getResultList();

        if (users.isEmpty()) {
            log.warn("[LocalAuth] Utente non trovato: {}", request.getUsername());
            return LocalAuthResponse.fail("Credenziali non valide");
        }

        User user = users.get(0);

        if (user.getPwdHash() == null || user.getPwdHash().isBlank()) {
            log.warn("[LocalAuth] Utente {} non ha pwd_hash impostato", request.getUsername());
            return LocalAuthResponse.fail("Password non configurata per questo utente. Contattare l'amministratore.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPwdHash())) {
            log.warn("[LocalAuth] Password errata per utente: {}", request.getUsername());
            return LocalAuthResponse.fail("Credenziali non valide");
        }

        log.info("[LocalAuth] Login OK per utente: {}", request.getUsername());
        return LocalAuthResponse.ok(user.getJcrUUID(), user.getUsername(), user.getEmailAddress());
    }

    @Override
    @Transactional
    public void setPassword(String jcrUuid, String newPassword, String username, String email,
                            String firstName, String lastName) {
        // Prova prima l'aggiornamento della password sull'utente esistente.
        // Se firstName/lastName sono forniti, aggiorna anche quei campi quando
        // sono ancora vuoti (backfill per utenti creati prima della V3 migration).
        List<User> existing = entityManager
                .createQuery("SELECT u FROM User u WHERE u.jcrUUID = :uuid", User.class)
                .setParameter("uuid", jcrUuid)
                .setMaxResults(1)
                .getResultList();

        if (!existing.isEmpty()) {
            User user = existing.get(0);
            user.setPwdHash(passwordEncoder.encode(newPassword));
            if (firstName != null && !firstName.isBlank()
                    && (user.getFirstName() == null || user.getFirstName().isBlank())) {
                user.setFirstName(firstName);
            }
            if (lastName != null && !lastName.isBlank()
                    && (user.getLastName() == null || user.getLastName().isBlank())) {
                user.setLastName(lastName);
            }
            entityManager.merge(user);
            log.info("[LocalAuth] Password aggiornata per uuid: {}", jcrUuid);
            return;
        }

        // Upsert: l'utente non esiste ancora in ana_utn_tab (creato da Admin UI
        // in auth.mode=local) — lo creiamo con i dati minimi richiesti.
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "setPassword: uuid " + jcrUuid + " non trovato e username assente — impossibile creare l'utente");
        }
        Long orgId = entityManager
                .createQuery("SELECT MIN(o.id) FROM Organization o", Long.class)
                .getSingleResult();
        if (orgId == null) {
            throw new IllegalStateException(
                    "setPassword: nessuna organizzazione presente — impossibile creare l'utente " + username);
        }
        User user = new User();
        user.setIdOrganization(orgId);
        user.setJcrUUID(jcrUuid);
        user.setUsername(username);
        user.setEmailAddress(email != null && !email.isBlank() ? email : username + "@localhost");
        user.setPwdHash(passwordEncoder.encode(newPassword));
        if (firstName != null && !firstName.isBlank()) {
            user.setFirstName(firstName);
        }
        if (lastName != null && !lastName.isBlank()) {
            user.setLastName(lastName);
        }
        entityManager.persist(user);
        log.info("[LocalAuth] Utente locale creato in ana_utn_tab: {} (uuid {})", username, jcrUuid);
    }

    @Override
    public it.hndigee.zoon.zoon_utils.model.AuthInfoDTO getAuthInfo(String jcrUuid) {
        List<User> users = entityManager
                .createQuery("SELECT u FROM User u WHERE u.jcrUUID = :uuid", User.class)
                .setParameter("uuid", jcrUuid)
                .setMaxResults(1)
                .getResultList();
        if (users.isEmpty()) {
            log.warn("[LocalAuth] getAuthInfo: utente non trovato per uuid {}", jcrUuid);
            return null;
        }
        User user = users.get(0);
        it.hndigee.zoon.zoon_utils.model.AuthInfoDTO dto = new it.hndigee.zoon.zoon_utils.model.AuthInfoDTO();
        dto.setIdUser(user.getId());
        dto.setJcrUUIDUser(user.getJcrUUID());
        dto.setUsername(user.getUsername());
        // Use real first/last name stored in ana_utn_tab; fall back to username when absent
        String firstName = (user.getFirstName() != null && !user.getFirstName().isBlank())
                ? user.getFirstName() : null;
        String lastName = (user.getLastName() != null && !user.getLastName().isBlank())
                ? user.getLastName() : null;
        dto.setFirstname(firstName != null ? firstName : user.getUsername());
        dto.setLastname(lastName != null ? lastName : "");
        dto.setRealm("master");
        dto.setTenantId("master");
        // Risolve il profilo dell'utente: in local mode si usa il primo profilo
        // della stessa organizzazione (setup mono-profilo).
        List<it.hndigee.zoon.user.manager.model.UserProfile> profiles = entityManager
                .createQuery("SELECT p FROM UserProfile p WHERE p.idOrganization = :org ORDER BY p.id",
                        it.hndigee.zoon.user.manager.model.UserProfile.class)
                .setParameter("org", user.getIdOrganization())
                .setMaxResults(1)
                .getResultList();
        if (!profiles.isEmpty()) {
            dto.setIdProfile(profiles.get(0).getId());
            dto.setJcrUUIDProfile(profiles.get(0).getJcrUUID());
        }
        return dto;
    }
}
