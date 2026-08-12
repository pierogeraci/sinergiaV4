package it.hndigee.zoon.entity.model.jcr.framework;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.Data;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class LayoutTabRowDTO {

    protected Long id;

    protected String label;

    protected Multilingual labelTranslations;

    protected List<LayoutTabRowColumn> columns;

    public Multilingual getlabelTranslations() {
        if (labelTranslations == null) {
            labelTranslations = new Multilingual();
        }
        return labelTranslations;
    }

}
