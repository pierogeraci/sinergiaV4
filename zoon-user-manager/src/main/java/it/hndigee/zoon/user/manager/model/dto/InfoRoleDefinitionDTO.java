package it.hndigee.zoon.user.manager.model.dto;

import lombok.Data;

import java.util.LinkedHashMap;

@Data
public class InfoRoleDefinitionDTO {

    private String roleDefinitionId;
    private String name;
    private LinkedHashMap<String, String> descriptionMultilingual;
}
