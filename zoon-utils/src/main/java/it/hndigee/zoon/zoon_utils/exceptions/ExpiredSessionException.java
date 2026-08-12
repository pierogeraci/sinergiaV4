package it.hndigee.zoon.zoon_utils.exceptions;

import org.springframework.http.HttpStatus;

/**
 * Eccezione lanciata quando la sessione utente è scaduta o non più valida.
 */
public class ExpiredSessionException extends BaseException {

    public ExpiredSessionException() { super("Session expired"); }
    public ExpiredSessionException(String message) { super(message); }
    public ExpiredSessionException(Throwable cause) { super(cause); }

    @Override public HttpStatus getHttpStatus() { return HttpStatus.UNAUTHORIZED; }
}
