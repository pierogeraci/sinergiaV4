package it.hndigee.zoon.configurator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_USER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class UserConfigDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_ID)
    @Positive()
    private Long idUser;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_NOTIFICATION_QUANTITY_MAX)
    @Positive()
    private Long notificationQuantityMax;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_NOTIFICATION_VALIDITY_MAX)
    @Positive()
    private Long notificationQuantityValidity;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APPLICATION_LANGUAGE)
    @NotNull()
    @NotBlank()
    @Size(max = 2)
    @Pattern(regexp = "IT|EN", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String applicationLanguage;

}
