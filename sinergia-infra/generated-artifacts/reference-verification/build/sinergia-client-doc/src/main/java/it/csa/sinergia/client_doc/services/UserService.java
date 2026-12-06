package it.csa.sinergia.client_doc.services;

import it.csa.sinergia.client_doc.utils.ConstantsDoc;
import org.springframework.web.multipart.MultipartFile;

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

    Object getSearchableEntities();

    /** Entità destinazione proponibili nella ricerca per referenza (decise dall'engine per il profilo). */
    Object getReferenceSearchEntities();

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_USER_PROFILE_ACTIVE}
     *
     * @return Object
     */
    Object getAllUserProfileActive();

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_USED}
     *
     * @return Object
     */
    Object getUserProfileCurrentlyUsed();

    /**
     * {@value ConstantsDoc#METHOD_PUT_USER_PROFILE_USED}
     *
     * @param itemId {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @return Object
     */
    Object setUserProfileCurrentlyUsed(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_GET_HISTORY_PROFILE_PAGED}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param offset  {@value ConstantsDoc#FIELD_OFFSET}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @return Object
     */
    Object getAllPagedUserProfileHistoriesByUserProfile(String limit, String offset, String orderBy, String type);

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
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_UNREAD}
     *
     * @param idUserProfileNotification {@value ConstantsDoc#FIELD_ID_NOTIFICATION}
     * @return Boolean
     */
    Boolean saveUnreadUserProfileNotification(String idUserProfileNotification);

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ_ALL}
     *
     * @return Boolean
     */
    Boolean saveReadAllUserProfileNotification();

    /**
     * {@value ConstantsDoc#METHOD_COUNT_ALL_UNREAD_NOTIFICATION}
     *
     * @return Integer
     */
    Integer getCountAllNotificationsUnreadByUserProfile();

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_TO_DO_CHART}
     *
     * @return Object
     */
    Object getUserProfileToDoChart();

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_TO_DO_OTHERS_CHART}
     *
     * @return Object
     */
    Object getUserProfileToDoOthersChart();

    /**
     * {@value ConstantsDoc#METHOD_SET_USER_AVATAR}
     *
     * @param file {@value ConstantsDoc#FIELD_FILE}
     * @return Integer
     */
    Object saveAvatar(MultipartFile file);

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_APP}
     *
     * @param code      {@value ConstantsDoc#FIELD_CODE_APP}
     * @param objectDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Object
     */
    Object updateApp(String code, Object objectDTO);

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_LAST_OPEN_APP}
     *
     * @param code {@value ConstantsDoc#FIELD_CODE_APP}
     * @return Object
     */
    Object updateLastOpenApp(String code);

    /**
     * {@value ConstantsDoc#METHOD_GET_ENTITY_CONFIG}
     *
     * @param entityTypes {@value ConstantsDoc#FIELD_ENTITY_TYPE_LIST}
     * @return Object
     */
    Object getUserProfileEntitiesConfig(String entityTypes);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ENTITY_CONFIG_VISIBLE_COLUMN}
     *
     * @param entityType                      {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param entityPropertyVisibleConfigList {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Object
     */
    Object configUserSetEntityTableVisibleColumns(String entityType, Object entityPropertyVisibleConfigList);

    /**
     * {@value ConstantsDoc#METHOD_POST_QUERY}
     *
     * @param collectionName
     * @param search         {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object findPagedItemsByFilters(String collectionName, Object search);

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_MULTI_ITEM_ACTION}
     *
     * @param actionName     {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param jcrUUIDList    {@value ConstantsDoc#FIELD_ITEM_JCR_UUID_LIST}
     * @param collectionName
     * @return Object
     */
    Object runActionOnItems(String actionName, List<String> jcrUUIDList, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_USER_TAG}
     *
     * @return Object
     */
    Object getAllUserProfileTags();

    /**
     * {@value ConstantsDoc#METHOD_POST_USER_TAG}
     *
     * @param tag            {@value ConstantsDoc#FIELD_TAG}
     * @param collectionName
     * @return Object
     */
    Boolean saveUserProfileTag(String tag, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_USER_TAG}
     *
     * @param tagId {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return Object
     */
    Boolean deleteUserProfileTag(String tagId);

}
