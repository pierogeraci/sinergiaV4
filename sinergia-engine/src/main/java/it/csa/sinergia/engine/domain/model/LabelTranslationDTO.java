package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LabelTranslationDTO {

    private String it;
    private String en;

    public LabelTranslationDTO(String value) {
        this.it = value;
        this.en = value;
    }

    public LabelTranslationDTO(Map<String, String> translations) {
        if (translations == null) {
            translations = new LinkedHashMap<>();
        }
        this.it = translations.get("it");
        this.en = translations.get("en");
    }

    @Override
    public String toString() {
        return "{\"it\":\"" + it + "\", \"en\":\"" + en + "\"}";
    }

}