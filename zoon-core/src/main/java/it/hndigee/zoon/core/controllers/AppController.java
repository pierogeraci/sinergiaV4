package it.hndigee.zoon.core.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.core.aop.annotations.TrackTime;
import it.hndigee.zoon.core.services.AppService;
import it.hndigee.zoon.core.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_APP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/app")
@Tag(name = ConstantsDoc.CLASS_APP)
public class AppController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param appService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public AppController(AppService appService) {
        this.appService = appService;
    }

    private final AppService appService;

    /**
     * {@value ConstantsDoc#METHOD_POST_ADMIN_APP}
     *
     * @param app {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/admin/")
    @Operation(description = ConstantsDoc.METHOD_POST_ADMIN_APP)
    public ResponseEntity<Object> createAdminApp(@Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody() Object app) {
        return new ResponseEntity<>(appService.createApp(app), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ADMIN_APP}
     *
     * @param id  {@value ConstantsDoc#FIELD_ID_APP}
     * @param app {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/admin/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ADMIN_APP)
    public ResponseEntity<Object> updateAdminApp(@Parameter(description = ConstantsDoc.FIELD_ID_APP, required = true) @RequestHeader() String id,
                                                 @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody() Object app) {
        return new ResponseEntity<>(appService.updateAppAdmin(id, app), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ADMIN_APP}
     *
     * @param id {@value ConstantsDoc#FIELD_ID_APP}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/admin/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ADMIN_APP)
    public ResponseEntity<Object> deleteAdminApp(@Parameter(description = ConstantsDoc.FIELD_ID_APP, required = true) @RequestHeader() String id) {
        return new ResponseEntity<>(appService.deleteApp(id), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ADMIN_APP}
     *
     * @param id {@value ConstantsDoc#FIELD_ID_APP}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/admin/")
    @Operation(description = ConstantsDoc.METHOD_GET_ADMIN_APP)
    public ResponseEntity<Object> getAdminAppById(@Parameter(description = ConstantsDoc.FIELD_ID_APP, required = true) @RequestHeader() String id) {
        return new ResponseEntity<>(appService.getAdminApp(id), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ADMIN_ALL_APPS}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param offset  {@value ConstantsDoc#FIELD_OFFSET}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/admin/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_GET_ADMIN_ALL_APPS)
    public ResponseEntity<Object> getAdminAllPagedApps(@Parameter(description = ConstantsDoc.FIELD_LIMIT, required = true) @RequestHeader() String limit,
                                                       @Parameter(description = ConstantsDoc.FIELD_OFFSET, required = true) @RequestHeader() String offset,
                                                       @Parameter(description = ConstantsDoc.FIELD_ORDER_BY, required = true) @RequestHeader() String orderBy,
                                                       @Parameter(description = ConstantsDoc.FIELD_TYPE_ORDER, required = true) @RequestHeader() String type,
                                                       @Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestHeader() String search) {
        return new ResponseEntity<>(appService.getAllPagedApps(search, limit, offset, orderBy, type), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_CLIENT_APP}
     *
     * @param code {@value ConstantsDoc#FIELD_CODE_APP}
     * @param app  {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/client/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_CLIENT_APP)
    public ResponseEntity<Object> updateClientApp(@Parameter(description = ConstantsDoc.FIELD_CODE_APP, required = true) @RequestHeader() String code,
                                                  @Parameter(description = ConstantsDoc.DOC_FIELD_APP, required = true) @RequestBody() Object app) {
        return new ResponseEntity<>(appService.updateAppClient(code, app), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_LAST_OPEN_APP}
     *
     * @param code {@value ConstantsDoc#FIELD_CODE_APP}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/client/last/open/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_LAST_OPEN_APP)
    public ResponseEntity<Object> updateLastOpenApp(@Parameter(description = ConstantsDoc.FIELD_CODE_APP, required = true) @RequestHeader() String code) {
        return new ResponseEntity<>(appService.updateLastOpenApp(code), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_APPS_USER_PROFILES}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/client/")
    @Operation(description = ConstantsDoc.METHOD_GET_APPS_USER_PROFILES)
    public ResponseEntity<Object> getAppsByProfile() {
        return new ResponseEntity<>(appService.getAppsByProfile(), HttpStatus.OK);
    }
}
