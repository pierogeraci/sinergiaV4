package it.csa.sinergia.configurator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_TEMPLATE_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class TemplateCatalogDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ORGANIZATION)
    private Long idOrganization;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TEMPLATE_NAME)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String templateName;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE)
    @NotNull()
    @NotBlank()
    @Size(max = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String active;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APPLICATION_LANGUAGE)
    @NotNull()
    @NotBlank()
    @Size(max = 2)
    @Pattern(regexp = "IT|EN", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String templateLanguage;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APPLICATION_LANGUAGE)
    @NotNull()
    @NotBlank()
    @Size(max = 1000)
    private String templateSubject;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TEMPLATE)
    @NotNull()
    @NotBlank()
    @Size(max = 20000)
    private String template;

}
