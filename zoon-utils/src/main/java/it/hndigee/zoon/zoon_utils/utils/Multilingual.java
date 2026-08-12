package it.hndigee.zoon.zoon_utils.utils;

import java.util.LinkedHashMap;
import java.util.Map;

public class Multilingual {

    // Codici lingua
    public static final String IT = "it";
    public static final String EN = "en";

    // Costanti messaggi comuni (String — usabili direttamente in annotazioni Swagger e simili)
    public static final String MSG_RESULT_ACTION_OK =
            "{\"it\":\"Operazione eseguita con successo\",\"en\":\"Operation completed successfully\"}";
    public static final String MSG_SUCCESS_DELETE_NOTE =
            "{\"it\":\"Nota eliminata con successo\",\"en\":\"Note deleted successfully\"}";
    public static final String MSG_SUCCESS_CREATE_NOTE =
            "{\"it\":\"Nota creata con successo\",\"en\":\"Note created successfully\"}";
    public static final String MSG_SUCCESS_UPDATE_NOTE =
            "{\"it\":\"Nota aggiornata con successo\",\"en\":\"Note updated successfully\"}";
    public static final String MSG_RESULT_SAVE_OK =
            "{\"it\":\"Salvataggio eseguito con successo\",\"en\":\"Save completed successfully\"}";
    public static final String MSG_OK_PASSWORD_CHANGE =
            "{\"it\":\"Password modificata con successo\",\"en\":\"Password changed successfully\"}";
    public static final String MSG_OK_PASSWORD_RECOVERY_REQUEST =
            "{\"it\":\"Richiesta recupero password inviata\",\"en\":\"Password recovery request sent\"}";
    public static final String MSG_OK_PASSWORD_RECOVERY =
            "{\"it\":\"Password recuperata con successo\",\"en\":\"Password recovered successfully\"}";

    // Costanti Multilingual (oggetti, non stringhe)
    public static final Multilingual PARTIAL_COLLABORATOR_EXCEPTION_MESSAGE =
            new Multilingual("Errore parziale nella gestione del collaboratore",
                             "Partial error in collaborator management");

    private Map<String, Object> translations;

    /** Costruttore vuoto (restituisce Multilingual con traduzioni null) */
    public Multilingual() {
        this.translations = new LinkedHashMap<>();
    }

    /** Costruttore bilingue (it, en) */
    public Multilingual(String it, String en) {
        this.translations = new LinkedHashMap<>();
        this.translations.put(IT, it);
        this.translations.put(EN, en);
    }

    /**
     * Costruttore da mappa generica (sia String→String che String→Object).
     * Raw type per evitare erasure clash a compile time.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Multilingual(LinkedHashMap translations) {
        this.translations = new LinkedHashMap<>(translations);
    }

    // ── Getter lingua ──────────────────────────────────────────────────

    public String getIt() { return getAsString(IT); }
    public String getEn() { return getAsString(EN); }

    public Object get(String lang) {
        if (translations == null) return null;
        Object val = translations.get(lang);
        return val != null ? val : translations.get(IT);
    }

    private String getAsString(String lang) {
        Object val = get(lang);
        return val != null ? val.toString() : null;
    }

    public Map<String, Object> getTranslations() { return translations; }

    // ── Builder per template con ?0, ?1... ─────────────────────────────

    /**
     * Sostituisce il placeholder ?0 nel testo con la traduzione IT/EN dell'altra Multilingual.
     * Usato per messaggi template tipo "L'azione '?0' è stata eseguita".
     */
    public Multilingual build(Multilingual replacement) {
        String itReplacement = replacement != null ? replacement.getIt() : "";
        String enReplacement = replacement != null ? replacement.getEn() : "";
        String newIt = getIt() != null ? getIt().replace("?0", itReplacement != null ? itReplacement : "") : "";
        String newEn = getEn() != null ? getEn().replace("?0", enReplacement != null ? enReplacement : "") : "";
        return new Multilingual(newIt, newEn);
    }

    /**
     * Deserializza una stringa JSON del tipo {"it":"...","en":"..."} in un oggetto Multilingual.
     * Usato da servizi che leggono valori multilingual da DB come stringhe.
     */
    public static Multilingual mapFromJsonString(String json) {
        if (json == null || json.isBlank()) return new Multilingual();
        try {
            // Parsing manuale minimale: {"it":"valore","en":"valore"}
            String cleaned = json.trim().replaceAll("^\\{|\\}$", "");
            Multilingual m = new Multilingual();
            m.translations = new java.util.LinkedHashMap<>();
            for (String entry : cleaned.split(",")) {
                String[] kv = entry.split(":", 2);
                if (kv.length == 2) {
                    String key = kv[0].trim().replaceAll("\"", "");
                    String val = kv[1].trim().replaceAll("^\"|\"$", "");
                    m.translations.put(key, val);
                }
            }
            return m;
        } catch (Exception e) {
            return new Multilingual(json, json);
        }
    }

    @Override
    public String toString() {
        return translations != null ? translations.toString() : "{}";
    }
}
