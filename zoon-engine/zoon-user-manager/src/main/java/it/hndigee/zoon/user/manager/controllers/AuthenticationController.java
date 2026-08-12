package it.hndigee.zoon.user.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.user.manager.aop.annotations.TrackTime;
import it.hndigee.zoon.user.manager.services.AuthService;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;
import it.hndigee.zoon.zoon_utils.model.UserChangePasswordDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#CLASS_AUTHENTICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/users/authenticate")
@Tag(name = ConstantsDoc.CLASS_AUTHENTICATION)
public class AuthenticationController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public AuthenticationController(AuthService service) {
        this.service = service;
    }

    private final AuthService service;

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_CREDENTIALS}
     *
     * @param userAuthClientDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/login/")
    @Operation(description = ConstantsDoc.METHOD_LOGIN_BY_CREDENTIALS)
    @Transactional
    public ResponseEntity<String> userLoginByCredentials(@Parameter(description = ConstantsDoc.DOC_USED_KEY_SESSION, required = true) @RequestHeader() String keySession,
                                                         @Parameter(description = ConstantsDoc.DOC_USED_ZOON_CLIENT, required = true) @RequestHeader() String zoonClient,
                                                         @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() UserAuthDTO userAuthClientDTO) {
        return new ResponseEntity<>(service.userLoginByCredentials(userAuthClientDTO, keySession, zoonClient), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_TOKEN}
     *
     * @param token      {@value ConstantsDoc#DOC_USED_TOKEN}
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @param keySession {@value ConstantsDoc#DOC_USED_KEY_SESSION}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/login/token/")
    @Operation(description = ConstantsDoc.METHOD_LOGIN_BY_TOKEN)
    @Transactional
    public ResponseEntity<String> userLoginByToken(@Parameter(description = ConstantsDoc.DOC_USED_TOKEN, required = true) @RequestHeader() String token,
                                                   @Parameter(description = ConstantsDoc.DOC_USED_KEY_SESSION, required = true) @RequestHeader() String keySession,
                                                   @Parameter(description = ConstantsDoc.DOC_USED_ZOON_CLIENT, required = true) @RequestHeader() String zoonClient) {
        return new ResponseEntity<>(service.userLoginByToken(token, zoonClient, keySession), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_CREDENTIALS}
     *
     * @param zoonClient        {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @param userAuthClientDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/logout/")
    @Operation(description = ConstantsDoc.METHOD_LOGOUT_BY_CREDENTIALS)
    @Transactional
    public ResponseEntity<Boolean> userLogoutByCredentials(@Parameter(description = ConstantsDoc.DOC_USED_ZOON_CLIENT, required = true) @RequestHeader() String zoonClient,
                                                           @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() UserAuthDTO userAuthClientDTO) {
        return new ResponseEntity<>(service.userLogoutByCredentials(userAuthClientDTO, zoonClient), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_TOKEN}
     *
     * @param token      {@value ConstantsDoc#DOC_USED_TOKEN}
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/logout/token/")
    @Operation(description = ConstantsDoc.METHOD_LOGOUT_BY_TOKEN)
    @Transactional
    public ResponseEntity<Boolean> userLogoutByToken(@Parameter(description = ConstantsDoc.DOC_USED_TOKEN, required = true) @RequestHeader() String token,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_ZOON_CLIENT, required = true) @RequestHeader() String zoonClient) {
        return new ResponseEntity<>(service.userLogoutByToken(token, zoonClient), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_REQUEST_RECOVERY_PASSWORD}
     *
     * @param emailAddress {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param language     {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/password/recovery/request/")
    @Operation(description = ConstantsDoc.METHOD_REQUEST_RECOVERY_PASSWORD)
    @Transactional
    public ResponseEntity<String> userPasswordRecoveryRequest(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String emailAddress,
                                                              @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String language) {
        return new ResponseEntity<>(service.userPasswordRecoveryRequest(emailAddress, language), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_RECOVERY_PASSWORD}
     *
     * @param tokenRecovery {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/password/recovery/")
    @Operation(description = ConstantsDoc.METHOD_RECOVERY_PASSWORD)
    @Transactional
    public ResponseEntity<LinkedHashMap<String, String>> userPasswordRecovery(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String tokenRecovery) {
        return new ResponseEntity<>(service.userPasswordRecovery(tokenRecovery), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/password/change/")
    @Operation(description = ConstantsDoc.METHOD_CHANGE_PASSWORD)
    @Transactional
    public ResponseEntity<Boolean> userPasswordChange(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() UserChangePasswordDTO userChangePasswordDTO) {
        return new ResponseEntity<>(service.userPasswordChange(userChangePasswordDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_EXPIRED_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/password/expired/")
    @Operation(description = ConstantsDoc.METHOD_CHANGE_EXPIRED_PASSWORD)
    @Transactional
    public ResponseEntity<Boolean> userPasswordExpired(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() UserChangePasswordDTO userChangePasswordDTO) {
        return new ResponseEntity<>(service.userPasswordExpired(userChangePasswordDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_REGEX_PASSWORD_INFO}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/password/regex/info/")
    @Operation(description = ConstantsDoc.METHOD_GET_REGEX_PASSWORD_INFO)
    @Transactional
    public ResponseEntity<Object> getPasswordRegexInfo() {
        return new ResponseEntity<>(service.getPasswordRegexInfo(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_VERIFY_TOKEN}
     *
     * @param token {@value ConstantsDoc#DOC_USED_TOKEN}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/token/verify/")
    @Operation(description = ConstantsDoc.METHOD_VERIFY_TOKEN)
    public ResponseEntity<Boolean> verifyToken(@Parameter(description = ConstantsDoc.DOC_USED_TOKEN, required = true) @RequestHeader() String token,
                                               @Parameter(description = ConstantsDoc.DOC_USED_ZOON_CLIENT, required = true) @RequestHeader() String zoonClient,
                                               @Parameter(description = ConstantsDoc.DOC_USED_KEY_SESSION, required = true) @RequestHeader() String keySession,
                                               @Parameter(description = ConstantsDoc.DOC_USED_COUNTACCESS_TIME, required = true) @RequestHeader() Boolean flagCount
    ) {
        return new ResponseEntity<>(service.verifyToken(token, zoonClient, keySession, flagCount), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_USER_INFO}
     *
     * @param token {@value ConstantsDoc#DOC_USED_TOKEN}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/info/")
    @Operation(description = ConstantsSwagger.SWAGGER_DECODE_TOKEN)
    @Transactional
    public ResponseEntity<AuthInfoDTO> getAuthInfo(@Parameter(description = ConstantsDoc.DOC_USED_TOKEN, required = true) @RequestHeader() String token) {
        return new ResponseEntity<>(service.getAuthInfoByToken(token), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_USER_PROFILE_USED}
     *
     * @param jcrUUID {@value ConstantsDoc#METHOD_PUT_USER_PROFILE_USED}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping("/profiles/currentlyUsed/{jcrUUID}")
    @Operation(description = ConstantsDoc.METHOD_PUT_USER_PROFILE_USED)
    @Transactional
    public ResponseEntity<Boolean> setCurrentlyUsedProfile(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() String jcrUUID) {
        return new ResponseEntity<>(service.setCurrentlyUsedProfile(jcrUUID), HttpStatus.OK);
    }

}
