package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.HashMap;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaPropertyDocument extends BaseSinergiaDocument {

    private String propertyName;
    private String labelIT;
    private String labelEN;
    private String placeholderIT;
    private String placeholderEN;
    private String type;
    private String widget;
    private String datePattern;
    private ObjectId entityId;
    private ObjectId structuredId;
    private HashMap<ObjectId, Boolean> entityReferenceListIds;
    private Boolean multipleLookup;
    private Boolean createAction;
    private Boolean includeDescendant;
    private Boolean multiple;
    private String filters;
    private String option;
    private String stringValue;
    private ObjectId ruleValueId;
    private String ruleValueDisplayName;
    private String validator;
    private String listener;
    private boolean searchable;
    private boolean sortable;
    private boolean tableColumn;
    private boolean lookupTableColumn;

}
