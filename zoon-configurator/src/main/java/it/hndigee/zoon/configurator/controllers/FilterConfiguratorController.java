package it.hndigee.zoon.configurator.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.configurator.aop.annotations.TrackTime;
import it.hndigee.zoon.configurator.model.FilterConfig;
import it.hndigee.zoon.configurator.model.FilterData;
import it.hndigee.zoon.configurator.model.FilterDataCatalog;
import it.hndigee.zoon.configurator.model.dto.FilterConfigDTO;
import it.hndigee.zoon.configurator.model.dto.FilterDataDTO;
import it.hndigee.zoon.configurator.repository.FilterConfigRepository;
import it.hndigee.zoon.configurator.services.FilterConfigService;
import it.hndigee.zoon.configurator.services.FilterDataCatalogService;
import it.hndigee.zoon.configurator.services.FilterDataService;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsParameters;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import it.hndigee.zoon.zoon_utils.exceptions.PreconditionFailedException;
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
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_FILTER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/filters/config")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_FILTER_CONFIG)
public class FilterConfiguratorController extends SearchAbstractController<FilterConfig, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository               {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service                  {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param filterDataService        {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param filterDataCatalogService {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public FilterConfiguratorController(FilterConfigRepository repository, FilterConfigService service, FilterDataService filterDataService, FilterDataCatalogService filterDataCatalogService) {
        super(repository);
        this.service = service;
        this.filterDataService = filterDataService;
        this.filterDataCatalogService = filterDataCatalogService;
    }

    private final FilterConfigService service;

    private final FilterDataService filterDataService;

    private final FilterDataCatalogService filterDataCatalogService;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_FILTER_CONFIG)
    @Transactional
    public ResponseEntity<FilterConfig> createFilterConfig(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() FilterConfigDTO objectDTO) {
        return new ResponseEntity<>(service.saveFilterConfig(null, objectDTO), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_FILTER_CONFIG)
    @Transactional
    public ResponseEntity<FilterConfig> updateFilterConfig(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id,
                                                           @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA) @Valid @RequestBody FilterConfigDTO objectDTO) {
        FilterConfig objectBean = this.getFilterConfigByPK(id).getBody();
        return new ResponseEntity<>(service.saveFilterConfig(objectBean, objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param id {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_FILTER_CONFIG)
    @Transactional
    public ResponseEntity<Boolean> deleteFilterConfigByPK(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(service.deleteFilterConfig(this.getFilterConfigByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_FILTER_CONFIG)
    public ResponseEntity<FilterConfig> getFilterConfigByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() Long id) {
        FilterConfig objectBean = (FilterConfig) super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_ACTIVE}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/all/active/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_FILTER_CONFIG_ACTIVE)
    public ResponseEntity<List<FilterConfig>> findFilterConfigsActiveByOrganizzation(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID) @RequestHeader(required = false) String idOrganization) {
        return new ResponseEntity<>(service.findFilterConfigsActiveByOrganizzation(idOrganization), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_FILTER_CONFIG)
    public ResponseEntity<List<FilterConfig>> findFilterConfigsByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                         @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                         @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((List<FilterConfig>) super.findByFilters(orderBy, type, search, FilterConfig.class), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_FILTER_CONFIG)
    public ResponseEntity<Page<FilterConfig>> findFilterConfigsPagedByFilters(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                                              @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                                              @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                              @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                              @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((Page<FilterConfig>) super.findPaged(limit, offset, orderBy, type, search, FilterConfig.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/data/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_FILTER_DATA_CATALOG)
    @Transactional
    public ResponseEntity<FilterData> createFilterData(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() FilterDataDTO objectDTO) {
        FilterData objectBean = filterDataService.getFilterDataByIdFilterConfigEqualsAndIdFilterDataCatalogEquals(objectDTO.getIdFilterConfig(), objectDTO.getIdFilterDataCatalog());
        if (objectBean != null) {
            // Dati già registrati
            throw new PreconditionFailedException();
        } else {
            // Controllo che esistano sia la configurazione del filtro che i dati anche se il DB restituirà un errore FK
            FilterConfig filterConfigObject = (FilterConfig) super.findByPK(objectDTO.getIdFilterConfig());
            FilterDataCatalog filterDataCatalogObject = filterDataCatalogService.findById(objectDTO.getIdFilterDataCatalog());
            if (filterConfigObject != null && filterDataCatalogObject != null) {
                // Controllo se la tipologia è COMBOBOX e se NON registro una key esistente
                if (filterConfigObject.getType().equalsIgnoreCase(ConstantsParameters.TYPE_COMBOBOX)) {
                    List<FilterData> filterDataList = filterConfigObject.getFilterDataList();
                    for (FilterData filterData : filterDataList) {
                        if (filterData.getFilterDataCatalog().getKey().equalsIgnoreCase(filterDataCatalogObject.getKey())) {
                            throw new PreconditionFailedException();
                        }
                    }
                }
                objectBean = new FilterData(objectDTO.getIdFilterConfig(), objectDTO.getIdFilterDataCatalog());
                return new ResponseEntity<>(filterDataService.saveFilterData(objectBean), HttpStatus.OK);
            } else {
                throw new PreconditionFailedException();
            }
        }
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/data/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_FILTER_DATA_CATALOG)
    @Transactional
    public ResponseEntity<Boolean> deleteFilterDataByPK(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() FilterDataDTO objectDTO) {
        if (filterDataService.getFilterDataByIdFilterConfigEqualsAndIdFilterDataCatalogEquals(objectDTO.getIdFilterConfig(), objectDTO.getIdFilterDataCatalog()) != null) {
            FilterData objectBean = new FilterData(objectDTO.getIdFilterConfig(), objectDTO.getIdFilterDataCatalog());
            return new ResponseEntity<>(filterDataService.deleteFilterData(objectBean), HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

}
