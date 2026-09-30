package it.hndigee.zoon.client_ui.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.client_ui.aop.annotations.TrackTime;
import it.hndigee.zoon.client_ui.model.LoginResponse;
import it.hndigee.zoon.client_ui.model.LogoutRequest;
import it.hndigee.zoon.client_ui.services.AuthService;
import it.hndigee.zoon.client_ui.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;
import it.hndigee.zoon.zoon_utils.model.UserChangePasswordDTO;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

/**
 * {@value ConstantsDoc#CLASS_AUTHENTICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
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
     * @param userAuthDTO {@value ConstantsDoc#TODO_FAB}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/authenticate/login/")
    @Operation(description = ConstantsDoc.METHOD_LOGIN_BY_CREDENTIALS)
    public ResponseEntity<LoginResponse> userLogin(@Parameter(description = ConstantsDoc.TODO_FAB) @Valid @RequestBody() UserAuthDTO userAuthDTO) {
        return service.userLogin(userAuthDTO);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_TOKEN}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/clients/authenticate/login/token/")
    @Operation(description = ConstantsDoc.METHOD_LOGIN_BY_TOKEN)
    public ResponseEntity<ResultResponse> userLoginByToken(HttpServletRequest request) {
        return new ResponseEntity<>(new ResultResponse(null, service.userLoginByToken()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_CREDENTIALS}
     *
     * @param request {@value ConstantsDoc#TODO_FAB}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/authenticate/logout/")
    @Operation(description = ConstantsDoc.METHOD_LOGOUT_BY_CREDENTIALS)
    public ResponseEntity<ResultResponse> userLogout(@Valid @RequestBody LogoutRequest request) {
        return service.userLogout(request.getUsername(), request.getRefreshToken());
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_TOKEN}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/clients/authenticate/logout/token/")
    @Operation(description = ConstantsDoc.METHOD_LOGOUT_BY_TOKEN)
    public ResponseEntity<ResultResponse> userLogoutByToken(HttpServletRequest request) {
        return new ResponseEntity<>(new ResultResponse(null, service.userLogoutByToken()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#TODO_FAB}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/clients/authenticate/password/change/")
    @Operation(description = ConstantsDoc.METHOD_CHANGE_PASSWORD)
    public ResponseEntity<ResultResponse> userPasswordChange(HttpServletRequest request,
            @RequestBody(required = false) UserChangePasswordDTO userChangePasswordDTO) {
        if ("local".equalsIgnoreCase(authMode)) {
            // In modalità locale il cambio password viene eseguito realmente
            // lungo la catena core -> user-manager (hash BCrypt su Postgres).
            if (userChangePasswordDTO == null) {
                throw new it.hndigee.zoon.zoon_utils.exceptions.BadRequestException();
            }
            Boolean changed = service.userPasswordChange(userChangePasswordDTO);
            if (!Boolean.TRUE.equals(changed)) {
                // vecchia password errata o nuova password non conforme
                throw new it.hndigee.zoon.zoon_utils.exceptions.BadRequestException();
            }
            return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_OK_PASSWORD_CHANGE, Boolean.TRUE), HttpStatus.OK);
        }
        String tenant = request.getParameter("tenant");
        String userId = request.getParameter("userId");
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_OK_PASSWORD_CHANGE, service.userPasswordChangeUrl(tenant, userId)), HttpStatus.OK);
    }

    @org.springframework.beans.factory.annotation.Value("${auth.mode:keycloak}")
    private String authMode;

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_EXPIRED_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#TODO_FAB}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/clients/authenticate/password/expired/")
    @Operation(description = ConstantsDoc.METHOD_CHANGE_EXPIRED_PASSWORD)
    public ResponseEntity<ResultResponse> userPasswordExpired(HttpServletRequest request, @Parameter(description = ConstantsDoc.TODO_FAB) @Valid @RequestBody() UserChangePasswordDTO userChangePasswordDTO) {
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_OK_PASSWORD_CHANGE, service.userPasswordExpired(userChangePasswordDTO)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_REGEX_PASSWORD_INFO}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/clients/authenticate/password/regex/info/")
    @Operation(description = ConstantsDoc.METHOD_GET_REGEX_PASSWORD_INFO)
    public ResponseEntity<ResultResponse> getPasswordRegexInfo(HttpServletRequest request) {
        return new ResponseEntity<>(new ResultResponse(null, service.getPasswordRegexInfo()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_REQUEST_RECOVERY_PASSWORD}
     *
     * @param emailAddress {@value ConstantsDoc#FIELD_EMAIL_ADDRESS}
     * @param language     {@value ConstantsDoc#FIELD_LANGUAGE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/authenticate/password/recovery/request/")
    @Operation(description = ConstantsDoc.METHOD_REQUEST_RECOVERY_PASSWORD)
    public ResponseEntity<ResultResponse> userPasswordRecoveryRequest(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_EMAIL_ADDRESS, required = true) @RequestHeader() String emailAddress,
                                                                      @Parameter(description = ConstantsDoc.FIELD_LANGUAGE, required = true) @RequestHeader() String language) {
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_OK_PASSWORD_RECOVERY_REQUEST, service.userPasswordRecoveryRequest(emailAddress, language)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_RECOVERY_PASSWORD}
     *
     * @param tokenRecovery {@value ConstantsDoc#FIELD_TOKEN_RECOVERY}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/authenticate/password/recovery/")
    @Operation(description = ConstantsDoc.METHOD_RECOVERY_PASSWORD)
    public ResponseEntity<ResultResponse> userPasswordRecovery(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_TOKEN_RECOVERY, required = true) @RequestHeader() String tokenRecovery) {
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_OK_PASSWORD_RECOVERY, service.userPasswordRecovery(tokenRecovery)), HttpStatus.OK);
    }
}
