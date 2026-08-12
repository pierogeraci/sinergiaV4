package it.hndigee.zoon.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import javax.persistence.Id;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

@Data
@Slf4j
public class AppDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    private Long id;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_NAME)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private Multilingual nameMultilingual;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL)
    @NotNull()
    @NotBlank()
    @Size(max = 5000)
    private Multilingual descriptionMultilingual;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_IMAGE)
    private String image;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_CODE)
    private String code;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_COLOR)
    private String color;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_LIST_ENTITY)
    @NotNull()
    @NotBlank()
    private List<AppKeyLabelDTO> entityList;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_LIST_ID_ROLE)
    @NotNull()
    @NotBlank()
    private List<AppKeyLabelDTO> roleList;
}


