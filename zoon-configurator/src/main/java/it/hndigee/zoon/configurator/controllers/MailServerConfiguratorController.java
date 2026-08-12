package it.hndigee.zoon.configurator.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.configurator.aop.annotations.TrackTime;
import it.hndigee.zoon.configurator.model.MailServerConfig;
import it.hndigee.zoon.configurator.model.dto.MailServerConfigDTO;
import it.hndigee.zoon.configurator.repository.MailServerConfigRepository;
import it.hndigee.zoon.configurator.services.MailServerConfigService;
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
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_CONFIG_MAIL_SERVER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/servers/email")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_CONFIG_MAIL_SERVER)
public class MailServerConfiguratorController extends SearchAbstractController<MailServerConfig, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service    {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public MailServerConfiguratorController(MailServerConfigRepository repository, MailServerConfigService service) {
        super(repository);
        this.service = service;
    }

    private final MailServerConfigService service;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/config/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_CONFIG_MAIL_SERVER)
    @Transactional
    public ResponseEntity<MailServerConfig> createMailServerConfig(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() MailServerConfigDTO objectDTO) {
        return new ResponseEntity<>(service.saveConfigMailServer(null, objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param id        {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping("/config/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_CONFIG_MAIL_SERVER)
    @Transactional
    public ResponseEntity<MailServerConfig> updateMailServerConfig(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id,
                                                                   @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA) @Valid @RequestBody MailServerConfigDTO objectDTO) {
        return new ResponseEntity<>(service.saveConfigMailServer(this.getMailServerConfigByPK(id).getBody(), objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/config/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_CONFIG_MAIL_SERVER)
    public ResponseEntity<MailServerConfig> getMailServerConfigByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() Long id) {
        MailServerConfig objectBean = (MailServerConfig) super.findByPK(id);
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
    @DeleteMapping(value = "/config/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_CONFIG_MAIL_SERVER)
    @Transactional
    public ResponseEntity<Boolean> deleteMailServerConfigByPK(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(service.deleteConfigMailServer(this.getMailServerConfigByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization   {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param senderTypeConfig {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param typeConfig       {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{idOrganization}/config/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_CONFIG_MAIL_SERVER_BY_ORGANIZZATION)
    public ResponseEntity<MailServerConfig> getMailServerConfigByOrganizationAndSenderTypeAndTypeConfig(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.IDORGANIZATION) Long idOrganization,
                                                                                                        @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader(value = ConstantsParameters.SENDERTYPECONFIG) String senderTypeConfig,
                                                                                                        @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader(value = ConstantsParameters.TYPECONFIG) String typeConfig) {
        MailServerConfig objectBean = service.getMailServerConfigByOrganizationAndSenderTypeAndTypeConfig(idOrganization, senderTypeConfig, typeConfig);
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
    @GetMapping(value = "/config/search/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_CONFIG_MAIL_SERVER)
    public ResponseEntity<List<MailServerConfig>> findMailServerConfigsByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                                 @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                                 @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((List<MailServerConfig>) super.findByFilters(orderBy, type, search, MailServerConfig.class), HttpStatus.OK);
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
    @GetMapping(value = "/config/search/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_CONFIG_MAIL_SERVER)
    public ResponseEntity<Page<MailServerConfig>> findMailServerConfigsPagedByFilters(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                                                      @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                                                      @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                                      @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                                      @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((Page<MailServerConfig>) super.findPaged(limit, offset, orderBy, type, search, MailServerConfig.class), HttpStatus.OK);
    }

}
