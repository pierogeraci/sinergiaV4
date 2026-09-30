package it.hndigee.zoon.zoon_utils.exceptions;

import org.springframework.http.HttpStatus;

public class NotFoundException extends BaseException {

    public NotFoundException() { super("Resource not found"); }
    public NotFoundException(String message) { super(message); }
    public NotFoundException(Throwable cause) { super(cause); }

    @Override public HttpStatus getHttpStatus() { return HttpStatus.NOT_FOUND; }
}
