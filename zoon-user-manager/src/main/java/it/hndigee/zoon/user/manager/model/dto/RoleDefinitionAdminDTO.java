package it.hndigee.zoon.user.manager.model.dto;

import it.hndigee.zoon.zoon_utils.utils.Multilingual;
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
