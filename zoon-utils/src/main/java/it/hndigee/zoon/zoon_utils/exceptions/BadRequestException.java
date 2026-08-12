package it.hndigee.zoon.zoon_utils.exceptions;

import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import org.springframework.http.HttpStatus;

public class BadRequestException extends BaseException {

    public BadRequestException() { super("Bad request"); }

    /** Costruttore con messaggio String semplice */
    public BadRequestException(String message) { super(message != null ? message : "Bad request"); }

    /** Costruttore con solo il messaggio multilingue */
    public BadRequestException(Multilingual multi) { super("Bad request"); }

    /**
     * Costruttore generico a 4 argomenti usato da ExceptionHandling:
     * (code/null, cause, context/null, message/null)
     */
    public BadRequestException(Object code, Throwable cause, Object context, Object message) {
        super(message != null ? message.toString() : "Bad request", cause);
    }

    @Override public HttpStatus getHttpStatus() { return HttpStatus.BAD_REQUEST; }
}
