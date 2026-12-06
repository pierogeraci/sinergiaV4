package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.service.IntegrationKeyService;
import it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.IntakeErrorAdvice;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Gestione delle chiavi di integrazione di sinergia-api dalla schermata Admin «Chiavi di
 * integrazione». Riservata ai profili con ruolo admin, senza eccezioni. Il segreto compare solo
 * nella risposta di emissione e rotazione.
 */
@Slf4j
@RestController
@RequestMapping("/api/integration-keys")
@RequiredArgsConstructor
@Tag(name = "Integration keys", description = "Chiavi di integrazione di sinergia-api")
public class IntegrationKeyController {

    private final IntegrationKeyService keys;
    private final SecurityUtils securityUtils;

    @GetMapping("/")
    @Operation(summary = "Elenco chiavi del tenant (senza segreti)")
    public List<IntegrationKeyService.KeyView> list() {
        return keys.list(adminTenant());
    }

    @GetMapping("/rules")
    @Operation(summary = "Regole con uso API concedibili")
    public List<Map<String, String>> grantableRules() {
        return keys.grantableRules(adminTenant());
    }

    @PostMapping("/")
    @Operation(summary = "Emette una chiave", description = "La chiave in chiaro è restituita solo in questa risposta")
    public ResponseEntity<IntegrationKeyService.IssuedKey> issue(@RequestBody IntegrationKeyService.KeyRequest request) {
        String tenant = adminTenant();
        return ResponseEntity.status(201).header("Cache-Control", "no-store")
                .body(keys.issue(tenant, request, actor()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Aggiorna nome, regole concesse e scadenza")
    public IntegrationKeyService.KeyView update(@PathVariable String id,
                                                @RequestBody IntegrationKeyService.KeyRequest request) {
        String tenant = adminTenant();
        return keys.update(tenant, id, request, actor());
    }

    @PostMapping("/{id}/rotate")
    @Operation(summary = "Nuovo segreto", description = "Il segreto precedente smette subito di funzionare")
    public ResponseEntity<IntegrationKeyService.IssuedKey> rotate(@PathVariable String id) {
        String tenant = adminTenant();
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(keys.rotate(tenant, id, actor()));
    }

    @PostMapping("/{id}/revoke")
    @Operation(summary = "Revoca definitiva")
    public IntegrationKeyService.KeyView revoke(@PathVariable String id) {
        String tenant = adminTenant();
        return keys.revoke(tenant, id, actor());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Elimina una chiave revocata", description = "409 se la chiave non è revocata o è stata importata dal registro file")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        String tenant = adminTenant();
        keys.delete(tenant, id, actor());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/import")
    @Operation(summary = "Importa il registro file di sinergia-api", description = "Solo impronte: nessun segreto viaggia")
    public Map<String, Object> importRegistry(@RequestBody List<Map<String, Object>> registry) {
        String tenant = adminTenant();
        return keys.importRegistry(tenant, registry, actor());
    }

    private String adminTenant() {
        boolean admin;
        try {
            List<String> roles = securityUtils.getProfileRolesFromToken();
            admin = roles != null && roles.stream().anyMatch(r -> r != null && r.equalsIgnoreCase("admin"));
        } catch (RuntimeException e) {
            admin = false;
        }
        if (!admin) throw new IntakeRejectedException(403, "ADMIN_REQUIRED");
        String tenant = securityUtils.getRealmNameFromToken();
        if (tenant == null || tenant.isBlank()) throw new IntakeRejectedException(403, "TENANT_REQUIRED");
        return tenant;
    }

    private String actor() {
        String username = securityUtils.getUsernameFromToken();
        return username == null || username.isBlank() ? "admin" : username;
    }

    @ExceptionHandler(IntakeRejectedException.class)
    public ResponseEntity<Map<String, Object>> rejected(IntakeRejectedException ex) {
        return ResponseEntity.status(ex.getStatus()).body(IntakeErrorAdvice.body(ex.getCode(), ex.getDetails()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(400).body(IntakeErrorAdvice.body("INVALID_REQUEST", Map.of()));
    }
}
