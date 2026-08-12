package it.hndigee.zoon.core.model.dto;

import it.hndigee.zoon.core.utils.ConstantsDoc;
import lombok.Data;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_USER_PROFILE_NOTIFICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class UserProfileNotificationDTO {

    private String userJcrUUIDNotificationSender;

    private String userProfileJcrUUID;

    private String message;

    private String itemId;

    private String itemTitle;

    private String entityJcrName;

    private String entityLabelMultilingual;

    private String entityColor;

}
