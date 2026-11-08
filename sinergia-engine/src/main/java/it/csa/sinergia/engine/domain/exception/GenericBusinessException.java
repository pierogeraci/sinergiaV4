package it.csa.sinergia.engine.domain.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(value = HttpStatus.CONFLICT, reason = "Generic business exception occurred")
public class GenericBusinessException extends BaseSinergiaBusinessException {
    public GenericBusinessException(String message, String errorCode) {
        super(message, errorCode);
    }
}
