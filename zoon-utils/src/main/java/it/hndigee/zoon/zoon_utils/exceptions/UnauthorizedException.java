package it.hndigee.zoon.zoon_utils.exceptions;

import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import org.springframework.http.HttpStatus;

public class UnauthorizedException extends BaseException {

    public UnauthorizedException() { super("Unauthorized"); }
    public UnauthorizedException(String message) { super(message); }
    public UnauthorizedException(Throwable cause) { super(cause); }

    /**
     * Costruttore a 4 argomenti: (code, cause, message, additionalInfo)
     * Usato come: new UnauthorizedException(int, null, Multilingual, null)
     */
    public UnauthorizedException(int code, Throwable cause, Multilingual message, Object additionalInfo) {
        super(message != null ? message.getIt() : "Unauthorized", cause);
    }

    @Override public HttpStatus getHttpStatus() { return HttpStatus.UNAUTHORIZED; }
}
