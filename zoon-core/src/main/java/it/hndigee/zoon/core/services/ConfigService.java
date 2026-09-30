package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.model.dto.UserConfigDTO;
import it.hndigee.zoon.core.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;

import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_ZOON_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface ConfigService {

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_LOGO}
     *
     * @return Object
     */
    Object getOrganizationLogo();

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_USER_LANGUAGE_USED}
     *
     * @param language    {@value ConstantsDoc#FIELD_LANGUAGE}
     * @return Boolean
     */
    Boolean configUserSetCurrentLanguage(String language);

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_USER_NOTIFICATIONS_CONFIG}
     *
     * @param notificationQuantityMax      {@value ConstantsDoc#FIELD_NOTIFICATION_QUANTITY_MAX}
     * @param notificationQuantityValidity {@value ConstantsDoc#FIELD_NOTIFICATION_QUANTITY_VALIDITY}
     * @return Boolean
     */
    Boolean configUserSetNotifications(String notificationQuantityMax, String notificationQuantityValidity);

    /**
     * {@value ConstantsDoc#DOC_GET_USER_CONFIG}
     *
     * @return Object
     */
    UserConfigDTO getUserConfig();

    /**
     * {@value ConstantsDoc#DOC_GET_JCR_SERVER_CONFIG}
     *
     * @return FrameworkServerConfigDTO
     */
    FrameworkServerConfigDTO getFrameworkServerConfig();

    /**
     * {@value ConstantsDoc#DOC_GET_JCR_SERVER_CONFIG}
     *
     * @param idOrganization {@value ConstantsDoc#FIELD_ID_ORGANIZATION}
     * @return FrameworkServerConfigDTO
     */
    FrameworkServerConfigDTO getFrameworkServerConfigByOrganization(String idOrganization);

    /**
     * {@value ConstantsDoc#DOC_GET_JCR_SERVER_CONFIG}
     *
     * @param domainUrl {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return FrameworkServerConfigDTO
     */
    FrameworkServerConfigDTO getFrameworkServerConfigByDomainUrl(String domainUrl);

    /**
     * {@value ConstantsDoc#DOC_GET_JCR_SERVER_CONFIG}
     *
     * @return FrameworkServerConfigDTO[]
     */
    List<FrameworkServerConfigDTO> getAllFrameworkServerConfig();

    /**
     * {@value ConstantsDoc#DOC_GET_MAIL_SERVER_CONFIG}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object saveMailTemplateAttachment(Object objectDTO);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ENTITY_CONFIG_VISIBLE_COLUMN}
     *
     * @param entityType        {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param entityTableConfig {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Boolean
     */
     Boolean configUserSetEntityTableVisibleColumns(String entityType, Object entityTableConfig);

    /**
     * {@value ConstantsDoc#METHOD_GET_CONFIG_FILTERS_ACTIVE}
     *
     * @return Object
     */
    Object getFilterConfigsActive();

}
