package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class RoleDto {
    private String id;
    private String label;
    private String name;
    private Boolean enabled;
    private Boolean searchable;
    private String associatedGroupId;
    private String associatedGroupName;
    private String applicationRoleKey;
    private String applicationRoleName;
    private String keycloakId;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
    private String cancellationUser;
    private Date cancellationDate;
    private Date endDate;
    private List<UserDto> UserList;
}