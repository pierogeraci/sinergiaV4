package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;


@Data
public class GroupDto {
    private String id;
    private String containerGroup;
    private String keycloakId;
    private String label;
    private String name;
    private boolean enabled;
    private boolean searchable;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String creationUser;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Date creationDate;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Date modificationDate;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String modificationUser;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String cancellationUser;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Date cancellationDate;
    private List<GroupDto> childrenGroups;
    private List<RoleDto> childrenRoles;
    private String parentId;
    private String tenantId;


}
