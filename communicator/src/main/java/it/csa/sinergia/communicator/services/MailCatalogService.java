package it.csa.sinergia.communicator.services;

import it.csa.sinergia.communicator.model.MailCatalog;
import it.csa.sinergia.communicator.model.dto.MailCatalogDTO;
import it.csa.sinergia.communicator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_MAIL_CATALOG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public interface MailCatalogService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return MailCatalog
     */
    MailCatalog saveMailCatalog(MailCatalog objectBean, MailCatalogDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return MailCatalog
     */
    MailCatalog saveMailCatalog(MailCatalog objectBean);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return MailCatalog
     */
    MailCatalog getMailCatalogByPK(Long id);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteMailCatalog(MailCatalog objectBean);

}
