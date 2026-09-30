package it.hndigee.zoon.communicator.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.communicator.aop.annotations.TrackTime;
import it.hndigee.zoon.communicator.model.MailCatalog;
import it.hndigee.zoon.communicator.model.dto.MailAttachmentDTO;
import it.hndigee.zoon.communicator.model.dto.MailCatalogDTO;
import it.hndigee.zoon.communicator.model.dto.MailRegistrationDTO;
import it.hndigee.zoon.communicator.model.dto.MailSendingQueueDTO;
import it.hndigee.zoon.communicator.services.MailAttachmentService;
import it.hndigee.zoon.communicator.services.MailCatalogService;
import it.hndigee.zoon.communicator.services.MailSendingQueueService;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import it.hndigee.zoon.communicator.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_MAIL_REGISTRATION}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@RestController
@Slf4j
@RequestMapping("/mails/queues/registrations")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_MAIL_REGISTRATION)
public class MailRegistrationController {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param mailCatalogService      {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param mailAttachmentService   {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param mailSendingQueueService {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public MailRegistrationController(MailCatalogService mailCatalogService, MailAttachmentService mailAttachmentService, MailSendingQueueService mailSendingQueueService) {
        this.mailCatalogService = mailCatalogService;
        this.mailAttachmentService = mailAttachmentService;
        this.mailSendingQueueService = mailSendingQueueService;
    }

    private final MailCatalogService mailCatalogService;

    private final MailAttachmentService mailAttachmentService;

    private final MailSendingQueueService mailSendingQueueService;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_REGISTER_MAIL)
    @Transactional
    public ResponseEntity<Long> registerMail(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() MailRegistrationDTO objectDTO) {
        // Registro la Mail
        MailCatalogDTO mailCatalogDTO = new MailCatalogDTO();
        mailCatalogDTO.setRecipientMailAddress(objectDTO.getRecipientMailAddress());
        mailCatalogDTO.setBody(objectDTO.getBody());
        mailCatalogDTO.setSubject(objectDTO.getSubject());
        mailCatalogDTO.setType(objectDTO.getType());
        MailCatalog mailCatalog = mailCatalogService.saveMailCatalog(null, mailCatalogDTO);
        // Se presenti, registro gli allegati della Mail
        if (objectDTO.getAttachmentList() != null && objectDTO.getAttachmentList().size() > 0) {
            for (MailAttachmentDTO mailAttachmentDTO : objectDTO.getAttachmentList()) {
                mailAttachmentDTO.setIdMail(mailCatalog.getId());
                mailAttachmentService.saveMailAttachment(null, mailAttachmentDTO);
            }
        }
        // Registro i dati nella Coda d'Invio
        MailSendingQueueDTO mailSendingQueueDTO = new MailSendingQueueDTO();
        mailSendingQueueDTO.setIdMail(mailCatalog.getId());
        mailSendingQueueDTO.setSenderMailAddress(objectDTO.getSenderMailAddress());
        mailSendingQueueDTO.setActiveTls(objectDTO.getActiveTls());
        mailSendingQueueDTO.setCreationDate(objectDTO.getCreationDate());
        mailSendingQueueDTO.setNameTemplate(objectDTO.getNameTemplate());
        mailSendingQueueDTO.setPassword(objectDTO.getPassword());
        mailSendingQueueDTO.setSenderServer(objectDTO.getSenderServer());
        mailSendingQueueDTO.setSendingDate(objectDTO.getSendingDate());
        mailSendingQueueDTO.setServerOutputPort(objectDTO.getServerOutputPort());
        mailSendingQueueDTO.setSystem(objectDTO.getSystem());
        mailSendingQueueDTO.setServerOutputAddressName(objectDTO.getServerOutputAddressName());
        mailSendingQueueDTO.setUsername(objectDTO.getUsername());
        mailSendingQueueService.saveMailSendingQueue(null, mailSendingQueueDTO);
        return new ResponseEntity<>(mailCatalog.getId(), HttpStatus.OK);
    }

}
