package it.csa.sinergia.utils.utils;

import java.util.LinkedHashMap;
import java.util.Map;

public class Multilingual {

    // Codici lingua
    public static final String IT = "it";
    public static final String EN = "en";

    // Costanti messaggi comuni (String — usabili direttamente in annotazioni Swagger e simili)
    public static final String MSG_RESULT_ACTION_OK =
            "{\"it\":\"Operazione eseguita con successo\",\"en\":\"Operation completed successfully\"}";
    public static final String MSG_RESULT_ACTION_PARTIAL =
            "{\"it\":\"Azione completata solo in parte: alcuni record non sono stati aggiornati\",\"en\":\"Action partially completed: some records were not updated\"}";
    public static final String MSG_RESULT_ACTION_FAILED =
            "{\"it\":\"Azione non completata: nessun record è stato aggiornato\",\"en\":\"Action failed: no records were updated\"}";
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
            Multilingual m = new Multilingual();
            m.translations = new LinkedHashMap<>();
            String s = json.trim();
            if (!s.startsWith("{") || !s.endsWith("}")) return new Multilingual(json, json);
            int[] pos = {1}; // dopo '{'
            int end = s.length() - 1;
            while (true) {
                skipWs(s, pos, end);
                if (pos[0] >= end) break;
                if (s.charAt(pos[0]) == ',') { pos[0]++; continue; }
                if (s.charAt(pos[0]) != '"') return new Multilingual(json, json);
                String key = readJsonString(s, pos);
                skipWs(s, pos, end);
                if (pos[0] >= end || s.charAt(pos[0]) != ':') return new Multilingual(json, json);
                pos[0]++;
                skipWs(s, pos, end);
                if (pos[0] >= end) return new Multilingual(json, json);
                char c = s.charAt(pos[0]);
                if (c == '"') {
                    m.translations.put(key, readJsonString(s, pos));
                } else if (s.startsWith("null", pos[0])) {
                    m.translations.put(key, null);
                    pos[0] += 4;
                } else {
                    // valore non-stringa (numero/bool): leggi fino a ',' o fine
                    int start = pos[0];
                    while (pos[0] < end && s.charAt(pos[0]) != ',') pos[0]++;
                    m.translations.put(key, s.substring(start, pos[0]).trim());
                }
            }
            return m;
        } catch (Exception e) {
            return new Multilingual(json, json);
        }
    }

    private static void skipWs(String s, int[] pos, int end) {
        while (pos[0] < end && Character.isWhitespace(s.charAt(pos[0]))) pos[0]++;
    }

    /** Legge una stringa JSON (con escape) a partire da pos[0] che punta a '"'. Avanza pos oltre la chiusura. */
    private static String readJsonString(String s, int[] pos) {
        StringBuilder sb = new StringBuilder();
        int i = pos[0] + 1; // salta '"' iniziale
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(i + 1);
                switch (n) {
                    case '"': sb.append('"'); i += 2; break;
                    case '\\': sb.append('\\'); i += 2; break;
                    case '/': sb.append('/'); i += 2; break;
                    case 'n': sb.append('\n'); i += 2; break;
                    case 'r': sb.append('\r'); i += 2; break;
                    case 't': sb.append('\t'); i += 2; break;
                    case 'b': sb.append('\b'); i += 2; break;
                    case 'f': sb.append('\f'); i += 2; break;
                    case 'u':
                        if (i + 5 < s.length()) {
                            sb.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
                            i += 6;
                        } else { i += 2; }
                        break;
                    default: sb.append(n); i += 2;
                }
            } else if (c == '"') {
                pos[0] = i + 1;
                return sb.toString();
            } else {
                sb.append(c);
                i++;
            }
        }
        pos[0] = i;
        return sb.toString();
    }

    @Override
    public String toString() {
        if (translations == null) return "{}";
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : translations.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append('"').append(escapeJson(e.getKey())).append('"').append(':');
            Object v = e.getValue();
            if (v == null) sb.append("null");
            else sb.append('"').append(escapeJson(v.toString())).append('"');
        }
        return sb.append('}').toString();
    }

    private static String escapeJson(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }
}
