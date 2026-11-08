package it.csa.sinergia.communicator.services;

import it.csa.sinergia.communicator.model.MailSendingQueue;
import it.csa.sinergia.communicator.model.dto.MailSendingQueueDTO;
import it.csa.sinergia.communicator.repository.MailSendingQueueRepository;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_MAIL_SENDING_QUEUE}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Slf4j
@Service
public class MailSendingQueueServiceImpl implements MailSendingQueueService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param mylog      {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public MailSendingQueueServiceImpl(LogService mylog, MailSendingQueueRepository repository) {
        this.mylog = mylog;
        this.repository = repository;
    }

    private final LogService mylog;

    private final MailSendingQueueRepository repository;

    @Override
    public MailSendingQueue saveMailSendingQueue(MailSendingQueue objectBean, MailSendingQueueDTO objectDTO) {
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        mylog.saveLogSystemInfo("saveMailSendingQueue", "DOC_SAVE");
        return objectBean;
    }

    @Override
    public Boolean deleteMailSendingQueue(MailSendingQueue objectBean) {
        repository.deleteById(objectBean.getId());
        mylog.saveLogSystemInfo("deleteMailSendingQueue", "DOC_DELETE_BY");
        return Boolean.TRUE;
    }

    @Override
    public List<MailSendingQueue> getAllBySendingDateIsLessThanEqual(LocalDateTime sendingDate) {
        mylog.saveLogSystemInfo("getAllBySendingDateIsLessThanEqual", "DOC_FIND_BY_FILTERS");
        return repository.getAllBySendingDateIsLessThanEqual(sendingDate);
    }

    private MailSendingQueue setBeanFromDTO(MailSendingQueue objectBean, MailSendingQueueDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new MailSendingQueue();
        }
        objectBean.setActiveTls(objectDTO.getActiveTls());
        objectBean.setCreationDate(objectDTO.getCreationDate());
        objectBean.setSenderMailAddress(objectDTO.getSenderMailAddress());
        objectBean.setNameTemplate(objectDTO.getNameTemplate());
        objectBean.setPassword(objectDTO.getPassword());
        objectBean.setServerProtocol(objectDTO.getSenderServer());
        objectBean.setSendingDate(objectDTO.getSendingDate());
        objectBean.setServerOutputAddressName(objectDTO.getServerOutputAddressName());
        objectBean.setServerOutputPort(objectDTO.getServerOutputPort());
        objectBean.setSystem(objectDTO.getSystem());
        objectBean.setUsername(objectDTO.getUsername());
        objectBean.setIdMail(objectDTO.getIdMail());
        return objectBean;
    }

}
