package it.csa.sinergia.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import it.csa.sinergia.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_CONFIG_MENU_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class ConfigMenuAdminDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ORGANIZATION)
    private Long idMenuRelated;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_ICON)
    @Size(max = 50)
    private String icon;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_EXTERNAL_PATH)
    @Size(max = 1)
    private String externalPath;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_PERSISTENT)
    @Size(max = 1)
    private String persistent;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_PATH)
    @Size(max = 50)
    private String path;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_ORDER)
    @NotNull()
    @NotBlank()
    private Long order;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_KEY)
    @NotNull()
    @NotBlank()
    @Size(max = 50)
    private String key;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_STYLE)
    @Size(max = 100)
    private String style;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_LABEL_MULTILINGUAL)
    @NotNull()
    @NotBlank()
    private String labelMultilingual;

}
