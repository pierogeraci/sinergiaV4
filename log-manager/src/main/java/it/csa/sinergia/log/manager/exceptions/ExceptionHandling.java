package it.csa.sinergia.log.manager.exceptions;

import it.csa.sinergia.log.manager.utils.Constants;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import it.csa.sinergia.log.manager.utils.ConstantsDoc_Other;
import it.csa.sinergia.log.manager.utils.Utils;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.util.PSQLException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.List;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Slf4j
@ControllerAdvice
public class ExceptionHandling {

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<Object> historyStatus(org.springframework.web.server.ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatus()).body(java.util.Map.of(
                "code", exception.getStatus().value(), "message", exception.getReason()));
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<FaultResponse> badRequestException(BadRequestException ex) {
        log.error("{}", ex.getMessage());
        FaultResponse response = new FaultResponse(HttpStatus.BAD_REQUEST.value(), Utils.getMultilingualMessage("MSG_ERROR_BAD_REQUEST"));
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(TechnicalException.class)
    public ResponseEntity<FaultResponse> technicalException(TechnicalException ex) {
        log.error("{}", ex.getMessage());
        FaultResponse response = new FaultResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), Utils.getMultilingualMessage("MSG_ERROR_TECHNICAL"));
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<FaultResponse> conflictException(ConflictException ex) {
        log.error("{}", ex.getMessage());
        FaultResponse response = new FaultResponse(HttpStatus.CONFLICT.value(), Utils.getMultilingualMessage("MSG_ERROR_CONFLICT"));
        return new ResponseEntity<>(response, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<FaultResponse> forbiddenException(ForbiddenException ex) {
        log.error("{}", ex.getMessage());
        FaultResponse response = new FaultResponse(HttpStatus.FORBIDDEN.value(), Utils.getMultilingualMessage("MSG_ERROR_GENERAL"));
        return new ResponseEntity<>(response, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<FaultResponse> notFoundException(NotFoundException ex) {
        log.error("{}", ex.getMessage());
        FaultResponse response = new FaultResponse(HttpStatus.NOT_FOUND.value(), Utils.getMultilingualMessage("MSG_ERROR_NOT_FOUND"));
        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(PreconditionFailedException.class)
    public ResponseEntity<FaultResponse> preconditionFailedException(PreconditionFailedException ex) {
        log.error("{}", ex.getMessage());
        FaultResponse response = new FaultResponse(HttpStatus.PRECONDITION_FAILED.value(), Utils.getMultilingualMessage("MSG_ERROR_PRECONDITION_FAILED"));
        return new ResponseEntity<>(response, HttpStatus.PRECONDITION_FAILED);
    }

    @ExceptionHandler(PSQLException.class)
    public ResponseEntity<FaultResponse> exception(PSQLException ex) {
        log.error("{}", ex.getMessage());
        FaultResponse response = new FaultResponse(ex.getErrorCode(), Utils.getMultilingualMessage("MSG_ERROR_SAVING_DATA_DB"));
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<FaultResponse> exception(DataAccessException ex) {
        log.error("{}", ex.getMessage());
        if (ex instanceof DataIntegrityViolationException) {
            FaultResponse response = new FaultResponse(HttpStatus.PRECONDITION_FAILED.value(), ConstantsDoc.MSG_ERROR_DELETE_DATA_USED);
            return new ResponseEntity<>(response, HttpStatus.PRECONDITION_FAILED);
        }
        FaultResponse response = new FaultResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), Utils.getMultilingualMessage("MSG_ERROR_GENERAL"));
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<FaultResponse> exception(MethodArgumentNotValidException ex) {
        StringBuilder builder = new StringBuilder();
        List<FieldError> errors = ex.getBindingResult().getFieldErrors();
        for (FieldError error : errors) {
            builder.append("(").append(error.getField()).append(": ").append(error.getDefaultMessage()).append(") ");
        }
        log.error("{}", ex.getMessage());
        FaultResponse response = new FaultResponse(HttpStatus.PRECONDITION_FAILED.value(), "{\"" + Constants.MS_LANG_CURR.getValue() + "\":\"" + builder.toString() + "\", \"" + Constants.MS_LANG_OTHER.getValue() + "\":\"" + ConstantsDoc_Other.MSG_ERROR_PRECONDITION_FAILED + "\"}");
        return new ResponseEntity<>(response, HttpStatus.PRECONDITION_FAILED);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<FaultResponse> exception(Exception ex) {
        log.error("{}", ex.getMessage());
        FaultResponse response = new FaultResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), Utils.getMultilingualMessage("MSG_ERROR_GENERAL"));
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

}