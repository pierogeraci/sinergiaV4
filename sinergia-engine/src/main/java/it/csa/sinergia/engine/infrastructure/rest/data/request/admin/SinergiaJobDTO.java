package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaJobDTO {

    private String id;
    @NotEmpty(message = "NOT_EMPTY")
    private String jobName;
    @NotEmpty(message = "NOT_EMPTY")
    private String label;
    private String entityId;
    private ArrayList<SinergiaPermissionDTO> permissions;
    private ArrayList<SinergiaActionDTO> actions;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
}
