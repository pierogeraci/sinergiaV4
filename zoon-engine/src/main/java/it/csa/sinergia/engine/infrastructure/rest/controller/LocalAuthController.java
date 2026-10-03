package it.csa.sinergia.engine.infrastructure.rest.controller;

import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.infrastructure.security.LocalJwtGenerator;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * Endpoint di login locale per admin-ui (auth.mode=local).
 * Percorso /public/local-auth/login è già in permitAll nel SecurityConfig.
 */
@Slf4j
@RestController
@RequestMapping("/public/local-auth")
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class LocalAuthController {

    @Autowired
    private LocalJwtGenerator jwtGenerator;

    @Autowired
    private RestTemplate restTemplate;

    // FIX (Piero Geraci): serve per derivare i profile-roles dai profili reali dell'utente.
    // Qualifier necessario: BeanConfig espone due bean UserManagementInterface.
    @Autowired
    @Qualifier("userServiceTXFacade")
    private UserManagementInterface userManagementInterface;

    @Value("${microservice.user-manager:http://localhost:8082}")
    private String userManagerUrl;

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
        private String realm;
    }

    @Data
    public static class LoginResponse {
        private String accessToken;
        private String message;
        private boolean success;

        static LoginResponse ok(String token) {
            LoginResponse r = new LoginResponse();
            r.setSuccess(true);
            r.setAccessToken(token);
            return r;
        }

        static LoginResponse fail(String msg) {
            LoginResponse r = new LoginResponse();
            r.setSuccess(false);
            r.setMessage(msg);
            return r;
        }
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        if (request.getUsername() == null || request.getPassword() == null) {
            return ResponseEntity.badRequest().body(LoginResponse.fail("Username e password obbligatori"));
        }
        String realm = request.getRealm() != null ? request.getRealm() : "master";

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, String> body = Map.of(
                    "username", request.getUsername(),
                    "password", request.getPassword());
            HttpEntity<Map<String, String>> req = new HttpEntity<>(body, headers);

            ResponseEntity<Map> resp = restTemplate.exchange(
                    userManagerUrl + "/sinergia-user-manager/api/internal/local-auth/verify",
                    HttpMethod.POST, req, Map.class);

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                Map<?, ?> v       = resp.getBody();
                String userId     = (String) v.get("userId");
                String username   = (String) v.get("username");
                String email      = v.containsKey("email") ? (String) v.get("email") : "";
                // FIX (Piero Geraci): i profile-roles vengono derivati dai profili reali
                // dell'utente (Mongo, UserCollection.profileList → roleName/name) invece che
                // da una lista fissa; il fallback configurato resta solo per il bootstrap.
                List<String> profileRoles = resolveProfileRoles(userId, realm, username);
                String token      = jwtGenerator.generate(userId, username, email,
                        realm, List.of(), List.of(), profileRoles);
                log.info("[LocalAuth] Login OK: {}", username);
                return ResponseEntity.ok(LoginResponse.ok(token));
            }
        } catch (Exception e) {
            log.warn("[LocalAuth] Verifica credenziali fallita: {}", e.getMessage());
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(LoginResponse.fail("Credenziali non valide"));
    }

    // FIX (Piero Geraci): risolve i ruoli applicativi dell'utente dai profili persistiti.
    // Il subject del token (userId del verify) è il keycloakId nel documento UserCollection:
    // si risolve prima l'id Mongo e poi si leggono i profili embedded (roleName, fallback name).
    // Semantica fail-closed:
    //  - utente ASSENTE in Mongo → null = unico caso di bootstrap ammesso (il generatore può
    //    applicare il fallback local-auth.admin-users, es. testadmin dopo un reset ambiente);
    //  - errore operativo (Mongo giù, tenant errato, ecc.) → token SENZA privilegi (lista vuota),
    //    mai elevazione tramite fallback.
    private List<String> resolveProfileRoles(String keycloakId, String tenantId, String username) {
        UserModel user;
        try {
            user = userManagementInterface.getUserByKeycloakId(keycloakId, tenantId);
        } catch (ResourceNotFoundBusinessException e) {
            // bootstrap: utente non ancora presente nell'IDM locale (unico caso di fallback)
            return null;
        } catch (Exception e) {
            log.warn("[LocalAuth] Errore risoluzione utente {}: {} — token senza privilegi", username, e.getMessage());
            return List.of();
        }
        if (user == null || user.getId() == null) {
            // bootstrap: utente non ancora presente nell'IDM locale
            return null;
        }
        try {
            List<SinergiaProfileModel> profiles =
                    userManagementInterface.getProfilesById(user.getId().toString(), tenantId);
            if (profiles == null) {
                return List.of();
            }
            return profiles.stream()
                    .map(p -> p.getRoleName() != null && !p.getRoleName().isBlank()
                            ? p.getRoleName() : p.getName())
                    .filter(r -> r != null && !r.isBlank())
                    .distinct()
                    .toList();
        } catch (Exception e) {
            log.warn("[LocalAuth] Errore lettura profili per {}: {} — token senza privilegi", username, e.getMessage());
            return List.of();
        }
    }

    /**
     * Restituisce i profile-roles derivati dai profili reali dell'utente.
     * Usato da zoon-client (che non ha accesso a Mongo) per popolare il claim
     * "profile-roles" nel proprio JWT locale. Attivo solo in auth.mode=local.
     */
    @GetMapping("/profile-roles")
    public ResponseEntity<List<String>> profileRoles(
            @RequestParam String username,
            @RequestParam(defaultValue = "master") String realm) {
        return ResponseEntity.ok(jwtGenerator.resolveProfileRoles(username, realm));
    }
}
