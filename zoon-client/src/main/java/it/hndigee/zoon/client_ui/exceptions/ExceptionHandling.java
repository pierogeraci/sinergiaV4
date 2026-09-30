package it.hndigee.zoon.client_ui.exceptions;

import it.hndigee.zoon.client_ui.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.exceptions.*;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.util.PSQLException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.List;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@ControllerAdvice
public class ExceptionHandling {

    @ExceptionHandler(BaseException.class)
    public ResponseEntity<ResultResponse> baseException(BaseException ex) {
        log.error(ex.getSystemMessage(), ex);
        return new ResponseEntity<>(new ResultResponse(ex), ex.getHttpStatus());
    }

    @ExceptionHandler(PSQLException.class)
    public ResponseEntity<ResultResponse> exception(PSQLException ex) {
        return baseException(new TechnicalException(ex.getErrorCode(), ex, null, "Problem in data recording, please check!"));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ResultResponse> exception(DataAccessException ex) {
        if (ex instanceof DataIntegrityViolationException) {
            return baseException(new PreconditionFailedException(ex));
        }
        return baseException(new TechnicalException(ex));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResultResponse> exception(MethodArgumentNotValidException ex) {
        StringBuilder builder = new StringBuilder();
        List<FieldError> errors = ex.getBindingResult().getFieldErrors();
        for (FieldError error : errors) {
            builder.append("(").append(error.getField()).append(": ").append(error.getDefaultMessage()).append(") ");
        }
        return baseException(new BadRequestException(null, ex, null, builder.toString()));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ResultResponse> exception(MissingRequestHeaderException ex) {
        return baseException(new BadRequestException(
                null, ex, null,
                "Required request header '" + ex.getHeaderName() + "' is missing"));
    }

    @ExceptionHandler(KeycloakAuthException.class)
    public ResponseEntity<ResultResponse> exception(KeycloakAuthException ex) {
        return baseException(new UnauthorizedException(ex));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResultResponse> exception(Exception ex) {
        return baseException(new TechnicalException(ex));
    }

}
