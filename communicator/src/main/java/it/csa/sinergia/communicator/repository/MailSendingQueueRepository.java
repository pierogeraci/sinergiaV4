package it.csa.sinergia.communicator.repository;

import it.csa.sinergia.communicator.model.MailSendingQueue;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.QueryHints;

import javax.persistence.LockModeType;
import javax.persistence.QueryHint;
import java.time.LocalDateTime;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_MAIL_SENDING_QUEUE}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public interface MailSendingQueueRepository extends BaseAbstractRepository<MailSendingQueue, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_ALL_MAIL_TO_BE_SENT}
     *
     * @param sendingDate {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "javax.persistence.lock.timeout", value = "1000")})
    List<MailSendingQueue> getAllBySendingDateIsLessThanEqual(LocalDateTime sendingDate);

}
