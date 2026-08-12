package it.hndigee.zoon.zoon_utils.exceptions;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends BaseException {

    public UnauthorizedException() { super("Unauthorized"); }
    public UnauthorizedException(Throwable cause) { super(cause); }

    @Override public HttpStatus getHttpStatus() { return HttpStatus.UNAUTHORIZED; }
}
