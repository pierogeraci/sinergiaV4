package it.csa.sinergia.engine.domain.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Esito negativo dell'acquisizione da sistemi esterni: stato HTTP, codice stabile e dettagli
 * strutturati (mai testo di eccezioni interne) che il servizio di confine può inoltrare.
 */
public class IntakeRejectedException extends RuntimeException {
    private final int status;
    private final String code;
    private final Map<String, Object> details;

    public IntakeRejectedException(int status, String code) {
        this(status, code, Map.of());
    }

    public IntakeRejectedException(int status, String code, Map<String, Object> details) {
        super(code);
        this.status = status;
        this.code = code;
        this.details = Collections.unmodifiableMap(new LinkedHashMap<>(details));
    }

    public int getStatus() { return status; }

    public String getCode() { return code; }

    public Map<String, Object> getDetails() { return details; }
}
