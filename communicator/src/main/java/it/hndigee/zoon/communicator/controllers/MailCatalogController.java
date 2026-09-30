package it.hndigee.zoon.communicator.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.communicator.aop.annotations.TrackTime;
import it.hndigee.zoon.communicator.exceptions.NotFoundException;
import it.hndigee.zoon.communicator.exceptions.PreconditionFailedException;
import it.hndigee.zoon.communicator.model.MailAttachment;
import it.hndigee.zoon.communicator.model.MailCatalog;
import it.hndigee.zoon.communicator.model.dto.MailAttachmentDTO;
import it.hndigee.zoon.communicator.model.dto.MailCatalogDTO;
import it.hndigee.zoon.communicator.repository.MailAttachmentRepository;
import it.hndigee.zoon.communicator.repository.MailCatalogRepository;
import it.hndigee.zoon.communicator.services.MailAttachmentService;
import it.hndigee.zoon.communicator.services.MailCatalogService;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import it.hndigee.zoon.communicator.utils.ConstantsParameters;
import it.hndigee.zoon.communicator.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.io.IOException;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_MAIL_CATALOG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@RestController
@Slf4j
@RequestMapping("/mails/catalog")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_MAIL_CATALOG)
public class MailCatalogController extends SearchAbstractController<MailCatalog, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository               {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service                  {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param mailAttachmentService    {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param mailAttachmentRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public MailCatalogController(MailCatalogRepository repository, MailCatalogService service, MailAttachmentService mailAttachmentService, MailAttachmentRepository mailAttachmentRepository) {
        super(repository);
        this.service = service;
        this.mailAttachmentService = mailAttachmentService;
        this.mailAttachmentRepository = mailAttachmentRepository;
    }

    private final MailCatalogService service;

    private final MailAttachmentService mailAttachmentService;

    private final MailAttachmentRepository mailAttachmentRepository;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_MAIL_CATALOG)
    @Transactional
    public ResponseEntity<MailCatalog> createMailCatalog(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() MailCatalogDTO objectDTO) {
        return new ResponseEntity<>(service.saveMailCatalog(null, objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param id {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return Boolean
     */
    @TrackTime
    @DeleteMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_MAIL_CATALOG)
    @Transactional
    public ResponseEntity<Boolean> deleteMailCatalogByPK(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable(ConstantsParameters.ID) Long id) {
        return new ResponseEntity<>(service.deleteMailCatalog(this.getMailCatalogByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_MAIL_CATALOG)
    public ResponseEntity<MailCatalog> getMailCatalogByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.ID) Long id) {
        MailCatalog objectBean = (MailCatalog) super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param orderBy {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type    {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @SuppressWarnings("unchecked")
    @GetMapping(value = "/search/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_MAIL_CATALOG)
    public ResponseEntity<List<MailCatalog>> findMailCatalogByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                      @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                      @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((List<MailCatalog>) super.findByFilters(orderBy, type, search, MailCatalog.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS_PAGED}
     *
     * @param limit   {@value ConstantsDoc#DOC_USED_LIMIT}
     * @param offset  {@value ConstantsDoc#DOC_USED_OFFSET}
     * @param orderBy {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type    {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @SuppressWarnings("unchecked")
    @GetMapping(value = "/search/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_MAIL_CATALOG)
    public ResponseEntity<Page<MailCatalog>> findPagedMailCatalogsByFilters(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((Page<MailCatalog>) super.findPaged(limit, offset, orderBy, type, search, MailCatalog.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/attachments/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_MAIL_ATTACHMENT)
    @Transactional
    public ResponseEntity<MailAttachment> createMailAttachment(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() MailAttachmentDTO objectDTO) {
        // Controllo che esista la  Mail anche se il DB restituirà un errore FK
        if (this.getMailCatalogByPK(objectDTO.getIdMail()).getBody() != null) {
            return new ResponseEntity<>(mailAttachmentService.saveMailAttachment(null, objectDTO), HttpStatus.OK);
        } else {
            throw new PreconditionFailedException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param idMail {@value ConstantsDoc#DOC_USED_ID_MAIL_ASSOCIATED}
     * @param file   {@value ConstantsDoc#DOC_USED_FILE}
     * @return ResponseEntity
     * @throws java.io.IOException IOException
     */
    @TrackTime
    @PostMapping(value = "/attachments/upload/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_MAIL_ATTACHMENT)
    @Transactional
    public ResponseEntity<MailAttachment> uploadMailAttachment(@Parameter(description = ConstantsDoc.DOC_USED_ID_MAIL_ASSOCIATED, required = true) @RequestHeader(value = ConstantsParameters.IDMAIL) String idMail,
                                                               @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody MultipartFile file) throws IOException {
        return new ResponseEntity<>(mailAttachmentService.uploadMailAttachment(idMail, file), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param idMailAttachment {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/attachment/{idMailAttachment}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_MAIL_ATTACHMENT)
    public ResponseEntity<MailAttachment> getMailAttachmentByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.IDMAILATTACHMENT) Long idMailAttachment) {
        MailAttachment objectBean = mailAttachmentRepository.getMailAttachmentByIdEquals(idMailAttachment);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param idMailAttachment {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/attachments/{idMailAttachment}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_MAIL_ATTACHMENT)
    @Transactional
    public ResponseEntity<Boolean> deleteMailAttachmentByPK(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable(ConstantsParameters.IDMAILATTACHMENT) Long idMailAttachment) {
        return new ResponseEntity<>(mailAttachmentService.deleteMailAttachment(mailAttachmentRepository.getMailAttachmentByIdEquals(idMailAttachment)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_ALL}
     *
     * @param idMail {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{idMail}/attachments/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ALL_ATTACHMENTS_BY_ID_MAIL)
    public ResponseEntity<List<MailAttachment>> getAllAttachmentsByMailCatalogPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.IDMAIL) Long idMail) {
        return new ResponseEntity<>(mailAttachmentRepository.getMailAttachmentsByIdMailEquals(idMail), HttpStatus.OK);
    }

}
