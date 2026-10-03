package it.csa.sinergia.log.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import it.csa.sinergia.log.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Data
public class BaseConfigLogDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} flagActiveLevelInfo {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_INFO)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 1, message = ConstantsDoc.DOC_MAX_DATA)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    private String flagActiveLevelInfo;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} flagActiveLevelWarning {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_WARNING)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 1, message = ConstantsDoc.DOC_MAX_DATA)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    private String flagActiveLevelWarning;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} flagActiveLevelError {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_ERROR)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 1, message = ConstantsDoc.DOC_MAX_DATA)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    private String flagActiveLevelError;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} flagActiveLevelCritical {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_CRITICAL)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 1, message = ConstantsDoc.DOC_MAX_DATA)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    private String flagActiveLevelCritical;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} quantityLogAvailability {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_QUANTITY_LOG_AVAILABILITY)
    @Positive(message = ConstantsDoc.DOC_NUMBER_FORMAT)
    private int quantityLogAvailability;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public BaseConfigLogDTO() {
        super();
    }

}
