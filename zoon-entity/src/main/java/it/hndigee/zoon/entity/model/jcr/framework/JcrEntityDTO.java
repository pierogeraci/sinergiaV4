package it.hndigee.zoon.entity.model.jcr.framework;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.Data;

import java.util.List;


@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class JcrEntityDTO {

    private String itemId;

    private List<NameDTO> childrenNodes;

    private String color;

    private Object creationTemplate;

    private Object creationTemplateLayoutNode;

    private Object creator;

    private Object defaultSortingNode;

    private NameDTO defaultWorkflowNode;

    private Object deletable;

    private Object descendantsNodes;

    private Object detailTemplate;

    private NameDTO detailTemplateLayoutNode;

    private String icon;

    private Object identificatorValue;

    private Multilingual labelTranslations;

    private Multilingual labelPluralTranslations;

    private String name;

    private String preLoadingCode;

    private Object parent;

    public Multilingual getlabelTranslations() {
        if (labelTranslations == null) {
            labelTranslations = new Multilingual();
        }
        return labelTranslations;
    }

    public Multilingual getLabelPluralTranslations() {
        if (labelPluralTranslations == null) {
            labelPluralTranslations = new Multilingual();
        }
        return labelPluralTranslations;
    }

}
