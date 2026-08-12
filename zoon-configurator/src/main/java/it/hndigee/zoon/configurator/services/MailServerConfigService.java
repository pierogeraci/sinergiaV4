package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.MailServerConfig;
import it.hndigee.zoon.configurator.model.dto.MailServerConfigDTO;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_CONFIG_MAIL_SERVER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface MailServerConfigService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ConfigMailService
     */
    MailServerConfig saveConfigMailServer(MailServerConfig objectBean, MailServerConfigDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteConfigMailServer(MailServerConfig objectBean);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization   {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param senderTypeConfig {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param typeConfig       {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return MailServerConfig
     */
    MailServerConfig getMailServerConfigByOrganizationAndSenderTypeAndTypeConfig(Long idOrganization, String senderTypeConfig, String typeConfig);

}
