package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

import it.hndigee.zoonengine.infrastructure.rest.data.response.admin.ComponentDTO;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonActionDTO {

    @NotEmpty(message = "NOT_EMPTY")
    private String id;
    @NotEmpty(message = "NOT_EMPTY")
    private String name;
    @NotEmpty(message = "NOT_EMPTY")
    private String labelIT;
    @NotEmpty(message = "NOT_EMPTY")
    private String labelEN;
    private String entityId;
    @NotEmpty(message = "NOT_EMPTY")
    private String ruleId;
    @NotEmpty(message = "NOT_EMPTY")
    private String ruleDisplayName;
    private List<ComponentDTO> components;
    private String preExecutionScript;
    private String postExecutionScript;
    private String hidingCondition;
    private String disabledCondition;
    private String confirmationMessage;
    private String cssClass;
    private String icon;
    private String iconColor;
    private String type;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;


}
