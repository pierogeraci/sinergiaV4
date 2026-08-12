package it.hndigee.zoon.client_ui.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.client_ui.aop.annotations.TrackTime;
import it.hndigee.zoon.client_ui.services.ConfigService;
import it.hndigee.zoon.client_ui.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_ZOON_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/clients")
@Tag(name = ConstantsDoc.CLASS_ZOON_CONFIG)
public class ConfigManagerController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public ConfigManagerController(ConfigService service) {
        this.service = service;
    }

    private final ConfigService service;

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_LOGO}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/config/organization/logo/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_LOGO)
    public ResponseEntity<ResultResponse> getOrganizationLogo(HttpServletRequest request) {
        return new ResponseEntity<>(new ResultResponse(null, service.getOrganizationLogo()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_USER_LANGUAGE_USED}
     *
     * @param language {@value ConstantsDoc#FIELD_LANGUAGE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/config/users/languages/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_USER_LANGUAGE_USED)
    public ResponseEntity<ResultResponse> setUserCurrentLanguage(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_LANGUAGE, required = true) @RequestHeader() String language) {
        return new ResponseEntity<>(new ResultResponse(null, service.setUserCurrentLanguage(language)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_USER_NOTIFICATIONS_CONFIG}
     *
     * @param notificationQuantityMax      {@value ConstantsDoc#FIELD_NOTIFICATION_QUANTITY_MAX}
     * @param notificationQuantityValidity {@value ConstantsDoc#FIELD_NOTIFICATION_QUANTITY_VALIDITY}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/config/users/notifications/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_USER_NOTIFICATIONS_CONFIG)
    public ResponseEntity<ResultResponse> setUserConfigNotifications(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_NOTIFICATION_QUANTITY_MAX, required = true) @RequestHeader() String notificationQuantityMax,
                                                                     @Parameter(description = ConstantsDoc.FIELD_NOTIFICATION_QUANTITY_VALIDITY, required = true) @RequestHeader() String notificationQuantityValidity) {
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_RESULT_SAVE_OK, service.setUserConfigNotifications(notificationQuantityMax, notificationQuantityValidity)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_CONFIG}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/config/users/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PROFILE_CONFIG)
    public ResponseEntity<ResultResponse> getUserConfig(HttpServletRequest request) {
        return new ResponseEntity<>(new ResultResponse(null, service.getUserConfig()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_CONFIG_WIDGETS}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/config/widgets/")
    @Operation(description = ConstantsDoc.METHOD_GET_CONFIG_WIDGETS)
    public ResponseEntity<ResultResponse> getWidgetsConfigs(HttpServletRequest request) {
        return new ResponseEntity<>(new ResultResponse(null, service.getWidgetsConfigs()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_CONFIG_FILTERS_ACTIVE}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/config/researches/filters/")
    @Operation(description = ConstantsDoc.METHOD_GET_CONFIG_FILTERS_ACTIVE)
    public ResponseEntity<ResultResponse> getFilterConfigsActive(HttpServletRequest request) {
        return new ResponseEntity<>(new ResultResponse(null, service.getFilterConfigsActive()), HttpStatus.OK);
    }

}
