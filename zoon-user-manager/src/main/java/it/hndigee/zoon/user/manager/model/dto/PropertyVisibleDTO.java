package it.hndigee.zoon.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_USER_PROFILE_ENTITY_PROPERTY_VISIBLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class PropertyVisibleDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ENTITY_ACTION_JCR_PROPERTY_NAME)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String propertyName;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ENTITY_ACTION_JCR_PROPERTY_NAME)
    @Size(max = 100)
    private String propertyRelatedName;

}
