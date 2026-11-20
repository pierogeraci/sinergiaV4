package it.csa.sinergia.clientapi.controller;

import it.csa.sinergia.clientapi.security.ApiAccessFailure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/** Ogni errore esce come {@code {"message": CODICE, "data": null}}, senza testo di eccezioni. */
@RestControllerAdvice
public class BoundaryExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(BoundaryExceptionHandler.class);

    @ExceptionHandler(ApiAccessFailure.class)
    public ResponseEntity<Map<String, Object>> access(ApiAccessFailure ex) {
        return reply(ex.getStatus(), ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException ex) {
        return reply(400, "INVALID_JSON");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> tooLarge(MaxUploadSizeExceededException ex) {
        return reply(413, "FILE_TOO_LARGE");
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<Map<String, Object>> multipart(MultipartException ex) {
        return reply(400, "INVALID_MULTIPART");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> mediaType(HttpMediaTypeNotSupportedException ex) {
        return reply(415, "UNSUPPORTED_MEDIA_TYPE");
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Map<String, Object>> notAcceptable(HttpMediaTypeNotAcceptableException ex) {
        return reply(406, "NOT_ACCEPTABLE");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> method(HttpRequestMethodNotSupportedException ex) {
        return reply(405, "METHOD_NOT_ALLOWED");
    }

    @ExceptionHandler(ServletRequestBindingException.class)
    public ResponseEntity<Map<String, Object>> binding(ServletRequestBindingException ex) {
        return reply(400, "INVALID_REQUEST");
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(NoHandlerFoundException ex) {
        return reply(404, "NOT_FOUND");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> unexpected(Exception ex) {
        log.error("Errore inatteso", ex);
        return reply(500, "INTERNAL_ERROR");
    }

    private static ResponseEntity<Map<String, Object>> reply(int status, String code) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", code);
        body.put("data", null);
        return ResponseEntity.status(status).header("Cache-Control", "no-store").body(body);
    }
}
