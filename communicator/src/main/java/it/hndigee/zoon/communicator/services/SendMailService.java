package it.hndigee.zoon.communicator.services;

import it.hndigee.zoon.communicator.model.dto.MailDTO;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_SEND_MAIL}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public interface SendMailService {

    /**
     * {@value ConstantsDoc#DOC_SEND_MAIL_FROM_QUEUE}
     */
    void sendMailFromQueue();

    /**
     * {@value ConstantsDoc#DOC_SEND_EMAIL}
     *
     * @param mailDTO {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */

    Boolean sendMail(MailDTO mailDTO);

}
