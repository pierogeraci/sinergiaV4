package it.csa.sinergia.engine.domain.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.Collections;
import java.util.List;

/**
 * Sollevata quando la regola di validazione configurata sull'entità restituisce
 * almeno un messaggio di errore per l'item che si sta creando o modificando.
 *
 * <p>A differenza di {@link BusinessRuleViolationException}, che espone al chiamante
 * il solo error-code, questa eccezione trasporta la lista dei messaggi prodotti dalla
 * regola: sono testi pensati per l'utente finale e devono arrivare inalterati al client.</p>
 */
@ResponseStatus(value = HttpStatus.CONFLICT, reason = "Item validation failed")
public class ItemValidationException extends BaseSinergiaBusinessException {

    private final transient List<String> validationMessages;

    public ItemValidationException(List<String> validationMessages, String errorCode) {
        super(String.join(" | ", validationMessages), errorCode);
        this.validationMessages = List.copyOf(validationMessages);
    }

    public List<String> getValidationMessages() {
        return validationMessages == null ? Collections.emptyList() : validationMessages;
    }
}
