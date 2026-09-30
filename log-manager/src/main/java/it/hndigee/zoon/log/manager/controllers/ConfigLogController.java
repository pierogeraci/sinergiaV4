package it.hndigee.zoon.log.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.log.manager.aop.annotations.TrackTime;
import it.hndigee.zoon.log.manager.exceptions.NotFoundException;
import it.hndigee.zoon.log.manager.model.ConfigLog;
import it.hndigee.zoon.log.manager.model.dto.BaseConfigLogDTO;
import it.hndigee.zoon.log.manager.model.dto.ConfigLogDTO;
import it.hndigee.zoon.log.manager.repository.ConfigLogRepository;
import it.hndigee.zoon.log.manager.services.ConfigLogService;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;
import it.hndigee.zoon.log.manager.utils.ConstantsParameters;
import it.hndigee.zoon.log.manager.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.quartz.SchedulerException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_CONFIG_LOG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@RestController
@Slf4j
@RequestMapping("/logs/config")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_CONFIG_LOG)
public class ConfigLogController extends SearchAbstractController<ConfigLog, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service    {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public ConfigLogController(ConfigLogRepository repository, ConfigLogService service) {
        super(repository);
        this.service = service;
    }

    private final ConfigLogService service;

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_CONFIG_LOG)
    public ResponseEntity<ConfigLog> getConfigLogByPK(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.ID) Long id) {
        ConfigLog objectBean = (ConfigLog) super.findByPK(id);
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
     * @throws SchedulerException SchedulerException
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_CONFIG_LOG)
    @Transactional
    public ResponseEntity<ConfigLog> createConfigLog(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() ConfigLogDTO objectDTO) throws SchedulerException {
        return new ResponseEntity<>(service.saveConfig(objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param idOwner   {@value ConstantsDoc#DOC_USED_ID_OWNER}
     * @param system    {@value ConstantsDoc#DOC_USED_SYSTEM}
     * @param type      {@value ConstantsDoc#DOC_USED_LOG_TYPE}
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     * @throws SchedulerException SchedulerException
     */
    @TrackTime
    @PutMapping("/{idOwner}/{system}/{type}")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_CONFIG_LOG)
    @Transactional
    public ResponseEntity<ConfigLog> updateConfigLog(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_ID_OWNER, required = true) @PathVariable(ConstantsParameters.IDOWNER) Long idOwner,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_SYSTEM, required = true) @PathVariable(ConstantsParameters.SYSTEM) String system,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_LOG_TYPE, required = true) @PathVariable(ConstantsParameters.TYPE) String type,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA) @Valid @RequestBody BaseConfigLogDTO objectDTO) throws SchedulerException {
        return new ResponseEntity<>(service.updateConfig(idOwner, system, type, objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param idOwner {@value ConstantsDoc#DOC_USED_ID_OWNER}
     * @param system  {@value ConstantsDoc#DOC_USED_SYSTEM}
     * @param type    {@value ConstantsDoc#DOC_USED_LOG_TYPE}
     * @return ResponseEntity
     * @throws SchedulerException SchedulerException
     */
    @TrackTime
    @DeleteMapping(value = "/{idOwner}/{system}/{type}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_CONFIG_LOG)
    @Transactional
    public ResponseEntity<Boolean> deleteConfigLogByPK(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_ID_OWNER, required = true) @PathVariable(ConstantsParameters.IDOWNER) Long idOwner,
                                                       @Parameter(description = ConstantsDoc.DOC_USED_SYSTEM, required = true) @PathVariable(ConstantsParameters.SYSTEM) String system,
                                                       @Parameter(description = ConstantsDoc.DOC_USED_LOG_TYPE, required = true) @PathVariable(ConstantsParameters.TYPE) String type) throws SchedulerException {
        return new ResponseEntity<>(service.deleteConfig(idOwner, system, type), HttpStatus.OK);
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
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_CONFIG_LOG)
    public ResponseEntity<List<ConfigLog>> findConfigLogByFilters(HttpServletRequest request, @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(value = ConstantsParameters.SEARCH_ORDERBY, required = false) String orderBy,
                                                                  @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(value = ConstantsParameters.SEARCH_TYPE, required = false) String type,
                                                                  @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(value = ConstantsParameters.SEARCH_FILTERS, required = false) String search) {
        return new ResponseEntity<>(super.findByFilters(orderBy, type, search, ConfigLog.class), HttpStatus.OK);
    }

}
