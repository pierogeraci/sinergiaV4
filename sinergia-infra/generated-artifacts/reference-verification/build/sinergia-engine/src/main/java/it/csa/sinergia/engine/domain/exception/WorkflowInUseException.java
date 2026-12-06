package it.csa.sinergia.engine.domain.exception;

/** Messaggio sicuro, destinato all'amministratore; nessun dettaglio tecnico del server. */
public class WorkflowInUseException extends BusinessRuleViolationException {
    public WorkflowInUseException(String message, String code) {
        super(message, code);
    }
}
