package it.csa.sinergia.client_doc.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Limiti operativi della ricerca per referenza. L'engine li segnala con un codice stabile
 * (REFERENCE_SEARCH_...), ma ogni servizio intermedio reincapsula l'errore come testo annidato:
 * qui il codice viene riconosciuto per consegnarlo pulito all'interfaccia, che invita l'utente a
 * restringere i criteri. Qualsiasi altro errore non è toccato.
 */
public final class ReferenceSearchLimits {
    private static final Pattern CODE = Pattern.compile(
            "REFERENCE_SEARCH_(TOO_MANY_TARGETS|TOO_MANY_CANDIDATES|CONSTRAINT_TOO_LARGE)(?![A-Z_])");

    private ReferenceSearchLimits() { }

    /** Codice del limite contenuto nel messaggio d'errore (anche annidato), oppure null. */
    public static String codeIn(String errorMessage) {
        if (errorMessage == null) return null;
        Matcher matcher = CODE.matcher(errorMessage);
        return matcher.find() ? matcher.group() : null;
    }
}
