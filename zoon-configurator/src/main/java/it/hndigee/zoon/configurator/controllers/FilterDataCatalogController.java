package it.hndigee.zoon.configurator.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.configurator.aop.annotations.TrackTime;
import it.hndigee.zoon.configurator.model.FilterDataCatalog;
import it.hndigee.zoon.configurator.model.dto.FilterDataCatalogDTO;
import it.hndigee.zoon.configurator.repository.FilterDataCatalogRepository;
import it.hndigee.zoon.configurator.services.FilterDataCatalogService;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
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
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_DATA}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/filters/data")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_FILTER_DATA)
public class FilterDataCatalogController extends SearchAbstractController<FilterDataCatalog, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service    {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public FilterDataCatalogController(FilterDataCatalogRepository repository, FilterDataCatalogService service) {
        super(repository);
        this.service = service;
    }

    private final FilterDataCatalogService service;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_FILTER_DATA)
    @Transactional
    public ResponseEntity<FilterDataCatalog> createFilterDataCatalog(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() FilterDataCatalogDTO objectDTO) {
        return new ResponseEntity<>(service.saveFilterDataCatalog(null, objectDTO), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_FILTER_DATA)
    @Transactional
    public ResponseEntity<FilterDataCatalog> updateFilterDataCatalog(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id,
                                                                     @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA) @Valid @RequestBody FilterDataCatalogDTO objectDTO) {
        FilterDataCatalog objectBean = this.getFilterDataByPK(id).getBody();
        return new ResponseEntity<>(service.saveFilterDataCatalog(objectBean, objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param id {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_FILTER_DATA)
    @Transactional
    public ResponseEntity<Boolean> deleteFilterDataCatalogByPK(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(service.deleteFilterDataCatalog(this.getFilterDataByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_FILTER_DATA)
    public ResponseEntity<FilterDataCatalog> getFilterDataByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() Long id) {
        FilterDataCatalog objectBean = (FilterDataCatalog) super.findByPK(id);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_FILTER_DATA)
    public ResponseEntity<List<FilterDataCatalog>> findFiltersDataByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((List<FilterDataCatalog>) super.findByFilters(orderBy, type, search, FilterDataCatalog.class), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_FILTER_DATA)
    public ResponseEntity<Page<FilterDataCatalog>> findFiltersDataPagedByFilters(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                                                 @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                                                 @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                                 @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                                 @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((Page<FilterDataCatalog>) super.findPaged(limit, offset, orderBy, type, search, FilterDataCatalog.class), HttpStatus.OK);
    }

}
