package it.csa.sinergia.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import it.csa.sinergia.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_USER_PROFILE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class UpdateUserProfileDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrUUID {@value ConstantsDoc#DOC_FIELD_USER_PROFILE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_PROFILE_JCR_UUID)
    @NotNull()
    @NotBlank()
    @Size(max = 50)
    private String jcrUUID;

}
