package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestControllerAdvice(assignableTypes = NotificationIdentityController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class NotificationStatusHandler {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> handle(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message",
                ex.getReason() == null ? "NOTIFICATION_REQUEST_REJECTED" : ex.getReason()));
    }
}