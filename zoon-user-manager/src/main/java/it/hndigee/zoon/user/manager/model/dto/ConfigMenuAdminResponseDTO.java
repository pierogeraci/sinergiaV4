package it.hndigee.zoon.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_CONFIG_MENU_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class ConfigMenuAdminResponseDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Size(max = 50)
    private Long id;

    // TODO commento swagger
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_EXTERNAL_PATH)
    @Size(max = 1)
    private String favorite;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_ICON)
    @Size(max = 50)
    private String icon;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_EXTERNAL_PATH)
    @Size(max = 1)
    private String externalPath;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MENU_EXTERNAL_PATH)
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
    private Multilingual labelMultilingual;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_CHILDREN_MENU)
    private List<ConfigMenuAdminResponseDTO> children = new ArrayList<>();

}
