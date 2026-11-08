package it.csa.sinergia.configurator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_TEMPLATE_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class TemplateAttachmentDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ATTACHMENT_NAME)
    @Size(max = 250)
    private String name;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_TEMPLATE)
    @Positive()
    private Long idTemplate;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ATTACHMENT_FILE)
    private byte[] file;

}
