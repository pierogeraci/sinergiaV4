package it.hndigee.zoon.core.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.core.aop.annotations.NoTokenValidation;
import it.hndigee.zoon.core.aop.annotations.TrackTime;
import it.hndigee.zoon.core.services.AuthService;
import it.hndigee.zoon.core.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * {@value ConstantsDoc#CLASS_AUTHENTICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/authenticate")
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
     * @param keySession  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param zoonClient  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param userAuthDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PostMapping(value = "/login/")
    @Operation(description = ConstantsDoc.METHOD_LOGIN_BY_CREDENTIALS)
    public ResponseEntity<String> userLogin(@Parameter(description = ConstantsDoc.DOC_USED_KEY_SESSION, required = true) @RequestHeader() String keySession,
                                            @Parameter(description = ConstantsDoc.DOC_USED_ZOON_CLIENT, required = true) @RequestHeader() String zoonClient,
                                            @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestBody() UserAuthDTO userAuthDTO) {
        return new ResponseEntity<>(service.userLogin(userAuthDTO, zoonClient, keySession), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_TOKEN}
     *
     * @param keySession {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PostMapping(value = "/login/token/")
    @Operation(description = ConstantsDoc.METHOD_LOGIN_BY_TOKEN)
    public ResponseEntity<String> userLoginByToken(@Parameter(description = ConstantsDoc.DOC_USED_KEY_SESSION, required = true) @RequestHeader() String keySession,
                                                   @Parameter(description = ConstantsDoc.DOC_USED_ZOON_CLIENT, required = true) @RequestHeader() String zoonClient) {
        return new ResponseEntity<>(service.userLoginByToken(zoonClient, keySession), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_CREDENTIALS
     *
     * @param zoonClient  {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @param userAuthDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/logout/")
    @Operation(description = ConstantsDoc.METHOD_LOGOUT_BY_CREDENTIALS)
    public ResponseEntity<Boolean> userLogout(@Parameter(description = ConstantsDoc.DOC_USED_ZOON_CLIENT, required = true) @RequestHeader() String zoonClient,
                                              @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @RequestBody() UserAuthDTO userAuthDTO) {
        return new ResponseEntity<>(service.userLogout(userAuthDTO, zoonClient), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_TOKEN
     *
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PostMapping(value = "/logout/token/")
    @Operation(description = ConstantsDoc.METHOD_LOGOUT_BY_TOKEN)
    public ResponseEntity<Boolean> userLogoutByToken(@Parameter(description = ConstantsDoc.DOC_USED_ZOON_CLIENT, required = true) @RequestHeader() String zoonClient) {
        return new ResponseEntity<>(service.userLogoutByToken(zoonClient), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_REQUEST_RECOVERY_PASSWORD}
     *
     * @param emailAddress {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param language     {@value ConstantsDoc#FIELD_LANGUAGE}
     * @param baseUrl      {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/password/recovery/request/")
    @Operation(description = ConstantsDoc.METHOD_REQUEST_RECOVERY_PASSWORD)
    public ResponseEntity<Boolean> userPasswordRecoveryRequest(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String emailAddress,
                                                               @Parameter(description = ConstantsDoc.FIELD_LANGUAGE, required = true) @RequestHeader() String language,
                                                               @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String baseUrl) {
        return new ResponseEntity<>(service.userPasswordRecoveryRequest(emailAddress, language, baseUrl), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_RECOVERY_PASSWORD}
     *
     * @param tokenRecovery {@value ConstantsDoc#FIELD_TOKEN_RECOVERY}
     * @param baseUrl       {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/password/recovery/")
    @Operation(description = ConstantsDoc.METHOD_RECOVERY_PASSWORD)
    public ResponseEntity<Boolean> userPasswordRecovery(@Parameter(description = ConstantsDoc.FIELD_TOKEN_RECOVERY, required = true) @RequestHeader() String tokenRecovery,
                                                        @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String baseUrl) {
        return new ResponseEntity<>(service.userPasswordRecovery(tokenRecovery, baseUrl), HttpStatus.OK);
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
    public ResponseEntity<Boolean> userPasswordChange(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() Object userChangePasswordDTO) {
        return new ResponseEntity<>(service.userPasswordChange(userChangePasswordDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_EXPIRED_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/password/expired/")
    @Operation(description = ConstantsDoc.METHOD_CHANGE_EXPIRED_PASSWORD)
    public ResponseEntity<Boolean> userPasswordExpired(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() Object userChangePasswordDTO) {
        return new ResponseEntity<>(service.userPasswordExpired(userChangePasswordDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_REGEX_PASSWORD_INFO}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @GetMapping(value = "/password/regex/info/")
    @Operation(description = ConstantsDoc.METHOD_GET_REGEX_PASSWORD_INFO)
    public ResponseEntity<Object> getPasswordRegexInfo() {
        return new ResponseEntity<>(service.getPasswordRegexInfo(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_VERIFY_TOKEN}
     *
     * @param keySession {@value ConstantsDoc#DOC_USED_KEY_SESSION}
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/token/verify/")
    @Operation(description = ConstantsDoc.METHOD_VERIFY_TOKEN)
    public ResponseEntity<Boolean> verifyToken(@Parameter(description = ConstantsDoc.DOC_USED_KEY_SESSION, required = true) @RequestHeader() String keySession,
                                               @Parameter(description = ConstantsDoc.DOC_USED_ZOON_CLIENT, required = true) @RequestHeader() String zoonClient) {
        return new ResponseEntity<>(service.verifyToken(zoonClient, keySession, false), HttpStatus.OK);
    }

}
