package it.hndigee.zoon.zoon_utils.exceptions;

import org.springframework.http.HttpStatus;

public class TechnicalException extends BaseException {

    private int errorCode;
    private String systemMessage;

    public TechnicalException() { super("Technical error"); }

    public TechnicalException(Throwable cause) {
        super(cause != null ? cause.getMessage() : "Technical error", cause);
    }

    public TechnicalException(int errorCode, Throwable cause, Object ignored, String message) {
        super(message, cause);
        this.errorCode = errorCode;
        this.systemMessage = message;
    }

    @Override public HttpStatus getHttpStatus() { return HttpStatus.INTERNAL_SERVER_ERROR; }
    @Override public String getSystemMessage() { return systemMessage != null ? systemMessage : getMessage(); }
    @Override public int getErrorCode() { return errorCode; }
}
