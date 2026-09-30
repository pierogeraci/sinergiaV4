package it.hndigee.zoon.configurator.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.configurator.aop.annotations.TrackTime;
import it.hndigee.zoon.configurator.model.TemplateAttachment;
import it.hndigee.zoon.configurator.model.TemplateCatalog;
import it.hndigee.zoon.configurator.model.dto.TemplateAttachmentDTO;
import it.hndigee.zoon.configurator.model.dto.TemplateCatalogDTO;
import it.hndigee.zoon.configurator.repository.TemplateAttachmentRepository;
import it.hndigee.zoon.configurator.repository.TemplateCatalogRepository;
import it.hndigee.zoon.configurator.services.TemplateAttachmentService;
import it.hndigee.zoon.configurator.services.TemplateCatalogService;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsParameters;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_TEMPLATE_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/templates/catalog")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_TEMPLATE_CATALOG)
public class TemplateCatalogController extends SearchAbstractController<TemplateCatalog, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository                   {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param templateAttachmentRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service                      {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param templateAttachmentService    {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public TemplateCatalogController(TemplateCatalogRepository repository, TemplateAttachmentRepository templateAttachmentRepository, TemplateAttachmentService templateAttachmentService, TemplateCatalogService service) {
        super(repository);
        this.service = service;
        this.templateAttachmentRepository = templateAttachmentRepository;
        this.templateAttachmentService = templateAttachmentService;
    }

    private final TemplateCatalogService service;

    private final TemplateAttachmentService templateAttachmentService;

    private final TemplateAttachmentRepository templateAttachmentRepository;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_TEMPLATE_CATALOG)
    @Transactional
    public ResponseEntity<TemplateCatalog> createTemplateCatalog(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() TemplateCatalogDTO objectDTO) {
        return new ResponseEntity<>(service.saveTemplateCatalog(null, objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/attachments/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_TEMPLATE_ATTACHMENT)
    @Transactional
    public ResponseEntity<TemplateAttachment> createTemplateAttachment(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() TemplateAttachmentDTO objectDTO) {
        TemplateCatalog objectBean = (TemplateCatalog) super.findByPK(objectDTO.getIdTemplate());
        if (objectBean != null) {
            return new ResponseEntity<>(templateAttachmentService.saveTemplateAttachment(null, objectDTO), HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param id        {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping("/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_TEMPLATE_CATALOG)
    @Transactional
    public ResponseEntity<TemplateCatalog> updateTemplateCatalog(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id,
                                                                 @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA) @Valid @RequestBody TemplateCatalogDTO objectDTO) {
        return new ResponseEntity<>(service.saveTemplateCatalog(this.getTemplateCatalogByPK(id).getBody(), objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_TEMPLATE_CATALOG)
    public ResponseEntity<TemplateCatalog> getTemplateCatalogByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() Long id) {
        TemplateCatalog objectBean = (TemplateCatalog) super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/attachments/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_TEMPLATE_ATTACHMENT)
    public ResponseEntity<TemplateAttachment> getTemplateAttachmentByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() Long id) {
        TemplateAttachment objectBean = templateAttachmentRepository.getById(id);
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
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_TEMPLATE_CATALOG)
    @Transactional
    public ResponseEntity<Boolean> deleteTemplateCatalogByPK(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(service.deleteTemplateCatalog(this.getTemplateCatalogByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param id {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/attachments/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_TEMPLATE_ATTACHMENT)
    @Transactional
    public ResponseEntity<Boolean> deleteTemplateAttachmentByPK(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(templateAttachmentService.deleteTemplateAttachment(this.getTemplateAttachmentByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param templateName   {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param language       {@value ConstantsDoc#DOC_USED_LANGUAGE}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{idOrganization}/active/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_TEMPLATE_CATALOG_ACTIVE_BY_ORGANIZZATION)
    public ResponseEntity<TemplateCatalog> findByIdOrganizationTemplateNameAndLanguageAndActive(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.IDORGANIZATION) String idOrganization,
                                                                                                @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader(value = ConstantsParameters.TEMPLATENAME) String templateName,
                                                                                                @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader(value = ConstantsParameters.LANGUAGE) String language) {
        if (idOrganization == null || idOrganization.equalsIgnoreCase("null")) {
            idOrganization = "0";
        }
        TemplateCatalog objectBean = service.getByIdOrganizationTemplateNameLanguageAndActive(Long.parseLong(idOrganization), templateName, language);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_TEMPLATE_CATALOG)
    public ResponseEntity<List<TemplateCatalog>> findTemplatesCatalogByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                               @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                               @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((List<TemplateCatalog>) super.findByFilters(orderBy, type, search, TemplateCatalog.class), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_TEMPLATE_CATALOG)
    public ResponseEntity<Page<TemplateCatalog>> findTemplatesCatalogPagedByFilters(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                                                    @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                                                    @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                                    @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                                    @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((Page<TemplateCatalog>) super.findPaged(limit, offset, orderBy, type, search, TemplateCatalog.class), HttpStatus.OK);
    }

}
