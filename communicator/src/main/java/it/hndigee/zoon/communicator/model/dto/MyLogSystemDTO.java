package it.hndigee.zoon.communicator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import it.hndigee.zoon.communicator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_LOG_SYSTEM}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Data
public class MyLogSystemDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} system {@value ConstantsDoc#DOC_FIELD_DOC_LOG_SYSTEM}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_SYSTEM)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String system;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOwner {@value ConstantsDoc#DOC_FIELD_DOC_LOG_SYSTEM}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_OWNER_ID)
    @PositiveOrZero()
    private Long idOwner;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUserProfile {@value ConstantsDoc#DOC_FIELD_DOC_LOG_SYSTEM}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_USER_PROFILE)
    @PositiveOrZero()
    private Long idUserProfile;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} userName {@value ConstantsDoc#DOC_FIELD_DOC_LOG_SYSTEM}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_USERNAME)
    @NotNull()
    @NotBlank()
    @Size(max = 500)
    private String username;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} level {@value ConstantsDoc#DOC_FIELD_DOC_LOG_SYSTEM}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_LEVEL)
    @NotNull()
    @NotBlank()
    @Size(max = 10)
    @Pattern(regexp = "INFO|WARNING|ERROR|CRITICAL", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String level;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} activityMultilingual {@value ConstantsDoc#DOC_FIELD_DOC_LOG_SYSTEM}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL)
    @NotNull()
    @NotBlank()
    @Size(max = 5000)
    private String activityMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} descriptionMultilingual {@value ConstantsDoc#DOC_FIELD_DOC_LOG_SYSTEM}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL)
    @NotNull()
    @NotBlank()
    @Size(max = 5000)
    private String descriptionMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idDataAssociated {@value ConstantsDoc#DOC_FIELD_DOC_LOG_SYSTEM}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_DATA_ASSOCIATED_ID)
    @Size(max = 500)
    private String idDataAssociated;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} additionalData {@value ConstantsDoc#DOC_FIELD_DOC_LOG_SYSTEM}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_ADDITIONAL_DATA)
    @Size(max = 5000)
    private String additionalData;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public MyLogSystemDTO() {
        super();
    }

}
