package it.csa.sinergia.user.manager.model.dto;

import lombok.Data;

import java.util.LinkedHashMap;

@Data
public class InfoRoleDefinitionAdminDTO {

    private String roleDefinitionAdminId;
    private String name;
    private LinkedHashMap<String, String> descriptionMultilingual;
}
