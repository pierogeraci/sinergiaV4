package it.csa.sinergia.engine.domain.service;

/**
 * Esito configurato sull'azione in esecuzione. Vale solo per il thread della richiesta: la regola
 * dell'azione chiama {@code sdk.signal}, che lo trasforma nella variabile di processo "esito".
 */
public final class ActionOutcomeContext {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private ActionOutcomeContext() {
    }

    public static void set(String outcome) {
        String normalized = WorkflowVariables.normalizeOutcome(outcome);
        if (normalized == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(normalized);
        }
    }

    public static String get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
