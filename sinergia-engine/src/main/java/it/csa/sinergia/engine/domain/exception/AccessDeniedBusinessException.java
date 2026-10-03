package it.csa.sinergia.engine.domain.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * L'utente è autenticato ma il permesso effettivo sull'item (risolto dopo Policy, ACE e Job)
 * non consente l'operazione richiesta. Diversa da {@link BusinessRuleViolationException}: qui
 * la richiesta è formalmente valida, manca l'autorizzazione.
 */
@ResponseStatus(value = HttpStatus.FORBIDDEN, reason = "Access denied")
public class AccessDeniedBusinessException extends BaseSinergiaBusinessException {
    public AccessDeniedBusinessException(String message, String errorCode) {
        super(message, errorCode);
    }
}
