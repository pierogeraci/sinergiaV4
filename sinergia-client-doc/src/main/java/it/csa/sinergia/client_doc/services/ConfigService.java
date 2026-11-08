package it.csa.sinergia.client_doc.services;

import it.csa.sinergia.client_doc.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_ZOON_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface ConfigService {

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_USER_LANGUAGE_USED}
     *
     * @param language {@value ConstantsDoc#FIELD_LANGUAGE}
     * @return Boolean
     */
    Boolean setUserCurrentLanguage(String language);

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_USER_NOTIFICATIONS_CONFIG}
     *
     * @param notificationQuantityMax      {@value ConstantsDoc#FIELD_NOTIFICATION_QUANTITY_MAX}
     * @param notificationQuantityValidity {@value ConstantsDoc#FIELD_NOTIFICATION_QUANTITY_VALIDITY}
     * @return Boolean
     */
    Boolean setUserConfigNotifications(String notificationQuantityMax, String notificationQuantityValidity);

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_CONFIG}
     *
     * @return Object
     */
    Object getUserConfig();

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_LOGO}
     *
     * @return Object
     */
    Object getOrganizationLogo();

    /**
     * {@value ConstantsDoc#METHOD_GET_CONFIG_FILTERS_ACTIVE}
     *
     * @return Object
     */
    Object getFilterConfigsActive();

    /**
     * {@value ConstantsDoc#METHOD_GET_CONFIG_WIDGETS}
     *
     * @return Object
     */
    Object getWidgetsConfigs();

}
