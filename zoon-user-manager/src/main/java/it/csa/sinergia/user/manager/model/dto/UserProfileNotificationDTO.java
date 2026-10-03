package it.csa.sinergia.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import it.csa.sinergia.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_USER_PROFILE_NOTIFICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class UserProfileNotificationDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} userJcrUUIDNotificationSender {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_JCR_UUID)
    @NotNull()
    @NotBlank()
    @Size(max = 50)
    private String userJcrUUIDNotificationSender;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} userProfileJcrUUID {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_JCR_UUID)
    @NotNull()
    @NotBlank()
    @Size(max = 50)
    private String userProfileJcrUUID;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} message {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_NOTIFICATION_MESSAGE)
    @NotNull()
    @NotBlank()
    @Size(max = 1000)
    private String message;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} itemJcrUUID {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ITEM_JCR_UUID)
    @Size(max = 50)
    private String itemJcrUUID;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} itemTitle {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ITEM_TITLE)
    @Size(max = 1000)
    private String itemTitle;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityJcrName {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ITEM_JCR_NAME)
    @Size(max = 1000)
    private String entityJcrName;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityLabelMultilingual {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ITEM_JCR_NAME)
    @Size(max = 5000)
    private String entityLabelMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityColor {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ITEM_JCR_NAME)
    @Size(max = 10)
    private String entityColor;

}
