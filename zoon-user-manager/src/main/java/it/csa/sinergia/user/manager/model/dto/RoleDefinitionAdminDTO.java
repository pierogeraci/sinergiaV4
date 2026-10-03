package it.csa.sinergia.user.manager.model.dto;

import it.csa.sinergia.utils.utils.Multilingual;
import lombok.Data;

@Data
public class RoleDefinitionAdminDTO extends RoleDefinitionAdminUpdateDTO {

    private Multilingual repr;

    private String jcrUUID;

    private Object creationDate;

    private Object lastModified;

    private Object creator;

    private Object lastModifiedBy;
}
