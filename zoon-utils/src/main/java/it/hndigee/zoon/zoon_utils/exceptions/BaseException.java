package it.hndigee.zoon.zoon_utils.exceptions;

import org.springframework.http.HttpStatus;

public abstract class BaseException extends RuntimeException {

    public BaseException() { super(); }
    public BaseException(String message) { super(message); }
    public BaseException(String message, Throwable cause) { super(message, cause); }
    public BaseException(Throwable cause) { super(cause != null ? cause.getMessage() : null, cause); }

    public abstract HttpStatus getHttpStatus();

    public String getSystemMessage() { return getMessage(); }

    public int getErrorCode() { return 0; }
}
