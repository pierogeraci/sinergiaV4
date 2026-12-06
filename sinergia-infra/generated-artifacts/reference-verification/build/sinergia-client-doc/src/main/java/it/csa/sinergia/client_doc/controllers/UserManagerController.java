package it.csa.sinergia.client_doc.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.client_doc.aop.annotations.TrackTime;
import it.csa.sinergia.client_doc.services.UserService;
import it.csa.sinergia.client_doc.utils.ConstantsDoc;
import it.csa.sinergia.utils.utils.Multilingual;
import it.csa.sinergia.utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/clients/users/profiles")
@Tag(name = ConstantsDoc.CLASS_USER)
public class UserManagerController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public UserManagerController(UserService service) {
        this.service = service;
    }

    private final UserService service;

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_USER_PROFILE_ACTIVE}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/")
    @Operation(description = ConstantsDoc.METHOD_GET_ALL_USER_PROFILE_ACTIVE)
    public ResponseEntity<ResultResponse> getAllUserProfileActive() {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllUserProfileActive()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_USED}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/currentlyUsed/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PROFILE_USED)
    public ResponseEntity<ResultResponse> getUserProfileCurrentlyUsed() {
        return new ResponseEntity<>(new ResultResponse(null, service.getUserProfileCurrentlyUsed()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_USER_PROFILE_USED}
     *
     * @param itemId {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/currentlyUsed/")
    @Operation(description = ConstantsDoc.METHOD_PUT_USER_PROFILE_USED)
    public ResponseEntity<ResultResponse> saveUserProfileCurrentlyUsed(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_PROFILE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(new ResultResponse(null, service.setUserProfileCurrentlyUsed(itemId)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ENTITY_LIST}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entities/")
    @Operation(description = ConstantsDoc.METHOD_GET_ENTITY_LIST)
    public ResponseEntity<ResultResponse> getEntityList() {
        return new ResponseEntity<>(new ResultResponse(null, service.getEntitiesUsersProfiles()), HttpStatus.OK);
    }

    @TrackTime
    @GetMapping(value = "/entities/searchable/")
    @Operation(description = "Recupera le entità ricercabili autorizzate per il profilo")
    public ResponseEntity<ResultResponse> getSearchableEntities() {
        return new ResponseEntity<>(new ResultResponse(null, service.getSearchableEntities()), HttpStatus.OK);
    }

    @TrackTime
    @GetMapping(value = "/entities/reference-search/")
    @Operation(description = "Recupera le entità destinazione della ricerca per referenza autorizzate per il profilo")
    public ResponseEntity<ResultResponse> getReferenceSearchEntities() {
        return new ResponseEntity<>(new ResultResponse(null, service.getReferenceSearchEntities()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_HISTORY_PROFILE_PAGED}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param offset  {@value ConstantsDoc#FIELD_OFFSET}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/histories/paged/")
    @Operation(description = ConstantsDoc.METHOD_GET_HISTORY_PROFILE_PAGED)
    public ResponseEntity<ResultResponse> getAllPagedUserProfileHistoriesByUserProfile(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_LIMIT, required = true) @RequestHeader() String limit, @Parameter(description = ConstantsDoc.FIELD_OFFSET, required = true) @RequestHeader() String offset, @Parameter(description = ConstantsDoc.FIELD_ORDER_BY, required = true) @RequestHeader() String orderBy, @Parameter(description = ConstantsDoc.FIELD_TYPE_ORDER, required = true) @RequestHeader() String type) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllPagedUserProfileHistoriesByUserProfile(limit, offset, orderBy, type)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_NOTIFICATION_PAGED}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param offset  {@value ConstantsDoc#FIELD_OFFSET}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/notifications/paged/")
    @Operation(description = ConstantsDoc.METHOD_GET_NOTIFICATION_PAGED)
    public ResponseEntity<ResultResponse> getAllPagedUserProfileNotificationsItemsByUserProfile(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_LIMIT, required = true) @RequestHeader() String limit, @Parameter(description = ConstantsDoc.FIELD_OFFSET, required = true) @RequestHeader() String offset, @Parameter(description = ConstantsDoc.FIELD_ORDER_BY, required = true) @RequestHeader() String orderBy, @Parameter(description = ConstantsDoc.FIELD_TYPE_ORDER, required = true) @RequestHeader() String type) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllPagedUserProfileNotificationsItemsByUserProfile(limit, offset, orderBy, type)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ}
     *
     * @param idUserProfileNotification {@value ConstantsDoc#FIELD_ID_NOTIFICATION}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/notifications/reads/")
    @Operation(description = ConstantsDoc.METHOD_PUT_NOTIFICATION_READ)
    public ResponseEntity<ResultResponse> saveReadUserProfileNotification(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ID_NOTIFICATION, required = true) @RequestHeader() String idUserProfileNotification) {
        return new ResponseEntity<>(new ResultResponse(null, service.saveReadUserProfileNotification(idUserProfileNotification)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_UNREAD}
     *
     * @param idUserProfileNotification {@value ConstantsDoc#FIELD_ID_NOTIFICATION}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/notifications/unreads/")
    @Operation(description = ConstantsDoc.METHOD_PUT_NOTIFICATION_UNREAD)
    public ResponseEntity<ResultResponse> saveUnreadUserProfileNotification(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ID_NOTIFICATION, required = true) @RequestHeader() String idUserProfileNotification) {
        return new ResponseEntity<>(new ResultResponse(null, service.saveUnreadUserProfileNotification(idUserProfileNotification)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ_ALL}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/notifications/reads/all/")
    @Operation(description = ConstantsDoc.METHOD_PUT_NOTIFICATION_READ_ALL)
    public ResponseEntity<ResultResponse> saveReadAllUserProfileNotification() {
        return new ResponseEntity<>(new ResultResponse(null, service.saveReadAllUserProfileNotification()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_COUNT_ALL_UNREAD_NOTIFICATION}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/notifications/unreads/count/")
    @Operation(description = ConstantsDoc.METHOD_COUNT_ALL_UNREAD_NOTIFICATION)
    public ResponseEntity<ResultResponse> getUserProfileNotificationsUnread() {
        return new ResponseEntity<>(new ResultResponse(null, service.getCountAllNotificationsUnreadByUserProfile()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_TO_DO_CHART}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entities/todolist/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PROFILE_TO_DO_CHART)
    public ResponseEntity<ResultResponse> getUserProfileToDoChart() {
        return new ResponseEntity<>(new ResultResponse(null, service.getUserProfileToDoChart()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_TO_DO_OTHERS_CHART}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entities/todolist/others/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PROFILE_TO_DO_OTHERS_CHART)
    public ResponseEntity<ResultResponse> getUserProfileToDoOthersChart() {
        return new ResponseEntity<>(new ResultResponse(null, service.getUserProfileToDoOthersChart()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SET_USER_AVATAR}
     *
     * @param file {@value ConstantsDoc#FIELD_FILE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/avatar/")
    @Operation(description = ConstantsDoc.METHOD_SET_USER_AVATAR)
    public ResponseEntity<ResultResponse> updateUserAvatar(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_FILE, required = true) @RequestBody MultipartFile file) {
        return new ResponseEntity<>(new ResultResponse(null, service.saveAvatar(file)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ENTITY_CONFIG}
     *
     * @param entityTypes {@value ConstantsDoc#FIELD_ENTITY_TYPE_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entities/config/")
    @Operation(description = ConstantsDoc.METHOD_GET_ENTITY_CONFIG)
    // TODO rinominare entityTypesin entityTypeList
    public ResponseEntity<Object> getUserProfileEntitiesConfig(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE_LIST, required = true) @RequestHeader() String entityTypes) {
        return new ResponseEntity<>(new ResultResponse(null, service.getUserProfileEntitiesConfig(entityTypes)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ENTITY_CONFIG_VISIBLE_COLUMN}
     *
     * @param entityType                      {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param entityPropertyVisibleConfigList {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/entities/config/properties/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ENTITY_CONFIG_VISIBLE_COLUMN)
    public ResponseEntity<ResultResponse> configUserSetEntityTableVisibleColumns(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType, @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT) @Valid @RequestBody Object entityPropertyVisibleConfigList) {
        return new ResponseEntity<>(new ResultResponse(null, service.configUserSetEntityTableVisibleColumns(entityType, entityPropertyVisibleConfigList)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_QUERY}
     *
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/entities/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_POST_QUERY)
    public ResponseEntity<ResultResponse> findPagedItemsByFilters(HttpServletRequest request, @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName, @Parameter(description = ConstantsDoc.FIELD_FILTERS, required = true) @RequestBody() Object search) {
        try {
            return new ResponseEntity<>(new ResultResponse(null, service.findPagedItemsByFilters(collectionName, search)), HttpStatus.OK);
        } catch (it.csa.sinergia.utils.exceptions.BaseException ex) {
            // Limite della ricerca per referenza: il codice arriva annidato nel testo dell'errore;
            // va consegnato pulito perché l'interfaccia possa invitare a restringere i criteri.
            String limit = it.csa.sinergia.client_doc.utils.ReferenceSearchLimits.codeIn(ex.getSystemMessage());
            if (limit == null || ex.getHttpStatus() != HttpStatus.BAD_REQUEST) {
                throw ex;
            }
            return new ResponseEntity<>(new ResultResponse(limit, null), HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_MULTI_ITEM_ACTION}
     *
     * @param actionName  {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param jcrUUIDList {@value ConstantsDoc#FIELD_ITEM_JCR_UUID_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/entities/actions/")
    @Operation(description = ConstantsDoc.METHOD_EXECUTE_MULTI_ITEM_ACTION)
    public ResponseEntity<ResultResponse> runActionOnItems(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ACTION_NAME, required = true) @RequestHeader() String actionName, @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName, @RequestHeader(value = "reportMultiActionOutcome", required = false, defaultValue = "false") boolean reportMultiActionOutcome, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID_LIST, required = true) @RequestBody() List<String> jcrUUIDList) {
        Object result = service.runActionOnItems(actionName, jcrUUIDList, collectionName);
        String message = Multilingual.MSG_RESULT_ACTION_OK;
        // Il messaggio segue sempre l'esito reale: anche chi non chiede il riepilogo
        // non deve ricevere "azione eseguita" quando nessun record è stato aggiornato.
        if (result instanceof java.util.Map<?, ?>) {
            java.util.Map<?, ?> summary = (java.util.Map<?, ?>) result;
            Object status = summary.get("status");
            if ("PARTIAL".equals(status)) {
                message = Multilingual.MSG_RESULT_ACTION_PARTIAL;
            } else if ("FAILED".equals(status)) {
                message = Multilingual.MSG_RESULT_ACTION_FAILED;
            }
        }
        return new ResponseEntity<>(new ResultResponse(message, result), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_APP}
     *
     * @param code {@value ConstantsDoc#FIELD_CODE_APP}
     * @param app  {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/apps/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_APP)
    public ResponseEntity<ResultResponse> updateApp(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_CODE_APP, required = true) @RequestHeader() String code, @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody() Object app) {
        return new ResponseEntity<>(new ResultResponse(null, service.updateApp(code, app)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_LAST_OPEN_APP}
     *
     * @param code {@value ConstantsDoc#FIELD_CODE_APP}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/apps/last/open/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_LAST_OPEN_APP)
    public ResponseEntity<ResultResponse> updateLastOpenApp(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_CODE_APP, required = true) @RequestHeader() String code) {
        return new ResponseEntity<>(new ResultResponse(null, service.updateLastOpenApp(code)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_USER_TAG}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/tags/all/")
    @Operation(description = ConstantsDoc.METHOD_GET_ALL_USER_TAG)
    public ResponseEntity<ResultResponse> getAllUserProfileTags() {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllUserProfileTags()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_USER_TAG}
     *
     * @param tag {@value ConstantsDoc#FIELD_TAG}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/tags/")
    @Operation(description = ConstantsDoc.METHOD_POST_USER_TAG)
    public ResponseEntity<ResultResponse> saveUserProfileTag(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_TAG, required = true) @RequestHeader() String tag,
                                                             @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.saveUserProfileTag(tag, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_USER_TAG}
     *
     * @param tagId {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/tags/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_USER_TAG)
    public ResponseEntity<ResultResponse> deleteUserProfileTag(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_TAG_JCR_UUID, required = true) @RequestHeader() String tagId) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteUserProfileTag(tagId)), HttpStatus.OK);
    }

}
