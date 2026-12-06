package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaWorkflowDTO {

    private String id;
    @NotEmpty(message = "NOT_EMPTY")
    private String name;
    private String label;
    @NotEmpty(message = "NOT_EMPTY")
    private String entityId;
    private SinergiaProcessDTO process;
    private java.util.List<it.csa.sinergia.engine.domain.model.SinergiaDataBinding> dataBindings;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
}
