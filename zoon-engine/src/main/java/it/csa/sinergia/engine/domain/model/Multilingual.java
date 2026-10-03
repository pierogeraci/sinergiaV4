package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Multilingual {

    private String it;
    private String en;

    public Multilingual(String translations) {
        this.it = translations;
        this.en = translations;
    }

    @Override
    public String toString() {
        return "{\"it\":\"" + it + "\", \"en\":\"" + en + "\"}";
    }


    public Multilingual build(Multilingual... multilingualList) {
        int index = 0;
        Multilingual multilingual = new Multilingual();
        multilingual.setIt(it);
        multilingual.setEn(en);
        for (Multilingual multilingualElement : multilingualList) {
            multilingual.setIt(multilingual.getIt().replaceFirst("\\?" + index, multilingualElement.getIt()));
            multilingual.setEn(multilingual.getEn().replaceFirst("\\?" + index, multilingualElement.getEn()));
            index++;
        }
        return multilingual;
    }

    public static final Multilingual PARTIAL_COLLABORATOR_EXCEPTION_MESSAGE = new Multilingual(
            "Errore nell'inserimento di alcuni collaboratori.",
            "Error in the insertion of some collaborators.");
    public static final Multilingual MSG_ERROR_NO_PERMISSION = new Multilingual(
            "Non hai i permessi per visualizzare quest'Item",
            "You do not have permission to view this item");
    public static final Multilingual MSG_ERROR_SAVING_DATA_DB = new Multilingual(
            "Problema nella registrazione dei dati, prego controllare!",
            "Problem in data recording, please check!");
    public static final Multilingual MSG_ERROR_GENERAL = new Multilingual(
            "Errore applicativo, prego contattare l'amministratore del sistema!",
            "Application error, please contact the system administrator!");
    public static final Multilingual MSG_ERROR_DELETE_DATA_USED = new Multilingual(
            "Errore: i dati utilizzati nell'applicazione non possono essere eliminati!",
            "Error: the data used in the application cannot be deleted!");

    public Map<String, String> toMap() {
        return Map.of("it", this.it, "en", this.en);
    }
}
