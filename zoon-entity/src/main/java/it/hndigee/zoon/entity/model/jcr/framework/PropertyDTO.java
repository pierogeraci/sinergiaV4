package it.hndigee.zoon.entity.model.jcr.framework;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.hndigee.zoon.entity.utils.ConstantsParameters;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class PropertyDTO {

    private boolean canBeTableColumn;

    private String changeEventListener;

    private String cssClass;

    private Multilingual labelTranslations;

    private int multiplicity;

    private String name;

    private boolean orderableBy;

    private boolean searchable;

    private boolean canBeLookupTableColumn;

    private boolean linkTable;

    private boolean lookupMultiple;

    private boolean creatableAction;

    private List<ReferenceTypeDTO> referenceTypes = new ArrayList<>();

    private String type;

    private String valueType;

    private String validators;

    private String filters;

    private WidgetDTO widget = new WidgetDTO();

    private String label;

    private String preLoadingCode;

    private String referenceProperty;

    public Multilingual getlabelTranslations() {
        if (labelTranslations == null) {
            labelTranslations = new Multilingual();
        }
        return labelTranslations;
    }

    public String getWidthColumn() {
        String widthColumn = null;
        if (cssClass != null && !cssClass.equals("")) {
            widthColumn = cssClass;
        }
        return widthColumn;
    }

    public String getValueType() {
        String value = ConstantsParameters.PROPERTY_TYPE_STRUCTURED;
        if (valueType != null) {
            value = valueType.toLowerCase();
        }
        return value;
    }

    public String getLabelPlaceholder() {
        return label.concat(".plh");
    }

    public boolean isValueFromList(){
        boolean response = Boolean.FALSE;
        if(widget != null) {
            response = widget.getAvailableValuesType() != null;
        }
        return response;
    }

}
