package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_APP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface AppService {

    /**
     * {@value ConstantsDoc#METHOD_GET_ADMIN_APP}
     *
     * @param id          {@value ConstantsDoc#FIELD_ID_APP}
     * @return Object
     */
    Object getAdminApp(String id);

    /**
     * {@value ConstantsDoc#METHOD_POST_ADMIN_APP}
     *
     * @param appObject {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Object
     */
    Object createApp(Object appObject);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ADMIN_APP}
     *
     * @param id        {@value ConstantsDoc#FIELD_ID_APP}
     * @param appObject {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Object
     */
    Object updateAppAdmin(String id, Object appObject);

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_CLIENT_APP}
     *
     * @param code      {@value ConstantsDoc#FIELD_CODE_APP}
     * @param appObject {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Object
     */
    Object updateAppClient(String code, Object appObject);

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_LAST_OPEN_APP}
     *
     * @param code {@value ConstantsDoc#FIELD_CODE_APP}
     * @return Object
     */
    Object updateLastOpenApp(String code);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ADMIN_APP}
     *
     * @param id {@value ConstantsDoc#FIELD_ID_APP}
     * @return Object
     */
    Object deleteApp(String id);

    /**
     * {@value ConstantsDoc#METHOD_GET_ADMIN_ALL_APPS}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param offset  {@value ConstantsDoc#FIELD_OFFSET}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object getAllPagedApps(String search, String limit, String offset, String orderBy, String type);

    /**
     * {@value ConstantsDoc#METHOD_GET_APPS_USER_PROFILES}
     *
     * @return Object
     */
    Object getAppsByProfile();
}
