package it.hndigee.zoonengine.infrastructure.exception;

import it.hndigee.zoonengine.domain.exception.BusinessRuleViolationException;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import lombok.extern.slf4j.Slf4j;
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

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.FORBIDDEN_ERROR_CODE;
import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.INTERNAL_SERVER_ERROR_CODE;

@ControllerAdvice
@Slf4j
public class CommonExceptionHandler {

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

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<String> handleAccessDeniedException(AuthorizationDeniedException e){
        log.error("Access denied: {}", e.getMessage(), e);
        return new ResponseEntity<>(FORBIDDEN_ERROR_CODE, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleGeneralException(Exception ex) {
        log.error("An unexpected error occurred: ", ex);
        return new ResponseEntity<>(INTERNAL_SERVER_ERROR_CODE, HttpStatus.INTERNAL_SERVER_ERROR);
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
