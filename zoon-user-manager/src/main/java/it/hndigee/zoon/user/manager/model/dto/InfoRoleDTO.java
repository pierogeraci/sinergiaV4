package it.hndigee.zoon.user.manager.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class InfoRoleDTO {

    private String roleId;
    private String name;
    private Object descriptionMultilingual;
    private String roleDefinitionId;
    private String groupId;
    private List<String> profileIdList;
}
