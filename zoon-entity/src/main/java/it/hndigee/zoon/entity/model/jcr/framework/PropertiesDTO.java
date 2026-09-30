package it.hndigee.zoon.entity.model.jcr.framework;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class PropertiesDTO {

    private Multilingual labelTranslations;

    private String name;

    private String type;

}
