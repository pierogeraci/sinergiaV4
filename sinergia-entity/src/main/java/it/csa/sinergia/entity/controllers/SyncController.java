package it.csa.sinergia.entity.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.entity.aop.annotations.TrackTime;
import it.csa.sinergia.entity.model.jcr.framework.JcrEntityDTO;
import it.csa.sinergia.entity.services.SyncService;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_SYNC}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/sync")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_SYNC)
public class SyncController {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param service {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public SyncController(SyncService service) {
        this.service = service;
    }

    private final SyncService service;

    /**
     * {@value ConstantsDoc#DOC_SYNC_CONFIG_ENTITY}
     *
     * @param activeSyncOrganization {@value ConstantsDoc#DOC_USED_SYNC_ORGANIZATION_ENTITY}
     * @param activeSyncWidgets      {@value ConstantsDoc#DOC_USED_SYNC_WIDGET_ENTITY}
     * @param activeSyncEntity       {@value ConstantsDoc#DOC_USED_SYNC_CLIENT_ENTITY}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/entities/config/")
    @Operation(description = ConstantsSwagger.SWAGGER_SYNC_CONFIG)
    @Transactional
    public ResponseEntity<LinkedHashMap<String, Boolean>> syncJcrConfigEntity(@Parameter(description = ConstantsDoc.DOC_USED_SYNC_ORGANIZATION_ENTITY, required = true) @RequestHeader() Boolean activeSyncOrganization,
                                                                              @Parameter(description = ConstantsDoc.DOC_USED_SYNC_WIDGET_ENTITY, required = true) @RequestHeader() Boolean activeSyncWidgets,
                                                                              @Parameter(description = ConstantsDoc.DOC_USED_SYNC_CLIENT_ENTITY, required = true) @RequestHeader() Boolean activeSyncEntity) {
        return new ResponseEntity<>(service.syncJcrEntity(activeSyncOrganization, activeSyncWidgets, activeSyncEntity), HttpStatus.OK);
    }


    @TrackTime
    @PutMapping(value = "/entity/")
    @Operation(description = ConstantsSwagger.SWAGGER_SYNC_CONFIG)
    @Transactional
    public ResponseEntity<JcrEntityDTO> syncEntity(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Map<String, Object> objectDTO) {
        return new ResponseEntity<>(service.syncSinergiaEntityCustom(objectDTO), HttpStatus.OK);
    }

    @TrackTime
    @DeleteMapping(value = "/entity/")
    @Operation(description = ConstantsSwagger.SWAGGER_SYNC_CONFIG)
    @Transactional
    public ResponseEntity<Boolean> deleteEntity(@RequestHeader("entityType") String entityType,
                                               @RequestHeader("entityId") String entityId) {
        return new ResponseEntity<>(service.deleteEntityCustom(entityType, entityId), HttpStatus.OK);
    }

}
