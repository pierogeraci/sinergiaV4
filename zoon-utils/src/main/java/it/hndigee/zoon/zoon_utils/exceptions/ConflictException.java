package it.hndigee.zoon.zoon_utils.exceptions;

import org.springframework.http.HttpStatus;

public class ConflictException extends BaseException {

    public ConflictException() { super("Conflict"); }
    public ConflictException(String message) { super(message); }
    public ConflictException(Throwable cause) { super(cause); }

    @Override public HttpStatus getHttpStatus() { return HttpStatus.CONFLICT; }
}
