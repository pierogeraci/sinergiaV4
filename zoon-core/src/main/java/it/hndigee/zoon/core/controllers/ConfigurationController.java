package it.hndigee.zoon.core.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.core.aop.annotations.TrackTime;
import it.hndigee.zoon.core.services.ConfigService;
import it.hndigee.zoon.core.utils.ConstantsDoc;
import it.hndigee.zoon.core.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_ZOON_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/config")
@Tag(name = ConstantsDoc.CLASS_ZOON_CONFIG)
public class ConfigurationController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service     {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public ConfigurationController(ConfigService service) {
        this.service = service;
    }

    private final ConfigService service;

    /**
     * {@value ConstantsDoc#METHOD_GET_ORGANIZATION_LOGO}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/organization/logo/")
    @Operation(description = ConstantsDoc.METHOD_GET_ORGANIZATION_LOGO)
    public ResponseEntity<Object> getOrganizationLogo() {
        return new ResponseEntity<>(service.getOrganizationLogo(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_USER_LANGUAGE_USED}
     *
     * @param language {@value ConstantsDoc#FIELD_LANGUAGE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/users/languages/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_USER_LANGUAGE_USED)
    public ResponseEntity<Boolean> configUserSetCurrentLanguage(@Parameter(description = ConstantsDoc.FIELD_LANGUAGE, required = true) @RequestHeader() String language) {
        return new ResponseEntity<>(service.configUserSetCurrentLanguage(language), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_USER_NOTIFICATIONS_CONFIG}
     *
     * @param notificationQuantityMax      {@value ConstantsDoc#FIELD_NOTIFICATION_QUANTITY_MAX}
     * @param notificationQuantityValidity {@value ConstantsDoc#FIELD_NOTIFICATION_QUANTITY_VALIDITY}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/users/notifications/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_USER_NOTIFICATIONS_CONFIG)
    public ResponseEntity<Boolean> configUserSetNotifications(@Parameter(description = ConstantsDoc.FIELD_NOTIFICATION_QUANTITY_MAX, required = true) @RequestHeader() String notificationQuantityMax,
                                                              @Parameter(description = ConstantsDoc.FIELD_NOTIFICATION_QUANTITY_VALIDITY, required = true) @RequestHeader() String notificationQuantityValidity) {
        return new ResponseEntity<>(service.configUserSetNotifications(notificationQuantityMax, notificationQuantityValidity), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_USER_CONFIG}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_USER_CONFIG)
    public ResponseEntity<Object> getUserConfig() {
        return new ResponseEntity<>(service.getUserConfig(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ENTITY_CONFIG_VISIBLE_COLUMN}
     *
     * @param entityType        {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param entityTableConfig {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/entities/properties/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ENTITY_CONFIG_VISIBLE_COLUMN)
    public ResponseEntity<Boolean> configUserSetEntityTableVisibleColumns(@Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                                          @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody Object entityTableConfig) {
        return new ResponseEntity<>(service.configUserSetEntityTableVisibleColumns(entityType, entityTableConfig), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_CONFIG_FILTERS_ACTIVE}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/researches/filters/")
    @Operation(description = ConstantsDoc.METHOD_GET_CONFIG_FILTERS_ACTIVE)
    public ResponseEntity<Object> getFilterConfigsActive() {
        return new ResponseEntity<>(service.getFilterConfigsActive(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_JCR_SERVER_CONFIG}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/servers/framework/organization/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_FRAMEWORK_CONFIG)
    public ResponseEntity<FrameworkServerConfigDTO> getFrameworkServerConfigByIdOrganization() {
        return new ResponseEntity<>(service.getFrameworkServerConfig(), HttpStatus.OK);
    }

}
