package it.csa.sinergia.communicator.repository;

import it.csa.sinergia.communicator.model.MailAttachment;
import it.csa.sinergia.communicator.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_MAIL_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public interface MailAttachmentRepository extends BaseAbstractRepository<MailAttachment, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_ALL}
     *
     * @param idMail {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<MailAttachment> getMailAttachmentsByIdMailEquals(Long idMail);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return MailAttachment
     */
    MailAttachment getMailAttachmentByIdEquals(Long id);

}
