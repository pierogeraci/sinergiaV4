package it.hndigee.zoon.communicator.utils;

import lombok.Data;

import java.util.LinkedHashMap;

@Data
public class Multilingual {

    private String it;
    private String en;

    public Multilingual() {
    }

    public Multilingual(String it, String en) {
        this.it = it;
        this.en = en;
    }

    public Multilingual(LinkedHashMap<String, Object> translations) {
        this.it = (String) translations.get("it");
        this.en = (String) translations.get("en");
    }

    @Override
    public String toString() {
        return "{\"it\":\"" + it + "\", \"en\":\"" + en + "\"}";
    }

    public Multilingual build(Multilingual... multilingualList) {
        int index = 0;
        for (Multilingual multilingualElement : multilingualList) {
            it = it.replaceFirst("/?" + index, multilingualElement.getIt());
            en = en.replaceFirst("/?" + index, multilingualElement.getEn());
            index++;
        }
        return this;
    }

    public static final Multilingual PARTIAL_COLLABORATOR_EXCEPTION_MESSAGE = new Multilingual(
            "Errore nell'inserimento di alcuni collaboratori.",
            "Error in the insertion of some collaborators.");
    public static final Multilingual MSG_ERROR_SAVING_DATA_DB = new Multilingual(
            "Problema nella registrazione dei dati, prego controllare!",
            "Problem in data recording, please check!");
    public static final Multilingual MSG_ERROR_GENERAL = new Multilingual(
            "Errore applicativo, prego contattare l'amministratore del sistema!",
            "Application error, please contact the system administrator!");
    public static final Multilingual MSG_ERROR_DELETE_DATA_USED = new Multilingual(
            "Errore: i dati utilizzati nell'applicazione non possono essere eliminati!",
            "Error: the data used in the application cannot be deleted!");

}
