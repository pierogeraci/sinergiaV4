package it.csa.sinergia.engine.domain.service;

/**
 * Ricerca per referenza oltre i limiti operativi: la richiesta è rifiutata per intero (400 con il
 * codice come messaggio), mai eseguita su un sottoinsieme delle destinazioni. L'utente deve
 * restringere i criteri sulla destinazione.
 */
public class ReferenceSearchLimitException extends IllegalArgumentException {
    /** Troppe istanze destinazione visibili corrispondono ai criteri. */
    public static final String TOO_MANY_TARGETS = "REFERENCE_SEARCH_TOO_MANY_TARGETS";
    /** Troppe istanze destinazione da esaminare (prima dei permessi) per completare la selezione. */
    public static final String TOO_MANY_CANDIDATES = "REFERENCE_SEARCH_TOO_MANY_CANDIDATES";
    /** Vincolo troppo grande per una query: destinazioni × campi di riferimento dell'entità risultato. */
    public static final String CONSTRAINT_TOO_LARGE = "REFERENCE_SEARCH_CONSTRAINT_TOO_LARGE";

    public ReferenceSearchLimitException(String code) {
        super(code);
    }
}
