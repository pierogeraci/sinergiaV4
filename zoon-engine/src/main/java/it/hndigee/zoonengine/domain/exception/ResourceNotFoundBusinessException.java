package it.hndigee.zoonengine.domain.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(value = HttpStatus.NOT_FOUND, reason = "Resource not found")
public class ResourceNotFoundBusinessException extends BaseZoonBusinessException {
    public ResourceNotFoundBusinessException(String message, String errorCode) {
        super(message, errorCode);
    }
}
