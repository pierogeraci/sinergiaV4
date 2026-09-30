package it.hndigee.zoon.api.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.api.aop.annotations.TrackTime;
import it.hndigee.zoon.api.services.UserService;
import it.hndigee.zoon.api.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/v1/api/users/profiles")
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
    public ResponseEntity<ResultResponse> getUserProfilesByIdUserAndActive() {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllUserProfiles()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_USED}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/currentlyUsed/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PROFILE_USED)
    public ResponseEntity<ResultResponse> getUserProfileByIdUserAndCurrentlyUsed() {
        return new ResponseEntity<>(new ResultResponse(null, service.getUserProfileCurrentlyUsed()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_USER_PROFILE_USED}
     *
     * @param jcrUUID {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/currentlyUsed/")
    @Operation(description = ConstantsDoc.METHOD_PUT_USER_PROFILE_USED)
    public ResponseEntity<ResultResponse> saveUserProfileCurrentlyUsedByIdUser(@Parameter(description = ConstantsDoc.FIELD_PROFILE_JCR_UUID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.setUserProfileCurrentlyUsed(jcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ENTITY_LIST}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entities/")
    @Operation(description = ConstantsDoc.METHOD_GET_ENTITY_LIST)
    public ResponseEntity<ResultResponse> getEntities() {
        return new ResponseEntity<>(new ResultResponse(null, service.getEntitiesUsersProfiles()), HttpStatus.OK);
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
    public ResponseEntity<Object> getUserProfileEntitiesConfig(@Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE_LIST, required = true) @RequestHeader() String entityTypes) {
        return new ResponseEntity<>(new ResultResponse(null, service.getUserProfileEntitiesConfig(entityTypes)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_CONFIG_WIDGETS}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entities/config/widgets/")
    @Operation(description = ConstantsDoc.METHOD_GET_CONFIG_WIDGETS)
    public ResponseEntity<ResultResponse> getWidgetsConfigs() {
        return new ResponseEntity<>(new ResultResponse(null, service.getWidgetsConfigs()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_QUERY}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/entities/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_POST_QUERY)
    public ResponseEntity<ResultResponse> findPagedItemsByFilters(@Parameter(description = ConstantsDoc.FIELD_LIMIT, required = true) @RequestHeader() String limit,
                                                                  @Parameter(description = ConstantsDoc.FIELD_ORDER_BY, required = true) @RequestHeader() String orderBy,
                                                                  @Parameter(description = ConstantsDoc.FIELD_TYPE_ORDER, required = true) @RequestHeader() String type,
                                                                  @Parameter(description = ConstantsDoc.FIELD_FILTERS, required = true) @RequestBody() Object search) {
        return new ResponseEntity<>(new ResultResponse(null, service.findPagedItemsByFilters(limit, orderBy, type, search)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/entities/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_QUERY)
    public ResponseEntity<ResultResponse> deleteQuery(@Parameter(description = ConstantsDoc.FIELD_SEARCH_ID, required = true) @RequestHeader() String searchId) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteQuery(searchId)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_NEXT_PAGE_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entities/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_GET_NEXT_PAGE_QUERY)
    public ResponseEntity<ResultResponse> getPage(@Parameter(description = ConstantsDoc.FIELD_SEARCH_ID) @RequestHeader(required = false) String searchId) {
        return new ResponseEntity<>(new ResultResponse(null, service.getPage(searchId)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_COUNT_QUERY}
     *
     * @param searchId {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entities/search/count/")
    @Operation(description = ConstantsDoc.METHOD_COUNT_QUERY)
    public ResponseEntity<ResultResponse> getCount(@Parameter(description = ConstantsDoc.FIELD_SEARCH_ID) @RequestHeader(required = false) String searchId) {
        return new ResponseEntity<>(new ResultResponse(null, service.getCount(searchId)), HttpStatus.OK);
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
    public ResponseEntity<ResultResponse> getAllPagedUserProfileNotificationsItemsByUserProfile(@Parameter(description = ConstantsDoc.FIELD_LIMIT, required = true) @RequestHeader() String limit,
                                                                                                @Parameter(description = ConstantsDoc.FIELD_OFFSET, required = true) @RequestHeader() String offset,
                                                                                                @Parameter(description = ConstantsDoc.FIELD_ORDER_BY, required = true) @RequestHeader() String orderBy,
                                                                                                @Parameter(description = ConstantsDoc.FIELD_TYPE_ORDER, required = true) @RequestHeader() String type) {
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
    public ResponseEntity<ResultResponse> saveReadUserProfileNotification(@Parameter(description = ConstantsDoc.FIELD_ID_NOTIFICATION, required = true) @RequestHeader() String idUserProfileNotification) {
        return new ResponseEntity<>(new ResultResponse(null, service.saveReadUserProfileNotification(idUserProfileNotification)), HttpStatus.OK);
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

}
