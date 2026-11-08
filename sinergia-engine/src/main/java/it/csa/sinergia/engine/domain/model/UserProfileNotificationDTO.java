package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileNotificationDTO {

    private String entityColor;
    private String entityJcrName;
    private String entityLabelMultilingual;
    private String itemJcrUUID;
    private String itemTitle;
    private String message;
    private String userJcrUUIDNotificationSender;
    private String userProfileJcrUUID;

    public UserProfileNotificationDTO(String userJcrUUIDNotificationSender, String userProfileJcrUUID, String message) {
        this.userJcrUUIDNotificationSender = userJcrUUIDNotificationSender;
        this.userProfileJcrUUID = userProfileJcrUUID;
        this.message = message;
    }

    public UserProfileNotificationDTO(String userJcrUUIDNotificationSender, String userProfileJcrUUID, String message, String itemId, String itemTitle, String itemEntityType) {
        this.userJcrUUIDNotificationSender = userJcrUUIDNotificationSender;
        this.userProfileJcrUUID = userProfileJcrUUID;
        this.message = message;
        this.itemJcrUUID = itemId;
        this.itemTitle = itemTitle;
        this.entityJcrName = itemEntityType;
    }

}

