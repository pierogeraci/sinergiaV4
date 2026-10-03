package it.csa.sinergia.engine.infrastructure.rest.data.response.admin;

import lombok.Data;
import java.time.Instant;
import java.util.List;

@Data
public class RoleDto {

    private String id;
    private String name;
    private Boolean enabled;
    private Boolean searchable;

    private String associatedGroupId;
    private String associatedGroupName;

    private String applicationRoleKey;
    private String applicationRoleName;



}
