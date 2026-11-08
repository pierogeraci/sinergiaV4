package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaAction {

    private ObjectId id;
    private String name;
    private ObjectId entityId;
    private Multilingual label;
    private ObjectId ruleId;
    private String ruleDisplayName;
    private List<Component> components;
    private ZoonActionType type;
    private String preExecutionScript;
    private String postExecutionScript;
    private String hidingCondition;
    private String disabledCondition;
    private String confirmationMessage;
    private String workflowOutcome;
    private String cssClass;
    private String icon;
    private String iconColor;
    private String creationUser;
    private String modificationUser;
    private Date creationDate;
    private Date modificationDate;

    public enum ZoonActionType {
        SALVA,
        ELIMINA,
        CUSTOM;

        @Override
        public String toString() {
            String lower = name().toLowerCase();
            return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
        }
    }

}

