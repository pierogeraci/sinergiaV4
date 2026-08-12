package it.hndigee.zoon.communicator.services;

import it.hndigee.zoon.communicator.model.MailCatalog;
import it.hndigee.zoon.communicator.model.dto.MailCatalogDTO;
import it.hndigee.zoon.communicator.repository.MailCatalogRepository;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_MAIL_CATALOG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Slf4j
@Service
public class MailCatalogServiceImpl implements MailCatalogService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param mylog                 {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param repository            {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param mailAttachmentService {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public MailCatalogServiceImpl(LogService mylog, MailCatalogRepository repository, MailAttachmentService mailAttachmentService) {
        this.mylog = mylog;
        this.repository = repository;
        this.mailAttachmentService = mailAttachmentService;
    }

    private final LogService mylog;

    private final MailCatalogRepository repository;

    private final MailAttachmentService mailAttachmentService;

    @Override
    public MailCatalog saveMailCatalog(MailCatalog objectBean, MailCatalogDTO objectDTO) {
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        mylog.saveLogSystemInfo("saveMailCatalog", "DOC_SAVE");
        return objectBean;
    }

    @Override
    public MailCatalog saveMailCatalog(MailCatalog objectBean) {
        objectBean = repository.save(objectBean);
        mylog.saveLogSystemInfo("saveMailCatalog", "DOC_SAVE");
        return objectBean;
    }

    @Override
    public MailCatalog getMailCatalogByPK(Long id) {
        mylog.saveLogSystemInfo("getMailCatalogByPK", "DOC_FIND_BY_PK");
        return repository.getOne(id);
    }

    @Override
    public Boolean deleteMailCatalog(MailCatalog objectBean) {
        // Elimino gli eventuali Allegati della Mail
        mailAttachmentService.deleteMailAttachmentsByMail(objectBean.getId());
        repository.deleteById(objectBean.getId());
        mylog.saveLogSystemInfo("deleteMailCatalog", "DOC_DELETE_BY");
        return Boolean.TRUE;
    }

    private MailCatalog setBeanFromDTO(MailCatalog objectBean, MailCatalogDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new MailCatalog();
        }
        objectBean.setRecipientMailAddress(objectDTO.getRecipientMailAddress());
        objectBean.setBody(objectDTO.getBody());
        objectBean.setSendingDate(objectDTO.getSendingDate());
        objectBean.setSubject(objectDTO.getSubject());
        objectBean.setType(objectDTO.getType());
        return objectBean;
    }

}
