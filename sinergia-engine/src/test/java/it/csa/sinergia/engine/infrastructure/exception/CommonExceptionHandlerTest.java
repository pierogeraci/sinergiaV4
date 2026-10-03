package it.csa.sinergia.engine.infrastructure.exception;

import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class CommonExceptionHandlerTest {
    private CommonExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new CommonExceptionHandler();
    }

    @Test
    void handleResourceNotFound_shouldReturn404() {
        ResourceNotFoundBusinessException ex = new ResourceNotFoundBusinessException("Resource not found",RESOURCE_NOT_FOUND_ERROR_CODE);

        ResponseEntity<String> response = handler.handleResourceNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isEqualTo(RESOURCE_NOT_FOUND_ERROR_CODE);
    }

    @Test
    void handleBusinessRuleViolation_shouldReturn409() {
        BusinessRuleViolationException ex = new BusinessRuleViolationException("Business rule violated",BUSINESS_RULE_VIOLATION_ERROR_CODE);

        ResponseEntity<String> response = handler.handleBusinessRuleViolation(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isEqualTo(BUSINESS_RULE_VIOLATION_ERROR_CODE);
    }

    @Test
    void handleAccessDeniedException_shouldReturn403() {
        AuthorizationDeniedException ex = new AuthorizationDeniedException("Access denied");

        ResponseEntity<String> response = handler.handleAccessDeniedException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isEqualTo(FORBIDDEN_ERROR_CODE);
    }

    @Test
    void handleGeneralException_shouldReturn500() {
        Exception ex = new RuntimeException("Unexpected error");

        ResponseEntity<String> response = handler.handleGeneralException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo(INTERNAL_SERVER_ERROR_CODE);
    }

    @Test
    void handleTechnicalException_shouldReturn500WithCustomMessage() {
        Exception e = new Exception();
        TechnicalException ex = new TechnicalException("Database down", TECHNICAL_ERROR_ERROR_CODE, e);

        ResponseEntity<String> response = handler.handleTechnicalException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo(TECHNICAL_ERROR_ERROR_CODE);
    }

    @Test
    void handleValidationExceptions_shouldReturn400WithFieldErrors() throws NoSuchMethodException {
        FieldError fieldError = new FieldError("objectName", "email", "must not be null");

        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.getAllErrors()).thenReturn(List.of(fieldError));

        // Usa un metodo dummy con parametri per creare un MethodParameter valido
        java.lang.reflect.Method method = CommonExceptionHandlerTest.class.getDeclaredMethod("dummyMethodWithParameter", String.class);
        org.springframework.core.MethodParameter methodParameter = new org.springframework.core.MethodParameter(method, 0);

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<Map<String, String>> response = handler.handleValidationExceptions(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("email", "must not be null");
    }

    // Metodo dummy per il test
    private void dummyMethodWithParameter(String param) {
        // Metodo dummy per i test
    }
}
