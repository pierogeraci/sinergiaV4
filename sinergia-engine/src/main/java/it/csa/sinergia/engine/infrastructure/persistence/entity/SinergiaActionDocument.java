package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaActionDocument {

    private ObjectId id;
    private String name;
    private String labelIT;
    private String labelEN;
    private ObjectId ruleId;
    private String ruleDisplayName;
    private List<ComponentDocument> components;
    private String type;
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
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
}
