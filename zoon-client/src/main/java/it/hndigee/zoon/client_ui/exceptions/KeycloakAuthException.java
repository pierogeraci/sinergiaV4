package it.hndigee.zoon.client_ui.exceptions;

import org.springframework.http.HttpStatus;

public class KeycloakAuthException extends RuntimeException {
    private final HttpStatus status;
    private final String errorKey; // opzionale per i18n o frontend

    public KeycloakAuthException(String message, HttpStatus status, String errorKey) {
        super(message);
        this.status = status;
        this.errorKey = errorKey;
    }
    public HttpStatus getStatus() { return status; }
    public String getErrorKey() { return errorKey; }
}
