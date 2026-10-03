package it.csa.sinergia.user.manager.services;

import it.csa.sinergia.user.manager.model.User;
import it.csa.sinergia.user.manager.model.UserProfile;
import it.csa.sinergia.user.manager.model.UserProfileNotification;
import it.csa.sinergia.user.manager.model.dto.ItemNotificationUpdateDTO;
import it.csa.sinergia.user.manager.model.dto.UserProfileNotificationDTO;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_USER_PROFILE_NOTIFICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserProfileNotificationService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO      {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return UserProfileNotification
     */
    UserProfileNotification saveUserProfileNotification(UserProfileNotificationDTO objectDTO);

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean saveUserProfileNotificationRead(UserProfileNotification objectBean);

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_UNREAD}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean saveUserProfileNotificationUnread(UserProfileNotification objectBean);

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ_ALL}
     *
     * @return Boolean
     */
    Boolean saveAllNotificationByUserProfileRead();

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return Boolean
     */
    Boolean updateNotificationsItemData(ItemNotificationUpdateDTO objectDTO);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_NOTIFICATION}
     *
     * @param itemJcrUUID {@value ConstantsDoc#DOC_DELETE_BY}
     * @return Boolean
     */
    Boolean deleteNotificationsByJcrUUID(String itemJcrUUID);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param userProfile {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean deleteUserProfile(UserProfile userProfile);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param user {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean deleteUser(User user);

}
