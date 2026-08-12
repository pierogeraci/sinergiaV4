package it.hndigee.zoon.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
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
public class ItemNotificationUpdateDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ITEM_JCR_UUID)
    @NotNull()
    @NotBlank()
    @Size(max = 50)
    private String itemJcrUUID;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ITEM_TITLE)
    @NotNull()
    @NotBlank()
    @Size(max = 1000)
    private String itemTitle;

}
