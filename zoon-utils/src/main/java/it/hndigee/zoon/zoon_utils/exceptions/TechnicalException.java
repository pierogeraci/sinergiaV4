package it.hndigee.zoon.zoon_utils.exceptions;

import org.springframework.http.HttpStatus;

public class TechnicalException extends BaseException {

    private int errorCode;
    private String systemMessage;

    public TechnicalException() { super("Technical error"); }

    /** Costruttore con messaggio String semplice — es: new TechnicalException("Token not valid") */
    public TechnicalException(String message) { super(message != null ? message : "Technical error"); }

    public TechnicalException(Throwable cause) {
        super(cause != null ? cause.getMessage() : "Technical error", cause);
    }

    public TechnicalException(int errorCode, Throwable cause, Object ignored, String message) {
        super(message, cause);
        this.errorCode = errorCode;
        this.systemMessage = message;
    }

    /** Overload con code come Object (nullable) — es: new TechnicalException(null, ex, null, null) */
    public TechnicalException(Object code, Throwable cause, Object ignored, Object message) {
        super(message != null ? message.toString() : (cause != null ? cause.getMessage() : "Technical error"), cause);
        this.errorCode = code instanceof Integer ? (Integer) code : 0;
        this.systemMessage = message != null ? message.toString() : null;
    }

    @Override public HttpStatus getHttpStatus() { return HttpStatus.INTERNAL_SERVER_ERROR; }
    @Override public String getSystemMessage() { return systemMessage != null ? systemMessage : getMessage(); }
    @Override public int getErrorCode() { return errorCode; }
}
