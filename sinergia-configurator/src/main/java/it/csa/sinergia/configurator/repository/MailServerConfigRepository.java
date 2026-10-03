package it.csa.sinergia.configurator.repository;

import it.csa.sinergia.configurator.model.MailServerConfig;
import it.csa.sinergia.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_CONFIG_MAIL_SERVER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface MailServerConfigRepository extends BaseAbstractRepository<MailServerConfig, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization   {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param senderTypeConfig {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param typeConfig       {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return MailServerConfig
     */
    MailServerConfig getMailServerConfigByIdOrganizationEqualsAndSenderTypeConfigEqualsAndTypeConfigEquals(Long idOrganization, String senderTypeConfig, String typeConfig);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param senderTypeConfig {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param typeConfig       {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return MailServerConfig
     */
    MailServerConfig getMailServerConfigByIdOrganizationIsNullAndSenderTypeConfigEqualsAndTypeConfigEquals(String senderTypeConfig, String typeConfig);

}
