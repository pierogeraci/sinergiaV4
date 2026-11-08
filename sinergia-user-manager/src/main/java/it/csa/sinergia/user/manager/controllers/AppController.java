package it.csa.sinergia.user.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.user.manager.aop.annotations.TrackTime;
import it.csa.sinergia.user.manager.model.App;
import it.csa.sinergia.user.manager.model.dto.AppDTO;
import it.csa.sinergia.user.manager.model.dto.AppProfileDTO;
import it.csa.sinergia.user.manager.model.dto.AppUpdateClientDTO;
import it.csa.sinergia.user.manager.repository.AppRepository;
import it.csa.sinergia.user.manager.services.AppService;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import it.csa.sinergia.user.manager.utils.ConstantsSwagger;
import it.csa.sinergia.user.manager.utils.Utils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_APP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/app")
@Tag(name = ConstantsDoc.CLASS_APP)
public class AppController extends SearchAbstractController<App, Long> {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param appRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param appService    {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public AppController(AppRepository appRepository, AppService appService) {
        super(appRepository);
        this.appService = appService;
    }

    private final AppService appService;

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param id {@value ConstantsDoc#DOC_FIELD_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/admin/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_APP)
    public ResponseEntity<AppDTO> getAdminAppById(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String id) {
        return new ResponseEntity<>(appService.getAdminApp(Long.parseLong(id)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param token     {@value ConstantsDoc#DOC_USED_TOKEN}
     * @param objectDTO {@value ConstantsDoc#DOC_FIELD_APP}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/admin/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_APP)
    @Transactional
    public ResponseEntity<App> createAdminApp(@Parameter(description = ConstantsDoc.DOC_USED_TOKEN, required = true) @RequestHeader() String token,
                                              @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @RequestBody() AppDTO objectDTO) {
        return new ResponseEntity<>(appService.createAppAdmin(token, objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param token     {@value ConstantsDoc#DOC_USED_TOKEN}
     * @param id        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param objectDTO {@value ConstantsDoc#DOC_FIELD_APP}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/admin/")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_APP)
    @Transactional
    public ResponseEntity<App> updateAdminApp(@Parameter(description = ConstantsDoc.DOC_USED_TOKEN, required = true) @RequestHeader() String token,
                                              @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String id,
                                              @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @RequestBody() AppDTO objectDTO) {
        return new ResponseEntity<>(appService.updateAppAdmin(token, objectDTO, Long.parseLong(id)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/admin/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_APP)
    @Transactional
    public ResponseEntity<Boolean> deleteAdminApp(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String id) {
        return new ResponseEntity<>(appService.deleteApp(Long.parseLong(id)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param limit   {@value ConstantsDoc#DOC_USED_LIMIT}
     * @param offset  {@value ConstantsDoc#DOC_USED_OFFSET}
     * @param orderBy {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type    {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/admin/search/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_APPS)
    @Transactional
    public ResponseEntity<Page<App>> getAdminAllPagedApps(@Parameter(description = ConstantsDoc.DOC_USED_TOKEN, required = true) @RequestHeader() String token,
                                                          @Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                          @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                          @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                          @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                          @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>(super.findPaged(limit, offset, orderBy, type, Utils.mapRSQLAdminApp(token, search), App.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_APPS_BY_PROFILE}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/client/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_APPS_BY_PROFILES)
    public ResponseEntity<List<AppProfileDTO>> getAppsProfile() {
        return new ResponseEntity<>(appService.getAppsProfile(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param code      {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @param objectDTO {@value ConstantsDoc#DOC_FIELD_APP}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/client/")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_APP)
    @Transactional
    public ResponseEntity<Object> updateClientApp(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @RequestHeader() String code,
                                                  @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @RequestBody() AppUpdateClientDTO objectDTO) {
        return new ResponseEntity<>(appService.updateAppClient(objectDTO, code), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param code {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/client/last/open/")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_LAST_OPENED_APP)
    @Transactional
    public ResponseEntity<Object> updateLastOpenedApp(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @RequestHeader() String code) {
        return new ResponseEntity<>(appService.updateLastOpenedApp(code), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_COUNT_APP}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/count/")
    @Operation(description = ConstantsDoc.METHOD_GET_COUNT_APP)
    @Transactional
    public ResponseEntity<Integer> getCountApp() {
        return new ResponseEntity<>(appService.getCountApp(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_LAST_CREATED}
     *
     * @param maxSize {@value ConstantsDoc#FIELD_MAX_SIZE}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/last/created/{maxSize}")
    @Operation(description = ConstantsDoc.METHOD_GET_LAST_CREATED)
    @Transactional
    public ResponseEntity<Object> getLastCreatedApp(@Parameter(description = ConstantsDoc.FIELD_MAX_SIZE, required = true) @PathVariable() long maxSize) {
        return new ResponseEntity<>(appService.getLastCreatedApp(maxSize), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_LAST_MODIFIED}
     *
     * @param maxSize {@value ConstantsDoc#FIELD_MAX_SIZE}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/last/modified/{maxSize}")
    @Operation(description = ConstantsDoc.METHOD_GET_LAST_MODIFIED)
    @Transactional
    public ResponseEntity<Object> getLastModifiedApp(@Parameter(description = ConstantsDoc.FIELD_MAX_SIZE, required = true) @PathVariable() long maxSize) {
        return new ResponseEntity<>(appService.getLastModifiedApp(maxSize), HttpStatus.OK);
    }
}
