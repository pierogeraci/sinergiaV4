package it.hndigee.zoon.communicator.services;

import it.hndigee.zoon.communicator.model.MailAttachment;
import it.hndigee.zoon.communicator.model.dto.MailAttachmentDTO;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_MAIL_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public interface MailAttachmentService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return MailAttachment
     */
    MailAttachment saveMailAttachment(MailAttachment objectBean, MailAttachmentDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param idMailAssociated {@value ConstantsDoc#DOC_USED_ID_MAIL_ASSOCIATED}
     * @param file             {@value ConstantsDoc#DOC_USED_FILE}
     * @return MailAttachment
     * @throws java.io.IOException IOException
     */
    MailAttachment uploadMailAttachment(String idMailAssociated, MultipartFile file) throws IOException;

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idMail {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<MailAttachment> getMailAttachmentsByIdMailEquals(Long idMail);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteMailAttachment(MailAttachment objectBean);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param idMailAssociated {@value ConstantsDoc#DOC_USED_ID_MAIL_ASSOCIATED}
     * @return Boolean
     */
    Boolean deleteMailAttachmentsByMail(Long idMailAssociated);

}
