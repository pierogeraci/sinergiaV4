package it.csa.sinergia.log.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import it.csa.sinergia.log.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.PositiveOrZero;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Data
public class ConfigLogDTO extends BaseConfigLogDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOwner {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_OWNER_ID)
    @PositiveOrZero(message = ConstantsDoc.DOC_NUMBER_FORMAT)
    private Long idOwner;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} type {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_TYPE)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 10, message = ConstantsDoc.DOC_MAX_DATA)
    private String type;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} system {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_SYSTEM)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 100, message = ConstantsDoc.DOC_MAX_DATA)
    private String system;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public ConfigLogDTO() {
        super();
    }

}
