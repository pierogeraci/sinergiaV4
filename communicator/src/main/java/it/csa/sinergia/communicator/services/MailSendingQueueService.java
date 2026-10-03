package it.csa.sinergia.communicator.services;

import it.csa.sinergia.communicator.model.MailSendingQueue;
import it.csa.sinergia.communicator.model.dto.MailSendingQueueDTO;
import it.csa.sinergia.communicator.utils.ConstantsDoc;

import java.time.LocalDateTime;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_MAIL_SENDING_QUEUE}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public interface MailSendingQueueService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return MailSendingQueue
     */
    MailSendingQueue saveMailSendingQueue(MailSendingQueue objectBean, MailSendingQueueDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteMailSendingQueue(MailSendingQueue objectBean);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param sendingDate {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<MailSendingQueue> getAllBySendingDateIsLessThanEqual(LocalDateTime sendingDate);

}
