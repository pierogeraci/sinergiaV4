package it.csa.sinergia.core.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.core.aop.annotations.TrackTime;
import it.csa.sinergia.core.model.dto.UserConfigDTO;
import it.csa.sinergia.core.services.ConfigService;
import it.csa.sinergia.core.services.UserService;
import it.csa.sinergia.core.utils.ConstantsDoc;
import it.csa.sinergia.core.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/users")
@Tag(name = ConstantsDoc.CLASS_USER)
public class UserManagerController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public UserManagerController(UserService service, ConfigService configService) {
        this.service = service;
        this.configService = configService;
    }

    private final UserService service;

    private final ConfigService configService;

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_USER_PROFILE_ACTIVE}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/profiles/")
    @Operation(description = ConstantsDoc.METHOD_GET_ALL_USER_PROFILE_ACTIVE)
    public ResponseEntity<Object> getMyActiveProfiles() {
        return new ResponseEntity<>(service.getMyActiveProfiles(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_USER_PROFILE_USED}
     *
     * @param itemId {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/profiles/currentlyUsed/")
    @Operation(description = ConstantsDoc.METHOD_PUT_USER_PROFILE_USED)
    public ResponseEntity<Object> saveUserProfileCurrentlyUsedByIdUser(@Parameter(description = ConstantsDoc.FIELD_PROFILE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(service.setUserProfileCurrentlyUsed(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_USED}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/profiles/currentlyUsed/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PROFILE_USED)
    public ResponseEntity<Object> getUserProfileByIdUserAndCurrentlyUsed() {
        return new ResponseEntity<>(service.getUserProfileCurrentlyUsed(), HttpStatus.OK);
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
    @GetMapping(value = "/profiles/notifications/paged/")
    @Operation(description = ConstantsDoc.METHOD_GET_NOTIFICATION_PAGED)
    public ResponseEntity<Object> getAllUserProfileNotificationsByUserProfile(@Parameter(description = ConstantsDoc.FIELD_LIMIT, required = true) @RequestHeader() String limit,
                                                                              @Parameter(description = ConstantsDoc.FIELD_OFFSET, required = true) @RequestHeader() String offset,
                                                                              @Parameter(description = ConstantsDoc.FIELD_ORDER_BY, required = true) @RequestHeader() String orderBy,
                                                                              @Parameter(description = ConstantsDoc.FIELD_TYPE_ORDER) @RequestHeader() String type) {
        UserConfigDTO userConfig = configService.getUserConfig();
        return new ResponseEntity<>(service.getAllPagedUserProfileNotificationsByUserProfile(limit, offset, orderBy, type, userConfig), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_NOTIFICATION}
     *
     * @param idUserProfileNotification {@value ConstantsDoc#FIELD_ID_NOTIFICATION}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/profiles/notifications/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_NOTIFICATION)
    public ResponseEntity<Boolean> deleteUserProfileNotification(@Parameter(description = ConstantsDoc.FIELD_ID_NOTIFICATION, required = true) @RequestHeader() String idUserProfileNotification) {
        return new ResponseEntity<>(service.deleteUserProfileNotification(idUserProfileNotification), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ}
     *
     * @param idUserProfileNotification {@value ConstantsDoc#FIELD_ID_NOTIFICATION}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/profiles/notifications/reads/")
    @Operation(description = ConstantsDoc.METHOD_PUT_NOTIFICATION_READ)
    public ResponseEntity<Boolean> saveUserProfileNotificationRead(@Parameter(description = ConstantsDoc.FIELD_ID_NOTIFICATION, required = true) @RequestHeader() String idUserProfileNotification) {
        return new ResponseEntity<>(service.saveUserProfileNotificationRead(idUserProfileNotification), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_UNREAD}
     *
     * @param idUserProfileNotification {@value ConstantsDoc#FIELD_ID_NOTIFICATION}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/profiles/notifications/unreads/")
    @Operation(description = ConstantsDoc.METHOD_PUT_NOTIFICATION_UNREAD)
    public ResponseEntity<Boolean> saveUserProfileNotificationUnread(@Parameter(description = ConstantsDoc.FIELD_ID_NOTIFICATION, required = true) @RequestHeader() String idUserProfileNotification) {
        return new ResponseEntity<>(service.saveUserProfileNotificationUnread(idUserProfileNotification), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ_ALL}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/profiles/notifications/reads/all/")
    @Operation(description = ConstantsDoc.METHOD_PUT_NOTIFICATION_READ_ALL)
    public ResponseEntity<Boolean> saveUserProfileNotificationReadAll() {
        return new ResponseEntity<>(service.saveUserProfileNotificationReadAll(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_COUNT_ALL_UNREAD_NOTIFICATION}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/profiles/notifications/unreads/count/")
    @Operation(description = ConstantsDoc.METHOD_COUNT_ALL_UNREAD_NOTIFICATION)
    public ResponseEntity<Integer> getCountAllNotificationsUnreadByUserProfile() {
        UserConfigDTO userConfigDTO = configService.getUserConfig();
        return new ResponseEntity<>(service.getCountAllNotificationsUnreadByUserProfile(userConfigDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SET_USER_AVATAR}
     *
     * @param fileDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/avatar/")
    @Operation(description = ConstantsDoc.METHOD_SET_USER_AVATAR)
    public ResponseEntity<Boolean> updateUserAvatar(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA) @Valid @RequestBody Object fileDTO) {
        return new ResponseEntity<>(service.saveAvatar(fileDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_ALL_USER_PROFILE_HISTORY_PAGED}
     *
     * @param limit   {@value ConstantsDoc#FIELD_LIMIT}
     * @param offset  {@value ConstantsDoc#FIELD_OFFSET}
     * @param orderBy {@value ConstantsDoc#FIELD_ORDER_BY}
     * @param type    {@value ConstantsDoc#FIELD_TYPE_ORDER}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/profiles/histories/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ALL_USER_PROFILE_HISTORY_PAGED)
    public ResponseEntity<Object> getAllPagedUserProfileHistoriesByUserProfile(@Parameter(description = ConstantsDoc.FIELD_LIMIT, required = true) @RequestHeader() String limit,
                                                                               @Parameter(description = ConstantsDoc.FIELD_OFFSET, required = true) @RequestHeader() String offset,
                                                                               @Parameter(description = ConstantsDoc.FIELD_ORDER_BY, required = true) @RequestHeader() String orderBy,
                                                                               @Parameter(description = ConstantsDoc.FIELD_TYPE_ORDER, required = true) @RequestHeader() String type) {
        return new ResponseEntity<>(service.getAllPagedUserProfileHistoriesByUserProfile(limit, offset, orderBy, type), HttpStatus.OK);
    }

}
