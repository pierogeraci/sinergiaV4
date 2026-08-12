package it.hndigee.zoon.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_ROLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class UpdateRoleDefinitionAdminDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrUUID {@value ConstantsDoc#DOC_FIELD_ROLE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ROLE_JCR_UUID)
    @NotNull()
    @NotBlank()
    @Size(max = 50)
    private String jcrUUID;

}
