package it.csa.sinergia.log.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.log.manager.aop.annotations.TrackTime;
import it.csa.sinergia.log.manager.exceptions.NotFoundException;
import it.csa.sinergia.log.manager.model.MyLogSystem;
import it.csa.sinergia.log.manager.model.dto.MyLogSystemDTO;
import it.csa.sinergia.log.manager.repository.MyLogSystemRepository;
import it.csa.sinergia.log.manager.services.MyLogSystemService;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import it.csa.sinergia.log.manager.utils.ConstantsParameters;
import it.csa.sinergia.log.manager.utils.ConstantsSwagger;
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
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_LOG_SYSTEM}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@RestController
@Slf4j
@RequestMapping("/logs/system")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_LOG_SYSTEM)
public class MyLogsSystemController extends SearchAbstractController<MyLogSystem, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service    {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public MyLogsSystemController(MyLogSystemRepository repository, MyLogSystemService service) {
        super(repository);
        this.service = service;
    }

    /**
     * {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    MyLogSystemService service;

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_LOG_SYSTEM)
    public ResponseEntity<MyLogSystem> getMyLogSystemByPK(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.ID) Long id) {
        MyLogSystem objectBean = (MyLogSystem) super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException(HttpStatus.NOT_FOUND.value(), null);
        }
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_LOG_SYSTEM)
    @Transactional
    public ResponseEntity<MyLogSystem> createMyLogSystem(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() MyLogSystemDTO objectDTO) {
        MyLogSystem objectBean = service.saveLog(objectDTO);
        return new ResponseEntity<>(objectBean, HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param idDataAssociated {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/associated/{idDataAssociated}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_LOG_SYSTEM)
    @Transactional
    public ResponseEntity<Boolean> deleteMyLogSystemByDataAssociated(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable(ConstantsParameters.IDDATAASSOCIATED) String idDataAssociated) {
        return new ResponseEntity<>(service.deleteLogByIdDataAssociated(idDataAssociated), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idDataAssociated {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @SuppressWarnings("unchecked")
    @GetMapping(value = "/associated/{idDataAssociated}")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_LOG_SYSTEM)
    public ResponseEntity<List<MyLogSystem>> getAllMyLogSystemByDataAssociated(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable(ConstantsParameters.IDDATAASSOCIATED) String idDataAssociated) {
        return new ResponseEntity<>((List<MyLogSystem>) super.findByFilters("creationDate", ConstantsParameters.SEARCH_TYPE_ASC, "flagDelete==0;idDataAssociated==".concat(idDataAssociated), MyLogSystem.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param limit         {@value ConstantsDoc#DOC_USED_LIMIT}
     * @param offset        {@value ConstantsDoc#DOC_USED_OFFSET}
     * @param orderBy       {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type          {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param idUserProfile {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @SuppressWarnings("unchecked")
    @GetMapping(value = "/users/profiles/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_LOG_SYSTEM)
    public ResponseEntity<Page<MyLogSystem>> getAllMyLogSystemByUserProfile(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(value = ConstantsParameters.SEARCH_LIMIT, required = false) Integer limit,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(value = ConstantsParameters.SEARCH_OFFSET, required = false) Integer offset,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(value = ConstantsParameters.SEARCH_ORDERBY, required = false) String orderBy,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(value = ConstantsParameters.SEARCH_TYPE, required = false) String type,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader(value = ConstantsParameters.IDUSERPROFILE) String idUserProfile) {
        return new ResponseEntity<>((Page<MyLogSystem>) super.findPaged(limit, offset, orderBy, type, "flagDelete==0;idUserProfile==".concat(idUserProfile), MyLogSystem.class), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_LOG_SYSTEM)
    public ResponseEntity<List<MyLogSystem>> findMyLogSystemByFilters(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(value = ConstantsParameters.SEARCH_ORDERBY, required = false) String orderBy,
                                                                      @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(value = ConstantsParameters.SEARCH_TYPE, required = false) String type,
                                                                      @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(value = ConstantsParameters.SEARCH_FILTERS, required = false) String search) {
        return new ResponseEntity<>((List<MyLogSystem>) super.findByFilters(orderBy, type, search, MyLogSystem.class), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_LOG_SYSTEM)
    public ResponseEntity<Page<MyLogSystem>> findMyLogSystemPagedByFilters(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(value = ConstantsParameters.SEARCH_LIMIT, required = false) Integer limit,
                                                                           @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(value = ConstantsParameters.SEARCH_OFFSET, required = false) Integer offset,
                                                                           @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(value = ConstantsParameters.SEARCH_ORDERBY, required = false) String orderBy,
                                                                           @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(value = ConstantsParameters.SEARCH_TYPE, required = false) String type,
                                                                           @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(value = ConstantsParameters.SEARCH_FILTERS, required = false) String search) {
        return new ResponseEntity<>((Page<MyLogSystem>) super.findPaged(limit, offset, orderBy, type, search, MyLogSystem.class), HttpStatus.OK);
    }

}
