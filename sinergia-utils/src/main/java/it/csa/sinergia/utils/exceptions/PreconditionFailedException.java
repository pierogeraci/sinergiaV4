package it.csa.sinergia.utils.exceptions;

import it.csa.sinergia.utils.utils.Multilingual;
import org.springframework.http.HttpStatus;

public class PreconditionFailedException extends BaseException {

    public PreconditionFailedException() { super("Precondition failed"); }
    public PreconditionFailedException(String message) { super(message); }
    public PreconditionFailedException(Throwable cause) { super(cause); }
    public PreconditionFailedException(Object code, Multilingual multi) { super("Precondition failed"); }

    @Override public HttpStatus getHttpStatus() { return HttpStatus.PRECONDITION_FAILED; }
}
