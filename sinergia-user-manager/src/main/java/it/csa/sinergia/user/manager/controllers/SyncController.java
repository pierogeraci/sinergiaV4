package it.csa.sinergia.user.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.user.manager.aop.annotations.TrackTime;
import it.csa.sinergia.user.manager.services.SyncService;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@value ConstantsDoc#CLASS_SYNC}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/sync")
@Tag(name = ConstantsDoc.CLASS_SYNC)
public class SyncController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public SyncController(SyncService service) {
        this.service = service;
    }

    private final SyncService service;

    /**
     * {@value ConstantsDoc#METHOD_SYNC}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/")
    @Operation(description = ConstantsDoc.METHOD_SYNC)
    public ResponseEntity<Boolean> sync() {
        return new ResponseEntity<>(service.sync(), HttpStatus.OK);
    }

}
