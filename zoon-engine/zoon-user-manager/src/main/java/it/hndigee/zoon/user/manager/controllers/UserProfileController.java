package it.hndigee.zoon.user.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.user.manager.aop.annotations.TrackTime;
import it.hndigee.zoon.user.manager.model.UserProfile;
import it.hndigee.zoon.user.manager.model.dto.InfoDTO;
import it.hndigee.zoon.user.manager.model.dto.PropertyVisibleDTO;
import it.hndigee.zoon.user.manager.model.dto.UpdateUserProfileDTO;
import it.hndigee.zoon.user.manager.services.AuthService;
import it.hndigee.zoon.user.manager.services.UserProfileEntityPropertyVisibleService;
import it.hndigee.zoon.user.manager.services.UserProfileService;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.sql.Timestamp;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_PROFILE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/users/profiles")
@Tag(name = ConstantsDoc.CLASS_PROFILE)
public class UserProfileController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service                                 {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param authService                             {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param userProfileEntityPropertyVisibleService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public UserProfileController(UserProfileService service, AuthService authService, UserProfileEntityPropertyVisibleService userProfileEntityPropertyVisibleService) {
        this.service = service;
        this.authService = authService;
        this.userProfileEntityPropertyVisibleService = userProfileEntityPropertyVisibleService;
    }

    private final UserProfileService service;

    private final AuthService authService;

    private final UserProfileEntityPropertyVisibleService userProfileEntityPropertyVisibleService;

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/currentlyUsed/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_USER_PROFILE)
    public ResponseEntity<LinkedHashMap<String, Object>> getUserProfileCurrentlyUsed() {
        InfoDTO infoDTO = authService.getInfo();
        return new ResponseEntity<>(service.getCurrentlyUsedProfileInfo(infoDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_USER_PROFILE)
    public ResponseEntity<Object> getMyProfiles() {
        return new ResponseEntity<>(service.getMyProfiles(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_USER_PROFILE)
    public ResponseEntity<UserProfile> saveUserProfile(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @RequestBody() UpdateUserProfileDTO objectDTO) {
        return new ResponseEntity<>(service.save(RequestContext.getContext().getFrameworkServerConfig().getIdOrganization(), new Timestamp(new Date().getTime()).toString(), objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_USER_PROFILE)
    public ResponseEntity<Boolean> deleteUserProfile(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.delete(jcrUUID, RequestContext.getContext().getFrameworkServerConfig().getIdOrganization()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param entityType    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param objectListDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/entities/properties/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_USER_PROFILE_ENTITY_PROPERTY_VISIBLE)
    @Transactional
    public ResponseEntity<Boolean> createUserProfileEntityPropertiesVisible(@Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader() String entityType,
                                                                            @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() List<PropertyVisibleDTO> objectListDTO) {
        return new ResponseEntity<>(userProfileEntityPropertyVisibleService.createUserProfileEntityPropertiesVisible(entityType, objectListDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entities/properties/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_USER_PROFILE_ENTITY_PROPERTY_VISIBLE)
    @Transactional
    public ResponseEntity<List<PropertyVisibleDTO>> getUserProfileEntityPropertiesVisible(@Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader() String entityType) {
        return new ResponseEntity<>(userProfileEntityPropertyVisibleService.getUserProfileEntityPropertiesVisible(entityType), HttpStatus.OK);
    }

}
