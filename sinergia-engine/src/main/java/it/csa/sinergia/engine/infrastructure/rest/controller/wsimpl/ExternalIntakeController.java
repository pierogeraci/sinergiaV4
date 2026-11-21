package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.domain.exception.AccessDeniedBusinessException;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.exception.ItemValidationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.service.ExternalIntakeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.ItemController.createCurrentUserInfo;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.*;

/**
 * Canale interno usato da sinergia-client-api: crea item e aggiunge file ai contenuti con l'identità
 * del profilo di servizio. Come il resto di /ws-impl si fida degli header di identità e ascolta solo
 * su 127.0.0.1: l'autenticazione dei sistemi esterni avviene nel servizio di confine.
 *
 * <p>Ogni risposta ha la forma {@code {"message": CODICE, "data": {...}}} con codici stabili: il
 * servizio di confine li inoltra senza esporre testo di eccezioni interne.</p>
 */
@Slf4j
@RestController
@RequestMapping("/ws-impl/intake")
@Tag(name = "External Intake", description = "Acquisizione di item e file da sistemi esterni")
@RequiredArgsConstructor
public class ExternalIntakeController {

    private final ExternalIntakeService intake;

    @Value("${sinergia.engine.config.intake.max-file-bytes:104857600}")
    private long maxFileBytes;

    /** Il file scaricato passa intero in memoria (engine e client-api): oltre questo limite 413. */
    @Value("${sinergia.engine.config.intake.max-download-bytes:104857600}")
    private long maxDownloadBytes;

    @PostMapping(value = "/items", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Crea un item da JSON", description = "Chiavi = nomi delle proprietà; le altre vengono scartate")
    public ResponseEntity<Map<String, Object>> create(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String entityName,
            @RequestParam String keyProperty,
            @RequestBody Map<String, Object> payload) {
        Map<String, Object> result = intake.create(entityName, keyProperty, payload, tenantId,
                createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser));
        return ResponseEntity.status(201).body(body((String) result.get("outcome"), result));
    }

    @PostMapping(value = "/items/content", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @Operation(summary = "Aggiunge un file al contenuto di un item", description = "Il file deve corrispondere a dimensione e impronta dichiarate sull'item")
    public ResponseEntity<Map<String, Object>> attach(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String entityName,
            @RequestParam String keyProperty,
            @RequestParam String keyValue,
            @RequestParam String contentName,
            @RequestParam String fileName,
            @RequestParam String sizeProperty,
            @RequestParam String hashProperty,
            @RequestParam String hashAlgorithmProperty,
            @RequestParam(required = false) String titleProperty,
            HttpServletRequest request) throws IOException {
        if (request.getContentLengthLong() > maxFileBytes) throw new IntakeRejectedException(413, "FILE_TOO_LARGE");
        byte[] content;
        try (InputStream input = request.getInputStream()) {
            content = input.readNBytes((int) Math.min(Integer.MAX_VALUE - 8, maxFileBytes + 1));
        }
        if (content.length > maxFileBytes) throw new IntakeRejectedException(413, "FILE_TOO_LARGE");
        Map<String, Object> result = intake.attachFile(entityName, keyProperty, keyValue, contentName, titleProperty,
                new ExternalIntakeService.FileExpectation(sizeProperty, hashProperty, hashAlgorithmProperty),
                fileName, content, tenantId,
                createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser));
        return ResponseEntity.status(201).body(body((String) result.get("outcome"), result));
    }

    @GetMapping(value = "/items", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Legge un item per chiave esterna", description = "Metadati visibili e allegati del contenuto")
    public ResponseEntity<Map<String, Object>> read(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String entityName,
            @RequestParam String keyProperty,
            @RequestParam String keyValue,
            @RequestParam String contentName) {
        Map<String, Object> result = intake.read(entityName, keyProperty, keyValue, contentName, tenantId,
                createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser));
        return ResponseEntity.ok(body((String) result.get("outcome"), result));
    }

    @GetMapping("/items/content")
    @Operation(summary = "Scarica un allegato di un item", description = "L'allegato deve appartenere all'item indicato")
    public ResponseEntity<byte[]> download(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String entityName,
            @RequestParam String keyProperty,
            @RequestParam String keyValue,
            @RequestParam String contentName,
            @RequestParam String assetId) {
        ExternalIntakeService.DownloadedFile file = intake.download(entityName, keyProperty, keyValue, contentName,
                assetId, maxDownloadBytes, tenantId, createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser));
        return ResponseEntity.ok()
                .header("X-File-Name", java.net.URLEncoder.encode(file.fileName(), java.nio.charset.StandardCharsets.UTF_8))
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(file.content());
    }

    // Gestori locali: hanno la precedenza sul gestore globale, che risponde con testo libero.

    @ExceptionHandler(IntakeRejectedException.class)
    public ResponseEntity<Map<String, Object>> rejected(IntakeRejectedException ex) {
        log.info("Intake rifiutato: {} {}", ex.getStatus(), ex.getCode());
        return ResponseEntity.status(ex.getStatus()).body(body(ex.getCode(), ex.getDetails()));
    }

    @ExceptionHandler(ItemValidationException.class)
    public ResponseEntity<Map<String, Object>> validation(ItemValidationException ex) {
        List<String> messages = ex.getValidationMessages() == null ? List.of() : ex.getValidationMessages();
        return ResponseEntity.status(422).body(body("VALIDATION_FAILED", Map.of("messages", messages)));
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    public ResponseEntity<Map<String, Object>> businessRule(BusinessRuleViolationException ex) {
        log.warn("Intake: regola di business violata: {}", ex.getErrorCode());
        if (RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE.equals(ex.getErrorCode())) {
            return ResponseEntity.status(403).body(body("ACTION_NOT_PERMITTED", Map.of()));
        }
        return ResponseEntity.status(409).body(body("BUSINESS_RULE_VIOLATION", Map.of()));
    }

    @ExceptionHandler(AccessDeniedBusinessException.class)
    public ResponseEntity<Map<String, Object>> denied(AccessDeniedBusinessException ex) {
        return ResponseEntity.status(403).body(body("ACCESS_DENIED", Map.of()));
    }

    @ExceptionHandler(ResourceNotFoundBusinessException.class)
    public ResponseEntity<Map<String, Object>> notFound(ResourceNotFoundBusinessException ex) {
        log.warn("Intake: risorsa di configurazione non trovata: {}", ex.getErrorCode());
        return ResponseEntity.status(409).body(body("CONFIGURATION_NOT_FOUND", Map.of()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MissingRequestHeaderException.class})
    public ResponseEntity<Map<String, Object>> badRequest(Exception ex) {
        return ResponseEntity.status(400).body(body("INVALID_REQUEST", Map.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> unexpected(Exception ex) {
        log.error("Intake: errore inatteso", ex);
        return ResponseEntity.status(500).body(body("INTERNAL_ERROR", Map.of()));
    }

    private static Map<String, Object> body(String code, Map<String, Object> data) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", code);
        body.put("data", data);
        return body;
    }
}
