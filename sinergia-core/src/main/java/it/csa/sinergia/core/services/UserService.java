package it.csa.sinergia.core.services;

import it.csa.sinergia.core.model.dto.UserConfigDTO;
import it.csa.sinergia.core.model.dto.UserProfileNotificationDTO;
import it.csa.sinergia.core.utils.ConstantsDoc;

import java.util.List;


/**
 * {@value ConstantsDoc#CLASS_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserService {

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_USER_PROFILE_ACTIVE}
     *
     * @return List
     */
    List<Object> getMyActiveProfiles();

    /**
     * {@value ConstantsDoc#METHOD_PUT_USER_PROFILE_USED}
     *
     * @param itemId {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @return Object
     */
    Object setUserProfileCurrentlyUsed(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_USED}
     *
     * @return Object
     */
    Object getUserProfileCurrentlyUsed();

    /**
     * {@value ConstantsDoc#METHOD_SET_USER_AVATAR}
     *
     * @param fileDTO     {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return Boolean
     */
    Boolean saveAvatar(Object fileDTO);

    /**
     * {@value ConstantsDoc#METHOD_GET_NOTIFICATION_PAGED}
     *
     * @param limit       {@value ConstantsDoc#FIELD_LIMIT}
     * @param offset      {@value ConstantsDoc#FIELD_OFFSET}
     * @param orderBy     {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type        {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @param userConfig  {@value ConstantsDoc#DOC_CLASS_DTO_USER_CONFIG}
     * @return RestResponsePage
     */
    Object getAllPagedUserProfileNotificationsByUserProfile(String limit, String offset, String orderBy, String type, UserConfigDTO userConfig);


    /**
     * {@value ConstantsDoc#DOC_POST_USER_PROFILE_NOTIFICATION}
     *
     * @param userProfileNotificationDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Boolean
     */
    Boolean saveUserProfileNotification(UserProfileNotificationDTO userProfileNotificationDTO);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_NOTIFICATION}
     *
     * @param idUserProfileNotification {@value ConstantsDoc#FIELD_ID_NOTIFICATION}
     * @return Boolean
     */
    Boolean deleteUserProfileNotification(String idUserProfileNotification);

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ}
     *
     * @param idUserProfileNotification {@value ConstantsDoc#FIELD_ID_NOTIFICATION}
     * @return Boolean
     */
    Boolean saveUserProfileNotificationRead(String idUserProfileNotification);

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_UNREAD}
     *
     * @param idUserProfileNotification {@value ConstantsDoc#FIELD_ID_NOTIFICATION}
     * @return Boolean
     */
    Boolean saveUserProfileNotificationUnread(String idUserProfileNotification);

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ_ALL}
     *
     * @return Boolean
     */
    Boolean saveUserProfileNotificationReadAll();

    /**
     * {@value ConstantsDoc#METHOD_COUNT_ALL_UNREAD_NOTIFICATION}
     *
     * @param userConfig  {@value ConstantsDoc#DOC_CLASS_DTO_USER_CONFIG}
     * @return Integer
     */
    Integer getCountAllNotificationsUnreadByUserProfile(UserConfigDTO userConfig);

    /**
     * {@value ConstantsDoc#DOC_GET_ALL_USER_PROFILE_HISTORY_PAGED}
     *
     * @param limit       {@value ConstantsDoc#FIELD_LIMIT}
     * @param offset      {@value ConstantsDoc#FIELD_OFFSET}
     * @param orderBy     {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type        {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @return RestResponsePage
     */
    Object getAllPagedUserProfileHistoriesByUserProfile(String limit, String offset, String orderBy, String type);

}
