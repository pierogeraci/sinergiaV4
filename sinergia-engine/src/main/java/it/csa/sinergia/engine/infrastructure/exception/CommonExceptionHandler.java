package it.csa.sinergia.engine.infrastructure.exception;

import it.csa.sinergia.engine.domain.exception.AccessDeniedBusinessException;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ItemValidationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.exception.WorkflowInUseException;
import lombok.extern.slf4j.Slf4j;
import org.codehaus.commons.compiler.CompileException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.HashMap;
import java.util.Map;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.FORBIDDEN_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.INTERNAL_SERVER_ERROR_CODE;

@ControllerAdvice
@Slf4j
public class CommonExceptionHandler {

    @ExceptionHandler(WorkflowInUseException.class)
    public ResponseEntity<Map<String, String>> handleWorkflowInUse(WorkflowInUseException ex) {
        return ResponseEntity.status("WORKFLOW_USAGE_UNAVAILABLE".equals(ex.getErrorCode()) ? 503 : 409)
                .body(Map.of("code", ex.getErrorCode(), "message", ex.getMessage()));
    }

    @ExceptionHandler(ResourceNotFoundBusinessException.class)
    public ResponseEntity<String> handleResourceNotFound(ResourceNotFoundBusinessException ex) {
        log.error("Resource not found: {}", ex.getErrorCode(), ex);
        return new ResponseEntity<>(ex.getErrorCode(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    public ResponseEntity<String> handleBusinessRuleViolation(BusinessRuleViolationException ex) {
        log.error("Business rule violation: {}", ex.getErrorCode(), ex);
        return new ResponseEntity<>(ex.getErrorCode(), HttpStatus.CONFLICT);
    }

    /**
     * La validazione item è l'unico caso in cui il corpo della risposta non è un error-code ma il
     * testo prodotto dalla regola: sono messaggi scritti per l'utente finale e devono arrivare
     * inalterati al client.
     */
    @ExceptionHandler(ItemValidationException.class)
    public ResponseEntity<Map<String, Object>> handleItemValidation(ItemValidationException ex) {
        log.info("Item validation failed: {}", ex.getValidationMessages());
        Map<String, Object> body = new HashMap<>();
        body.put("errorCode", ex.getErrorCode());
        body.put("messages", ex.getValidationMessages());
        body.put("message", String.join(" ", ex.getValidationMessages()));
        return new ResponseEntity<>(body, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(AccessDeniedBusinessException.class)
    public ResponseEntity<String> handleAccessDeniedBusiness(AccessDeniedBusinessException ex) {
        log.warn("Access denied: {} - {}", ex.getErrorCode(), ex.getMessage());
        return new ResponseEntity<>(ex.getErrorCode(), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<String> handleAccessDeniedException(AuthorizationDeniedException e){
        log.error("Access denied: {}", e.getMessage(), e);
        return new ResponseEntity<>(FORBIDDEN_ERROR_CODE, HttpStatus.FORBIDDEN);
    }

    /**
     * Una regola Janino non compila: restituisce 422 con un messaggio che identifica la regola
     * e la posizione dell'errore. Il client può mostrare questo testo direttamente all'utente
     * invece del generico INTERNAL_SERVER_ERROR.
     */
    @ExceptionHandler(CompileException.class)
    public ResponseEntity<String> handleCompileException(CompileException ex) {
        log.error("Rule compile error: {}", ex.getMessage());
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleGeneralException(Exception ex) {
        log.error("An unexpected error occurred: ", ex);
        return new ResponseEntity<>(INTERNAL_SERVER_ERROR_CODE, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // FIX (Piero Geraci): le eccezioni framework (parametro obbligatorio mancante, metodo HTTP
    // non supportato, path variable non convertibile) finivano nel handler generico → 500
    // INTERNAL_SERVER_ERROR; come da requisiti wiki devono produrre error-code con status corretto.
    @ExceptionHandler(org.springframework.web.bind.MissingServletRequestParameterException.class)
    public ResponseEntity<String> handleMissingParameter(org.springframework.web.bind.MissingServletRequestParameterException ex) {
        log.error("Missing request parameter: {}", ex.getParameterName());
        return new ResponseEntity<>("MISSING_REQUEST_PARAMETER", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<String> handleMethodNotSupported(org.springframework.web.HttpRequestMethodNotSupportedException ex) {
        log.error("HTTP method not supported: {}", ex.getMethod());
        return new ResponseEntity<>("METHOD_NOT_ALLOWED", HttpStatus.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class)
    public ResponseEntity<String> handleTypeMismatch(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException ex) {
        log.error("Argument type mismatch on parameter '{}': {}", ex.getName(), ex.getMessage());
        return new ResponseEntity<>("INVALID_PARAMETER_FORMAT", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(TechnicalException.class)
    public ResponseEntity<String> handleTechnicalException(TechnicalException ex) {
        log.error("A technical error occurred: {}", ex.getErrorCode(), ex);
        return new ResponseEntity<>(ex.getErrorCode(), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgumentException(IllegalArgumentException ex) {
        log.error("Illegal argument error occurred: {}", ex.getMessage(), ex);
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions( MethodArgumentNotValidException ex) {
       log.error("Validation error: ", ex);
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
    }
}
