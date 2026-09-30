package it.hndigee.zoon.communicator.services;

import it.hndigee.zoon.communicator.model.MailAttachment;
import it.hndigee.zoon.communicator.model.dto.MailAttachmentDTO;
import it.hndigee.zoon.communicator.repository.MailAttachmentRepository;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_MAIL_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Slf4j
@Service
public class MailAttachmentServiceImpl implements MailAttachmentService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param mylog      {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public MailAttachmentServiceImpl(LogService mylog, MailAttachmentRepository repository) {
        this.mylog = mylog;
        this.repository = repository;
    }

    private final LogService mylog;

    private final MailAttachmentRepository repository;

    @Override
    public MailAttachment saveMailAttachment(MailAttachment objectBean, MailAttachmentDTO objectDTO) {
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        mylog.saveLogSystemInfo("saveMailAttachment", "DOC_SAVE");
        return objectBean;
    }

    @Override
    public MailAttachment uploadMailAttachment(String idMailAssociated, MultipartFile file) throws IOException {
        MailAttachment objectBean = new MailAttachment();
        MailAttachmentDTO objectDTO = new MailAttachmentDTO();
        objectDTO.setFile(file.getBytes());
        objectDTO.setName(file.getOriginalFilename());
        objectDTO.setIdMail(Long.parseLong(idMailAssociated));
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        mylog.saveLogSystemInfo("saveMailAttachment", "DOC_SAVE");
        return objectBean;
    }

    @Override
    public List<MailAttachment> getMailAttachmentsByIdMailEquals(Long idMail) {
        mylog.saveLogSystemInfo("getMailAttachmentsByIdMailEquals", "DOC_FIND_BY_FILTERS");
        return repository.getMailAttachmentsByIdMailEquals(idMail);
    }

    @Override
    public Boolean deleteMailAttachment(MailAttachment objectBean) {
        repository.deleteById(objectBean.getId());
        mylog.saveLogSystemInfo("deleteMailAttachment", "DOC_DELETE_BY");
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteMailAttachmentsByMail(Long idMailAssociated) {
        List<MailAttachment> mailAttachmentList = repository.getMailAttachmentsByIdMailEquals(idMailAssociated);
        for (MailAttachment mailAttachmentObject : mailAttachmentList) {
            repository.delete(mailAttachmentObject);
        }
        mylog.saveLogSystemInfo("deleteMailAttachmentsByMail", "DOC_DELETE_BY");
        return Boolean.TRUE;
    }

    private MailAttachment setBeanFromDTO(MailAttachment objectBean, MailAttachmentDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new MailAttachment();
        }
        objectBean.setName(objectDTO.getName());
        objectBean.setFile(objectDTO.getFile());
        objectBean.setIdMail(objectDTO.getIdMail());
        return objectBean;
    }

}
