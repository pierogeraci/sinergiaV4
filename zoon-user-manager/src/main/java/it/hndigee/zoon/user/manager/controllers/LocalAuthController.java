package it.hndigee.zoon.user.manager.controllers;

import it.hndigee.zoon.user.manager.model.localauth.LocalAuthRequest;
import it.hndigee.zoon.user.manager.model.localauth.LocalAuthResponse;
import it.hndigee.zoon.user.manager.model.localauth.LocalPasswordRequest;
import it.hndigee.zoon.user.manager.services.LocalAuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoint interno per autenticazione locale (auth.mode=local).
 * Accessibile solo dalla rete interna (chiamato da zoon-client e zoon-engine).
 * Non espone informazioni sensibili verso l'esterno.
 */
@Slf4j
@RestController
@RequestMapping("/api/internal/local-auth")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class LocalAuthController {

    private final LocalAuthService localAuthService;

    /**
     * Verifica username+password, restituisce info utente se valido.
     */
    @PostMapping("/verify")
    public ResponseEntity<LocalAuthResponse> verify(@RequestBody LocalAuthRequest request) {
        LocalAuthResponse response = localAuthService.verify(request);
        if (response.isValid()) {
            return ResponseEntity.ok(response);
        }
        return ResponseEntity.status(401).body(response);
    }

    /**
     * Restituisce le info di autenticazione (id DB, username) per l'utente
     * identificato dal jcrUuid. Usato da zoon-core in auth.mode=local per
     * popolare il RequestContext senza passare dal framework legacy.
     */
    @GetMapping("/auth-info")
    public ResponseEntity<it.hndigee.zoon.zoon_utils.model.AuthInfoDTO> getAuthInfo(@RequestParam("jcrUuid") String jcrUuid) {
        it.hndigee.zoon.zoon_utils.model.AuthInfoDTO dto = localAuthService.getAuthInfo(jcrUuid);
        if (dto == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(dto);
    }

    /**
     * Imposta/aggiorna la password (hash BCrypt) per un utente.
     * Guardia: accetta solo chiamate loopback (service-to-service sullo stesso host);
     * il servizio è comunque bindato su 127.0.0.1 in sviluppo.
     */
    @PutMapping("/password")
    public ResponseEntity<Void> setPassword(@RequestBody LocalPasswordRequest request,
                                            javax.servlet.http.HttpServletRequest httpRequest) {
        String remote = httpRequest.getRemoteAddr();
        if (!"127.0.0.1".equals(remote) && !"0:0:0:0:0:0:0:1".equals(remote) && !"::1".equals(remote)) {
            log.warn("[LocalAuth] setPassword rifiutato da indirizzo non loopback: {}", remote);
            return ResponseEntity.status(403).build();
        }
        if (request.getJcrUuid() == null || request.getJcrUuid().isBlank()
                || request.getNewPassword() == null || request.getNewPassword().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        localAuthService.setPassword(request.getJcrUuid(), request.getNewPassword(),
                request.getUsername(), request.getEmail(),
                request.getFirstName(), request.getLastName());
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<String> handleBadRequest(RuntimeException e) {
        log.warn("[LocalAuth] richiesta non valida: {}", e.getMessage());
        return ResponseEntity.badRequest().body(e.getMessage());
    }
}
