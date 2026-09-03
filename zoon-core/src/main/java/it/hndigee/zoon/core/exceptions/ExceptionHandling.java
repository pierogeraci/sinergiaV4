package it.hndigee.zoon.core.exceptions;

import it.hndigee.zoon.core.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.exceptions.BadRequestException;
import it.hndigee.zoon.zoon_utils.exceptions.BaseException;
import it.hndigee.zoon.zoon_utils.exceptions.PreconditionFailedException;
import it.hndigee.zoon.zoon_utils.exceptions.TechnicalException;
import it.hndigee.zoon.zoon_utils.utils.FaultResponse;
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
    public ResponseEntity<FaultResponse> baseException(BaseException ex) {
        log.error(ex.getSystemMessage(), ex);
        return new ResponseEntity<>(new FaultResponse(ex), ex.getHttpStatus());
    }

    @ExceptionHandler(PSQLException.class)
    public ResponseEntity<FaultResponse> exception(PSQLException ex) {
        return baseException(new TechnicalException(ex.getErrorCode(), ex, null, "Problem in data recording, please check!"));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<FaultResponse> exception(DataAccessException ex) {
        if (ex instanceof DataIntegrityViolationException) {
            return baseException(new PreconditionFailedException(ex));
        }
        return baseException(new TechnicalException(ex));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<FaultResponse> exception(MethodArgumentNotValidException ex) {
        StringBuilder builder = new StringBuilder();
        List<FieldError> errors = ex.getBindingResult().getFieldErrors();
        for (FieldError error : errors) {
            builder.append("(").append(error.getField()).append(": ").append(error.getDefaultMessage()).append(") ");
        }
        return baseException(new BadRequestException(null, ex, null, builder.toString()));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<FaultResponse> exception(MissingRequestHeaderException ex) {
        return baseException(new BadRequestException(
                null, ex, null,
                "Required request header '" + ex.getHeaderName() + "' is missing"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<FaultResponse> exception(Exception ex) {
        return baseException(new TechnicalException(ex));
    }

}
