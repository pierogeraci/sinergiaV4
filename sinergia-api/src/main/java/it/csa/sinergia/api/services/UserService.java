package it.csa.sinergia.api.services;

import it.csa.sinergia.api.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserService {

    /**
     * {@value ConstantsDoc#METHOD_GET_ENTITY_LIST}
     *
     * @return Object
     */
    Object getEntitiesUsersProfiles();

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_USER_PROFILE_ACTIVE}
     *
     * @return List
     */
    List<Object> getAllUserProfiles();

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_USED}
     *
     * @return UserProfileDTO
     */
    Object getUserProfileCurrentlyUsed();

    /**
     * {@value ConstantsDoc#METHOD_PUT_USER_PROFILE_USED}
     *
     * @param jcrUUID {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @return Object
     */
    Object setUserProfileCurrentlyUsed(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_GET_ENTITY_CONFIG}
     *
     * @param entityTypes {@value ConstantsDoc#FIELD_ENTITY_TYPE_LIST}
     * @return Object
     */
    Object getUserProfileEntitiesConfig(String entityTypes);

    /**
     * {@value ConstantsDoc#METHOD_POST_QUERY}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object findPagedItemsByFilters(String limit, String orderBy, String type, Object search);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return Object
     */
    Object deleteQuery(String searchId);

    /**
     * {@value ConstantsDoc#METHOD_GET_NEXT_PAGE_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return Object
     */
    Object getPage(String searchId);

    /**
     * {@value ConstantsDoc#METHOD_COUNT_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return Object
     */
    Object getCount(String searchId);

    /**
     * {@value ConstantsDoc#METHOD_GET_CONFIG_WIDGETS}
     *
     * @return Object
     */
    Object getWidgetsConfigs();

    /**
     * {@value ConstantsDoc#METHOD_COUNT_ALL_UNREAD_NOTIFICATION}
     *
     * @return Integer
     */
    Integer getCountAllNotificationsUnreadByUserProfile();

    /**
     * {@value ConstantsDoc#METHOD_GET_NOTIFICATION_PAGED}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param offset  {@value ConstantsDoc#FIELD_OFFSET}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @return Object
     */
    Object getAllPagedUserProfileNotificationsItemsByUserProfile(String limit, String offset, String orderBy, String type);

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ}
     *
     * @param idUserProfileNotification {@value ConstantsDoc#FIELD_ID_NOTIFICATION}
     * @return Boolean
     */
    Boolean saveReadUserProfileNotification(String idUserProfileNotification);

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ_ALL}
     *
     * @return Boolean
     */
    Boolean saveReadAllUserProfileNotification();
}
