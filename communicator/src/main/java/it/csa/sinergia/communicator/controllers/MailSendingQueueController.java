package it.csa.sinergia.communicator.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.communicator.aop.annotations.TrackTime;
import it.csa.sinergia.communicator.exceptions.NotFoundException;
import it.csa.sinergia.communicator.model.MailSendingQueue;
import it.csa.sinergia.communicator.model.dto.MailSendingQueueDTO;
import it.csa.sinergia.communicator.repository.MailSendingQueueRepository;
import it.csa.sinergia.communicator.services.MailSendingQueueService;
import it.csa.sinergia.communicator.services.SendMailService;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import it.csa.sinergia.communicator.utils.ConstantsParameters;
import it.csa.sinergia.communicator.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_MAIL_CATALOG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@RestController
@Slf4j
@RequestMapping("/mails/queues")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_MAIL_SENDING_QUEUE)
public class MailSendingQueueController extends SearchAbstractController<MailSendingQueue, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository      {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service         {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public MailSendingQueueController(MailSendingQueueRepository repository, MailSendingQueueService service) {
        super(repository);
        this.service = service;
    }

    private final MailSendingQueueService service;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_MAIL_SENDING_QUEUE)
    @Transactional
    public ResponseEntity<MailSendingQueue> createMailSendingQueue(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() MailSendingQueueDTO objectDTO) {
        return new ResponseEntity<>(service.saveMailSendingQueue(null, objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_MAIL_SENDING_QUEUE)
    public ResponseEntity<MailSendingQueue> getMailSendingQueueByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.ID) Long id) {
        MailSendingQueue objectBean = (MailSendingQueue) super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param id {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_MAIL_SENDING_QUEUE)
    @Transactional
    public ResponseEntity<Boolean> deleteMailSendingQueueByPK(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable(ConstantsParameters.ID) Long id) {
        return new ResponseEntity<>(service.deleteMailSendingQueue(this.getMailSendingQueueByPK(id).getBody()), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_MAIL_SENDING_QUEUE)
    public ResponseEntity<List<MailSendingQueue>> findMailSendingQueueByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                                @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                                @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((List<MailSendingQueue>) super.findByFilters(orderBy, type, search, MailSendingQueue.class), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_MAIL_SENDING_QUEUE)
    public ResponseEntity<Page<MailSendingQueue>> findPagedTemplatesCatalogByFilters(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                                                     @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                                                     @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                                     @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                                     @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((Page<MailSendingQueue>) super.findPaged(limit, offset, orderBy, type, search, MailSendingQueue.class), HttpStatus.OK);
    }

}
