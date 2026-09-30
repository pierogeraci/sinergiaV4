package it.hndigee.zoon.log.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;
import it.hndigee.zoon.log.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_LOG_USER}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Data
public class MyLogUserDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} system {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_SYSTEM)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 100, message = ConstantsDoc.DOC_MAX_DATA)
    private String system;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOwner {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_OWNER_ID)
    @PositiveOrZero(message = ConstantsDoc.DOC_NUMBER_FORMAT)
    private Long idOwner;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUserProfile {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_USER_PROFILE)
    @PositiveOrZero(message = ConstantsDoc.DOC_NUMBER_FORMAT)
    private Long idUserProfile;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} userName {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_USERNAME)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 500, message = ConstantsDoc.DOC_MAX_DATA)
    private String username;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} level {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_LEVEL)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 10, message = ConstantsDoc.DOC_MAX_DATA)
    @Pattern(regexp = "INFO|WARNING|ERROR|CRITICAL", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    private String level;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} activityMultilingual {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 5000, message = ConstantsDoc.DOC_MAX_DATA)
    private String activityMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} descriptionMultilingual {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    @NotBlank(message = ConstantsDoc.DOC_BLANK_DATA)
    @Size(max = 5000, message = ConstantsDoc.DOC_MAX_DATA)
    private String descriptionMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idDataAssociated {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_DATA_ASSOCIATED_ID)
    @Size(max = 500, message = ConstantsDoc.DOC_MAX_DATA)
    private String idDataAssociated;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} additionalData {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_ADDITIONAL_DATA)
    @Size(max = 5000, message = ConstantsDoc.DOC_MAX_DATA)
    private String additionalData;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} additionalDataMultilingual {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_ADDITIONAL_MULTILINGUAL_DATA)
    @Size(max = 5000, message = ConstantsDoc.DOC_MAX_DATA)
    private String additionalDataMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} additionalUserData {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_USER_ADDITIONAL_DATA)
    @Size(max = 5000, message = ConstantsDoc.DOC_MAX_DATA)
    private String additionalUserData;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} additionalUserDataMultilingual {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_USER_ADDITIONAL_MULTILINGUAL_DATA)
    @Size(max = 5000, message = ConstantsDoc.DOC_MAX_DATA)
    private String additionalUserDataMultilingual;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public MyLogUserDTO() {
        super();
    }

}
