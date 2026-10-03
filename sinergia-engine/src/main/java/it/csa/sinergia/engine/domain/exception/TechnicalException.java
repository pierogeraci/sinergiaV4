package it.csa.sinergia.engine.domain.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(value = HttpStatus.INTERNAL_SERVER_ERROR, reason = "Technical error")
public class TechnicalException extends BaseSinergiaBusinessException {

    final Exception originalException;

    public TechnicalException(String message, String errorCode, Exception e) {
        super(message, errorCode);
        this.originalException = e;
    }


}
