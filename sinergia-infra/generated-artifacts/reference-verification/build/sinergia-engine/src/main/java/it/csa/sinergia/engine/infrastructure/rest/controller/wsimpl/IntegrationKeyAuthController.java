package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.service.IntegrationKeyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Verifica delle chiavi di integrazione per sinergia-api (solo 127.0.0.1, come il resto di
 * /ws-impl). Riceve l'id pubblico e l'impronta SHA-256 del segreto: il segreto in chiaro non lascia
 * sinergia-api. 404 = chiave sconosciuta all'archivio; 401 = chiave non utilizzabile.
 */
@RestController
@RequestMapping("/ws-impl/integration-keys")
@RequiredArgsConstructor
@Tag(name = "Integration keys (internal)", description = "Verifica chiavi per sinergia-api")
public class IntegrationKeyAuthController {

    private final IntegrationKeyService keys;

    public record AuthenticationRequest(String keyId, String secretSha256) {}

    @PostMapping("/authenticate")
    @Operation(summary = "Verifica una chiave di integrazione")
    public ResponseEntity<?> authenticate(@RequestBody AuthenticationRequest request) {
        if (request == null) throw new IntakeRejectedException(401, "INVALID_INTEGRATION_KEY");
        return keys.authenticate(request.keyId(), request.secretSha256())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(404).body(IntakeErrorAdvice.body("KEY_NOT_FOUND", Map.of())));
    }

    @ExceptionHandler(IntakeRejectedException.class)
    public ResponseEntity<Map<String, Object>> rejected(IntakeRejectedException ex) {
        return ResponseEntity.status(ex.getStatus()).body(IntakeErrorAdvice.body(ex.getCode(), Map.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> unavailable(Exception ex) {
        return ResponseEntity.status(503).body(IntakeErrorAdvice.body("INTEGRATION_REGISTRY_UNAVAILABLE", Map.of()));
    }
}
