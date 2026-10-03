package it.csa.sinergia.communicator.exceptions;

import it.csa.sinergia.communicator.services.LogService;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import it.csa.sinergia.communicator.utils.Multilingual;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.util.PSQLException;
import org.springframework.beans.factory.annotation.Autowired;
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
 */
@Slf4j
@ControllerAdvice
public class ExceptionHandling {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param mylog {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public ExceptionHandling(LogService mylog) {
        this.mylog = mylog;
    }

    /**
     * {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    LogService mylog;

    @ExceptionHandler(BaseException.class)
    public ResponseEntity<FaultResponse> baseException(BaseException ex) {
        String errorMessage = ex.getSystemMessage();
        log.error(errorMessage, ex);
        mylog.saveLogSystemError(errorMessage, errorMessage, ex.toString());
        return new ResponseEntity<>(new FaultResponse(ex), ex.getHttpStatus());
    }

    @ExceptionHandler(PSQLException.class)
    public ResponseEntity<FaultResponse> exception(PSQLException ex) {
        log.error(ConstantsDoc.MSG_ERROR_SAVING_DATA_DB, ex);
        mylog.saveLogSystemError(ConstantsDoc.MSG_ERROR_SAVING_DATA_DB, ConstantsDoc.MSG_ERROR_SAVING_DATA_DB, ex.toString());
        FaultResponse response = new FaultResponse(ex.getErrorCode(), ex, Multilingual.MSG_ERROR_SAVING_DATA_DB, ex.getMessage());
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<FaultResponse> exception(DataAccessException ex) {
        log.error(ConstantsDoc.MSG_ERROR_DELETE_DATA_USED, ex);
        if (ex instanceof DataIntegrityViolationException) {
            FaultResponse response = new FaultResponse(HttpStatus.PRECONDITION_FAILED.value(), ex, Multilingual.MSG_ERROR_DELETE_DATA_USED, ex.getMessage());
            return new ResponseEntity<>(response, HttpStatus.PRECONDITION_FAILED);
        }
        mylog.saveLogSystemError(ConstantsDoc.MSG_ERROR_GENERAL, ConstantsDoc.MSG_ERROR_GENERAL, ex.toString());
        FaultResponse response = new FaultResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), ex, Multilingual.MSG_ERROR_GENERAL, ex.getMessage());
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<FaultResponse> exception(MethodArgumentNotValidException ex) {
        StringBuilder builder = new StringBuilder();
        List<FieldError> errors = ex.getBindingResult().getFieldErrors();
        for (FieldError error : errors) {
            builder.append("(").append(error.getField()).append(": ").append(error.getDefaultMessage()).append(") ");
        }
        log.error(ConstantsDoc.MSG_ERROR_PRECONDITION_FAILED, ex);
        mylog.saveLogSystemWarning(ConstantsDoc.MSG_ERROR_PRECONDITION_FAILED, builder.toString(), ex.toString());
        String message = builder.toString();
        FaultResponse response = new FaultResponse(HttpStatus.PRECONDITION_FAILED.value(), ex, new Multilingual(message, message), ex.getMessage());
        return new ResponseEntity<>(response, HttpStatus.PRECONDITION_FAILED);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<FaultResponse> exception(Exception ex) {
        log.error(ConstantsDoc.MSG_ERROR_GENERAL, ex);
        mylog.saveLogSystemError(ConstantsDoc.MSG_ERROR_GENERAL, ConstantsDoc.MSG_ERROR_GENERAL, ex.toString());
        FaultResponse response = new FaultResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), ex, Multilingual.MSG_ERROR_GENERAL, ex.getMessage());
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

}
