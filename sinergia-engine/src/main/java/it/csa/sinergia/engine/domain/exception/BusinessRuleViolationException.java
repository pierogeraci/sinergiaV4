package it.csa.sinergia.engine.domain.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(value = HttpStatus.CONFLICT, reason = "Business rule violation")
public class BusinessRuleViolationException extends BaseSinergiaBusinessException {
    public BusinessRuleViolationException(String message, String errorCode) {
        super(message, errorCode);
    }
}
