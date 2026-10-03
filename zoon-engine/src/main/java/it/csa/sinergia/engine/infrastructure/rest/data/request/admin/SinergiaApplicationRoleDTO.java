package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaApplicationRoleDTO  {

    @NotEmpty(message = "NOT_EMPTY")
    private String id;
    private String parentId;
    @NotEmpty(message = "NOT_EMPTY")
    private String roleName;
    private String description;
    private List<SinergiaJobDTO> sinergiaJobs;
    private Date creationDate;
    private Date modificationDate;

}
