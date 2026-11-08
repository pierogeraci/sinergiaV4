package it.csa.sinergia.api.exceptions;

import it.csa.sinergia.api.utils.ConstantsDoc;
import it.csa.sinergia.utils.exceptions.BadRequestException;
import it.csa.sinergia.utils.exceptions.BaseException;
import it.csa.sinergia.utils.exceptions.PreconditionFailedException;
import it.csa.sinergia.utils.exceptions.TechnicalException;
import it.csa.sinergia.utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.util.PSQLException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.List;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@ControllerAdvice
public class ExceptionHandling {

    @ExceptionHandler(it.csa.sinergia.api.security.ApiAccessFailure.class)
    public ResponseEntity<java.util.Map<String, Object>> accessFailure(
            it.csa.sinergia.api.security.ApiAccessFailure ex) {
        java.util.Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("message", ex.getMessage());
        body.put("data", null);
        return ResponseEntity.status(ex.getStatus()).header("Cache-Control", "no-store").body(body);
    }

    @ExceptionHandler({
            org.springframework.web.bind.MissingRequestHeaderException.class,
            org.springframework.web.bind.MissingServletRequestParameterException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
            org.springframework.web.multipart.support.MissingServletRequestPartException.class,
            org.springframework.validation.BindException.class,
            javax.validation.ConstraintViolationException.class,
            ca.uhn.hl7v2.HL7Exception.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class
    })
    public ResponseEntity<java.util.Map<String, Object>> invalidRequest(Exception ex) {
        java.util.Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("message", "INVALID_REQUEST");
        body.put("data", null);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<java.util.Map<String, Object>> uploadTooLarge(Exception ex) {
        return accessFailure(new it.csa.sinergia.api.security.ApiAccessFailure(413, "UPLOAD_TOO_LARGE"));
    }

    @ExceptionHandler(org.springframework.web.multipart.MultipartException.class)
    public ResponseEntity<java.util.Map<String, Object>> invalidMultipart(Exception ex) {
        return invalidRequest(ex);
    }

    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<java.util.Map<String, Object>> invalidMethod(Exception ex) {
        return accessFailure(new it.csa.sinergia.api.security.ApiAccessFailure(405, "METHOD_NOT_ALLOWED"));
    }

    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<java.util.Map<String, Object>> invalidMedia(Exception ex) {
        return accessFailure(new it.csa.sinergia.api.security.ApiAccessFailure(415, "UNSUPPORTED_MEDIA_TYPE"));
    }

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

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResultResponse> exception(Exception ex) {
        return baseException(new TechnicalException(ex));
    }

}
