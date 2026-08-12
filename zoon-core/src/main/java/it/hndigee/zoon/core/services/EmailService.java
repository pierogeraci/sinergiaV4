package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.utils.ConstantsDoc;

import java.util.Map;

/**
 * {@value ConstantsDoc#CLASS_EMAIL}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EmailService {

    /**
     * {@value ConstantsDoc#DOC_POST_SEND_MAIL}
     *
     * @param idOrganization {@value ConstantsDoc#FIELD_ID_ORGANIZATION}
     * @param emailAddress   {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param language       {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param templateName   {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param mapTemplate    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Boolean
     */

    Boolean sendMailUser(Long idOrganization, String emailAddress, String language, String templateName, Map<String, Object> mapTemplate);

    /**
     * {@value ConstantsDoc#DOC_POST_SEND_MAIL}
     *
     * @param idOrganization  {@value ConstantsDoc#FIELD_ID_ORGANIZATION}
     * @param to              {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param cc              {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param bcc             {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param subject         {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param tpl_inv_cfz     {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param language        {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param templateName    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param mapTemplateMail {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Boolean
     */
    Boolean sendFullMail(Long idOrganization, String to, String cc, String bcc, String subject, String tpl_inv_cfz, String language, String templateName, Map<String, Object> mapTemplateMail);

}
