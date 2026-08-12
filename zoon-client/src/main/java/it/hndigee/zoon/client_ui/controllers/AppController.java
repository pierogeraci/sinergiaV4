package it.hndigee.zoon.client_ui.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.client_ui.aop.annotations.TrackTime;
import it.hndigee.zoon.client_ui.services.AppService;
import it.hndigee.zoon.client_ui.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_APP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/clients/apps")
@Tag(name = ConstantsDoc.CLASS_APP)
public class AppController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public AppController(AppService service) {
        this.service = service;
    }

    private final AppService service;

    /**
     * {@value ConstantsDoc#METHOD_GET_APPS_USER_PROFILES}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/")
    @Operation(description = ConstantsDoc.METHOD_GET_APPS_USER_PROFILES)
    public ResponseEntity<ResultResponse> getApps(HttpServletRequest request) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAppsUserProfile()), HttpStatus.OK);
    }

}
