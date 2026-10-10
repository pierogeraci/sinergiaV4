package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaPropertyDTO {

    private String id;
    @NotEmpty(message = "NOT_EMPTY")
    private String propertyName;
    private String labelIT;
    private String labelEN;
    private String placeholderIT;
    private String placeholderEN;
    @NotEmpty(message = "NOT_EMPTY")
    private String type;
    @NotEmpty(message = "NOT_EMPTY")
    private String widget;
    private String entityId;
    private String structuredId;
    private String datePattern;
    private ArrayList<ReferenceDTO> entityReferenceList;
    private Boolean multipleLookup;
    private Boolean createAction;
    private Boolean includeDescendant;
    private Boolean multiple;
    private String filters;
    @NotEmpty(message = "NOT_EMPTY")
    private String option;
    private String stringValue;
    private String ruleValueId;
    private String ruleValueDisplayName;
    private String validator;
    private String listener;
    @NotNull(message = "NOT_NULL")
    private boolean searchable;
    @NotNull(message = "NOT_NULL")
    private boolean sortable;
    @NotNull(message = "NOT_NULL")
    private boolean tableColumn;
    @NotNull(message = "NOT_NULL")
    private boolean lookupTableColumn;
    private Date creationDate;
    private Date modificationDate;
    private String creationUser;
    private String modificationUser;
    /** Campo di audit virtuale: sola lettura, non modificabile né eliminabile. */
    private boolean systemProperty;
}
