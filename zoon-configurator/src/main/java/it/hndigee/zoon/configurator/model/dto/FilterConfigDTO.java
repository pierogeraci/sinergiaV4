package it.hndigee.zoon.configurator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_FILTER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class FilterConfigDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ORGANIZATION)
    private Long idOrganization;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_FILTER_NAME)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String filterName;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LABEL_MULTILINGUAL)
    @NotNull()
    @NotBlank()
    @Size(max = 5000)
    private String labelMultilingual;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_FILTER)
    @NotNull()
    @NotBlank()
    @Size(max = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String active;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_GROUPED_FILTER)
    @NotNull()
    @NotBlank()
    @Size(max = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String grouped;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORDER_FILTER)
    @NotNull()
    @NotBlank()
    @Size(max = 20)
    private String type;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORDER_FILTER)
    @Positive()
    private Long order;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_RSQL_FILTER)
    @NotNull()
    @NotBlank()
    @Size(max = 5000)
    private String rsql;

}
