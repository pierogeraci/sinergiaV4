package it.hndigee.zoon.entity.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.entity.aop.annotations.TrackTime;
import it.hndigee.zoon.entity.services.ChartService;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.entity.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_CHART}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/jcr/users/profiles/entities/")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_CHART)
public class ChartController {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param service {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public ChartController(ChartService service) {
        this.service = service;
    }

    private final ChartService service;

    /**
     * {@value ConstantsDoc#DOC_GET_CHART_PROFILE}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/todolist/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_CHART_PROFILE)
    public ResponseEntity<Object> getUserProfileToDoChart() {
        return new ResponseEntity<>(service.getUserProfileToDoChart(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_CHART_OTHER_PEOPLE}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/todolist/others/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_CHART_OTHER_PEOPLE)
    public ResponseEntity<Object> getUserProfileToDoOthersChart() {
        return new ResponseEntity<>(service.getUserProfileToDoOthersChart(), HttpStatus.OK);
    }

}
