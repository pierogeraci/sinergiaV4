package it.hndigee.zoon.configurator.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.configurator.aop.annotations.TrackTime;
import it.hndigee.zoon.configurator.model.FrameworkServerConfig;
import it.hndigee.zoon.configurator.model.dto.FrameworkServerConfigDTO;
import it.hndigee.zoon.configurator.repository.FrameworkServerConfigRepository;
import it.hndigee.zoon.configurator.services.FrameworkServerConfigService;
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
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_FRAMEWORK_SERVER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/servers/framework")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_FRAMEWORK_SERVER_CONFIG)
public class FrameworkConfiguratorController extends SearchAbstractController<FrameworkServerConfig, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service    {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public FrameworkConfiguratorController(FrameworkServerConfigRepository repository, FrameworkServerConfigService service) {
        super(repository);
        this.service = service;
    }

    private final FrameworkServerConfigService service;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/config/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ALL_FRAMEWORK_SERVER_CONFIG)
    @Transactional
    public ResponseEntity<List<FrameworkServerConfig>> createFrameworkServerConfig() {
        return new ResponseEntity<>(service.getAllFrameworkConfig(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/config/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_FRAMEWORK_SERVER_CONFIG)
    @Transactional
    public ResponseEntity<FrameworkServerConfig> createFrameworkServerConfig(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() FrameworkServerConfigDTO objectDTO) {
        return new ResponseEntity<>(service.saveFrameworkServerConfig(null, objectDTO), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_FRAMEWORK_SERVER_CONFIG)
    @Transactional
    public ResponseEntity<FrameworkServerConfig> updateFrameworkServerConfig(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id,
                                                                             @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA) @Valid @RequestBody FrameworkServerConfigDTO objectDTO) {
        return new ResponseEntity<>(service.saveFrameworkServerConfig(this.getFrameworkServerConfigByPK(id).getBody(), objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/config/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_FRAMEWORK_SERVER_CONFIG)
    public ResponseEntity<FrameworkServerConfig> getFrameworkServerConfigByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() Long id) {
        FrameworkServerConfig objectBean = (FrameworkServerConfig) super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{idOrganization}/config/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_FRAMEWORK_SERVER_CONFIG_BY_ORGANIZZATION)
    public ResponseEntity<FrameworkServerConfig> getFrameworkServerConfigByIdOrganization(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.IDORGANIZATION) Long idOrganization) {
        return new ResponseEntity<>(service.getFrameworkServerConfigByIdOrganization(idOrganization), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param domainUrl {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/config/domainUrl/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_FRAMEWORK_SERVER_CONFIG_BY_ORGANIZZATION)
    public ResponseEntity<FrameworkServerConfig> getFrameworkServerConfigByDomainUrl(@Parameter(description = ConstantsDoc.DOC_FIND_BY_FILTERS, required = true) @RequestHeader(ConstantsParameters.DOMAINURL) String domainUrl) {
        return new ResponseEntity<>(service.getFrameworkServerConfigByDomainUrl(domainUrl), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param id {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/config/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_FRAMEWORK_SERVER_CONFIG)
    @Transactional
    public ResponseEntity<Boolean> deleteFrameworkServerConfigByPK(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(service.deleteFrameworkServerConfig(this.getFrameworkServerConfigByPK(id).getBody()), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_FRAMEWORK_SERVER_CONFIG)
    public ResponseEntity<List<FrameworkServerConfig>> findFrameworkServerConfigsByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                                           @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                                           @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((List<FrameworkServerConfig>) super.findByFilters(orderBy, type, search, FrameworkServerConfig.class), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_FRAMEWORK_SERVER_CONFIG)
    public ResponseEntity<Page<FrameworkServerConfig>> findFrameworkServerConfigsPagedByFilters(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                                                                @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                                                                @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                                                @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                                                @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((Page<FrameworkServerConfig>) super.findPaged(limit, offset, orderBy, type, search, FrameworkServerConfig.class), HttpStatus.OK);
    }

}
