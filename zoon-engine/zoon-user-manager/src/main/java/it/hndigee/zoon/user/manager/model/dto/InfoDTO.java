package it.hndigee.zoon.user.manager.model.dto;

import lombok.Data;

@Data
public class InfoDTO {

    private InfoProfileDTO profile;
    private InfoUserDTO user;
    private InfoRoleDTO role;
    private InfoRoleDefinitionDTO roleDefinition;
    private InfoGroupDTO group;
    private Boolean useActiveDirectory;
    private Boolean superAdmin;
}
