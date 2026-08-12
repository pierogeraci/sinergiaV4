package it.hndigee.zoon.configurator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_FILTER_DATA}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class FilterDataCatalogDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_DATA_KEY)
    @NotNull()
    @NotBlank()
    @Size(max = 10)
    private String key;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LABEL_FILTER_MULTILINGUAL)
    @NotNull()
    @NotBlank()
    @Size(max = 5000)
    private String labelDataMultilingual;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_FILTER_DATA_ACTIVE)
    @NotNull()
    @NotBlank()
    @Size(max = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String active;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_FILTER_DATA_SELECTED)
    @NotNull()
    @NotBlank()
    @Size(max = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String selected;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_RSQL_FILTER_DATA)
    @NotNull()
    @NotBlank()
    @Size(max = 5000)
    private String rsql;

}
