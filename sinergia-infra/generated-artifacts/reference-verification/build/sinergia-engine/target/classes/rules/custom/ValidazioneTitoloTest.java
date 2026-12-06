import it.csa.sinergia.engine.domain.model.Item;

import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Regola di validazione: il titolo dell'item deve contenere la parola "test".
 *
 * Tipo di utilizzo (usage): VALIDATION
 * Linguaggio: java
 * Nome della regola in Admin UI: ValidazioneTitoloTest  (deve coincidere con il nome della classe)
 *
 * NB: non dichiarare "package rules;" nel codice salvato in Admin UI.
 * Il motore carica la classe con loadClass(nomeRegola): con un package dichiarato
 * la classe non verrebbe trovata (ClassNotFoundException).
 *
 * Il controllo cerca la parola intera "test", senza distinzione tra maiuscole e minuscole:
 * accetta quindi "test", "Test" e "TEST", ma non parole come "Testata" o "attestato".
 *
 * Per accettare anche le parole che contengono il testo, sostituire la condizione
 * di ESPRESSIONE_PAROLA con: titolo.toLowerCase().indexOf("test") >= 0
 */
public class ValidazioneTitoloTest {

    /** Testo mostrato quando il titolo non rispetta la regola. */
    public static final String MESSAGGIO_ERRORE =
            "attenzione il titolo deve contenere almeno una parola test allinterno del titolo";

    /** Parola che deve essere presente nel titolo, cercata come parola intera. */
    public static final String ESPRESSIONE_PAROLA = ".*\\btest\\b.*";

    /** Nome della proprieta' che contiene il titolo dell'item. */
    public static final String PROPRIETA_TITOLO = "title";

    public List run(Map parameters) {

        ArrayList validationErrors = new ArrayList();

        Logger logger = null;
        Object loggerObj = parameters.get("logger");
        if (loggerObj instanceof Logger) {
            logger = (Logger) loggerObj;
        }

        Item item = null;
        Object itemListObj = parameters.get("itemList");
        if (itemListObj instanceof List) {
            List itemList = (List) itemListObj;
            if (!itemList.isEmpty() && itemList.get(0) instanceof Item) {
                item = (Item) itemList.get(0);
            }
        }

        if (item == null) {
            if (logger != null) {
                logger.warn("ValidazioneTitoloTest: nessun item da validare, controllo saltato");
            }
            return validationErrors;
        }

        String titolo = leggiTitolo(item, logger);

        if (titolo == null || !titolo.toLowerCase().matches(ESPRESSIONE_PAROLA)) {

            validationErrors.add(MESSAGGIO_ERRORE);

            if (logger != null) {
                logger.info("ValidazioneTitoloTest: titolo non valido [" + titolo + "]");
            }
        }

        return validationErrors;
    }

    private String leggiTitolo(Item item, Logger logger) {
        Object valore = null;

        try {
            valore = item.getPropertyValue(PROPRIETA_TITOLO);
        } catch (Exception ex) {
            if (logger != null) {
                logger.warn("ValidazioneTitoloTest: proprieta' title non leggibile: " + ex.getMessage());
            }
        }

        if (valore == null) {
            try {
                valore = item.getTitle();
            } catch (Exception ex) {
                if (logger != null) {
                    logger.warn("ValidazioneTitoloTest: titolo dell'item non leggibile: " + ex.getMessage());
                }
            }
        }

        if (valore == null) {
            return null;
        }

        return valore.toString();
    }
}
