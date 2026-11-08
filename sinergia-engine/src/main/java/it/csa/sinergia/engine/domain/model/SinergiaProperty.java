package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.domain.service.BaseSinergiaModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaProperty {

    private ObjectId id;
    private ObjectId entityId;
    private ObjectId structuredId;
    private String propertyName;
    private Multilingual label;
    private Multilingual placeholder;
    private ZoonPropertyType type;
    private ZoonPropertyWidget widget;
    private String datePattern;
    private ArrayList<Reference> entityReferenceList;
    private Boolean multipleLookup;
    private Boolean createAction;
    private Boolean multiple;
    private Boolean includeDescendant;
    private String filters;
    private ZoonPropertyOption option;
    private String stringValue;
    private ObjectId ruleValueId;
    private String ruleValueDisplayName;
    private String validator;
    private String listener;
    private boolean searchable;
    private boolean sortable;
    private boolean tableColumn;
    private boolean lookupTableColumn;
    //TODO gestire
    private Object propertyValue;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;

    public enum ZoonPropertyType {
        STRING,
        LONG,
        DOUBLE,
        BOOLEAN,
        DATE,
        WEAKREFERENCE
    }

    public enum ZoonPropertyWidget {
        COMBOBOX,
        TEXTBOX,
        TEXTAREA,
        PASSWORD,
        SWITCH,
        CHECKBOX,
        DATETIME,
        AUTOCOMPLETE
    }

    public enum ZoonPropertyOption {
        NONE,
        STRING,
        RULE
    }
}
