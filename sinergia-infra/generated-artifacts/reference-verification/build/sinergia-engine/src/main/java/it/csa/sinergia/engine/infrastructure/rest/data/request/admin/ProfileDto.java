package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import lombok.Data;

import java.util.Date;

@Data
public class ProfileDto {
    private String id;
    private String name;
    private String roleId;
    private String roleName;
    private String userId;
    private String userFullName;
    private String email;
    private String label;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
    private String cancellationUser;
    private Date cancellationDate;
    private Date endDate;
    private Boolean enabled;
    private Boolean searchable;
}
