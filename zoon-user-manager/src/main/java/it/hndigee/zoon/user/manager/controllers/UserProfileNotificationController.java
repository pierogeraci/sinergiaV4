package it.hndigee.zoon.user.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.user.manager.aop.annotations.TrackTime;
import it.hndigee.zoon.user.manager.model.UserProfileNotification;
import it.hndigee.zoon.user.manager.model.dto.ItemNotificationUpdateDTO;
import it.hndigee.zoon.user.manager.model.dto.UserProfileNotificationDTO;
import it.hndigee.zoon.user.manager.repository.UserProfileNotificationRepository;
import it.hndigee.zoon.user.manager.services.UserProfileNotificationService;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsParameters;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_USER_PROFILE_NOTIFICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/users/profiles")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_USER_PROFILE_NOTIFICATION)
public class UserProfileNotificationController extends SearchAbstractController<UserProfileNotification, Long> {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository  {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service     {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public UserProfileNotificationController(UserProfileNotificationRepository repository, UserProfileNotificationService service) {
        super(repository);
        this.service = service;
    }

    private final UserProfileNotificationService service;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/notifications/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_USER_PROFILE_NOTIFICATION)
    @Transactional
    public ResponseEntity<UserProfileNotification> createUserProfileNotification(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() UserProfileNotificationDTO objectDTO) {
        return new ResponseEntity<>(service.saveUserProfileNotification(objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ}
     *
     * @param id {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping("/notifications/reads/{id}")
    @Operation(description = ConstantsDoc.METHOD_PUT_NOTIFICATION_READ)
    @Transactional
    public ResponseEntity<Boolean> saveUserProfileNotificationRead(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(service.saveUserProfileNotificationRead(this.getUserProfileNotificationByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_UNREAD}
     *
     * @param id {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping("/notifications/unreads/{id}")
    @Operation(description = ConstantsDoc.METHOD_PUT_NOTIFICATION_UNREAD)
    @Transactional
    public ResponseEntity<Boolean> saveUserProfileNotificationUnread(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(service.saveUserProfileNotificationUnread(this.getUserProfileNotificationByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTIFICATION_READ_ALL}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping("/notifications/reads/all/")
    @Operation(description = ConstantsDoc.METHOD_PUT_NOTIFICATION_READ_ALL)
    @Transactional
    public ResponseEntity<Boolean> saveAllNotificationByUserProfileRead() {
        return new ResponseEntity<>(service.saveAllNotificationByUserProfileRead(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/notifications/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ALL_USER_PROFILE_NOTIFICATION)
    public ResponseEntity<UserProfileNotification> getUserProfileNotificationByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() Long id) {
        UserProfileNotification objectBean = super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#METHOD_COUNT_ALL_UNREAD_NOTIFICATION}
     *
     * @param limit         {@value ConstantsDoc#DOC_USED_LIMIT}
     * @param search        {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/notifications/unreads/count/")
    @Operation(description = ConstantsDoc.METHOD_COUNT_ALL_UNREAD_NOTIFICATION)
    public ResponseEntity<Integer> getCountAllNotificationsUnreadByUserProfile(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT, required = true) @RequestHeader() String limit,
                                                                               @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader() String search) {
        Long idProfile = RequestContext.getContext().getAuthInfo().getIdProfile();
        if (!search.equalsIgnoreCase("")) {
            search = search.concat(";");
        }
        search = search.concat("idUserProfile==" + idProfile);
        Page<UserProfileNotification> dataFound = findUserProfileNotificationsPagedByFilters(Integer.parseInt(limit), 0, "id", ConstantsParameters.SEARCH_TYPE_ASC, search).getBody();
        if (dataFound != null) {
            return new ResponseEntity<>(dataFound.getNumberOfElements(), HttpStatus.OK);
        } else {
            return new ResponseEntity<>(0, HttpStatus.OK);
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_ALL}
     *
     * @param limit         {@value ConstantsDoc#DOC_USED_LIMIT}
     * @param offset        {@value ConstantsDoc#DOC_USED_OFFSET}
     * @param orderBy       {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type          {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search        {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/notifications/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_USER_PROFILE_NOTIFICATION)
    public ResponseEntity<Page<UserProfileNotification>> getPagedAllNotificationsByUserProfilePK(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT, required = true) @RequestHeader() String limit,
                                                                                                 @Parameter(description = ConstantsDoc.DOC_USED_OFFSET, required = true) @RequestHeader() String offset,
                                                                                                 @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY, required = true) @RequestHeader() String orderBy,
                                                                                                 @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER, required = true) @RequestHeader() String type,
                                                                                                 @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader() String search) {
        Long idProfile = RequestContext.getContext().getAuthInfo().getIdProfile();
        if (!search.equalsIgnoreCase("")) {
            search = search.concat(";");
        }
        search = search.concat("idUserProfile==" + idProfile);
        return new ResponseEntity<>(this.findUserProfileNotificationsPagedByFilters(Integer.parseInt(limit), Integer.parseInt(offset), orderBy, type, search).getBody(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param orderBy {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type    {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/notifications/search/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_USER_PROFILE_NOTIFICATION)
    public ResponseEntity<List<UserProfileNotification>> findUserProfileNotificationsByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                                               @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                                               @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>(super.findByFilters(orderBy, type, search, UserProfileNotification.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS_PAGED}
     *
     * @param limit   {@value ConstantsDoc#DOC_USED_LIMIT}
     * @param offset  {@value ConstantsDoc#DOC_USED_OFFSET}
     * @param orderBy {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type    {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/notifications/search/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_USER_PROFILE_NOTIFICATION)
    public ResponseEntity<Page<UserProfileNotification>> findUserProfileNotificationsPagedByFilters(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                                                                    @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                                                                    @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                                                    @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                                                    @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>(super.findPaged(limit, offset, orderBy, type, search, UserProfileNotification.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping("/notifications/items/")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_USER_PROFILE_NOTIFICATION)
    @Transactional
    public ResponseEntity<Boolean> updateNotificationsItemData(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA) @Valid @RequestBody ItemNotificationUpdateDTO objectDTO) {
        return new ResponseEntity<>(service.updateNotificationsItemData(objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_NOTIFICATION}
     *
     * @param itemJcrUUID {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/notifications/items/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_NOTIFICATION)
    public ResponseEntity<Boolean> deleteNotificationsByJcrUUID(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @RequestHeader() String itemJcrUUID) {
        return new ResponseEntity<>(service.deleteNotificationsByJcrUUID(itemJcrUUID), HttpStatus.OK);
    }

}
