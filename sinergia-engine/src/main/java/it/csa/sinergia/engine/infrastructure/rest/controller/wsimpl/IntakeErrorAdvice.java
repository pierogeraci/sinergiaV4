package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import it.csa.sinergia.engine.domain.exception.AccessDeniedBusinessException;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.exception.ItemValidationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE;

/**
 * Errori dei canali verso sistemi esterni (acquisizione di sinergia-client-api e regole API di
 * sinergia-api): sempre {@code {"message": CODICE, "data": {...}}} con codici stabili, mai testo di
 * eccezioni interne. Ha la precedenza sul gestore globale, che risponde con testo libero.
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = {ExternalIntakeController.class, ApiRuleController.class})
public class IntakeErrorAdvice {

    @ExceptionHandler(IntakeRejectedException.class)
    public ResponseEntity<Map<String, Object>> rejected(IntakeRejectedException ex) {
        log.info("Canale esterno: rifiutato: {} {}", ex.getStatus(), ex.getCode());
        return ResponseEntity.status(ex.getStatus()).body(body(ex.getCode(), ex.getDetails()));
    }

    @ExceptionHandler(ItemValidationException.class)
    public ResponseEntity<Map<String, Object>> validation(ItemValidationException ex) {
        List<String> messages = ex.getValidationMessages() == null ? List.of() : ex.getValidationMessages();
        return ResponseEntity.status(422).body(body("VALIDATION_FAILED", Map.of("messages", messages)));
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    public ResponseEntity<Map<String, Object>> businessRule(BusinessRuleViolationException ex) {
        log.warn("Canale esterno: regola di business violata: {}", ex.getErrorCode());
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
        log.warn("Canale esterno: risorsa di configurazione non trovata: {}", ex.getErrorCode());
        return ResponseEntity.status(409).body(body("CONFIGURATION_NOT_FOUND", Map.of()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MissingRequestHeaderException.class})
    public ResponseEntity<Map<String, Object>> badRequest(Exception ex) {
        return ResponseEntity.status(400).body(body("INVALID_REQUEST", Map.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> unexpected(Exception ex) {
        log.error("Canale esterno: errore inatteso", ex);
        return ResponseEntity.status(500).body(body("INTERNAL_ERROR", Map.of()));
    }

    public static Map<String, Object> body(String code, Map<String, Object> data) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", code);
        body.put("data", data);
        return body;
    }
}
