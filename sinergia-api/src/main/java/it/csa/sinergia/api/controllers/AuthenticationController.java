package it.csa.sinergia.api.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.api.aop.annotations.TrackTime;
import it.csa.sinergia.api.services.AuthService;
import it.csa.sinergia.api.utils.ConstantsDoc;
import it.csa.sinergia.utils.model.UserAuthDTO;
import it.csa.sinergia.utils.model.UserChangePasswordDTO;
import it.csa.sinergia.utils.utils.Multilingual;
import it.csa.sinergia.utils.utils.ResultResponse;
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
@RequestMapping("/v1/api")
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
     * @param domainUrl   {@value ConstantsDoc#FIELD_DOMAIN_URL}
     * @param userAuthDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/authenticate/login/")
    @Operation(description = ConstantsDoc.METHOD_LOGIN_BY_CREDENTIALS)
    @io.swagger.v3.oas.annotations.security.SecurityRequirements
    public ResponseEntity<ResultResponse> userLogin(@Parameter(description = "Tenant applicativo richiesto", required = true) @RequestHeader("x-tenant-id") String domainUrl,
                                                    @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT) @Valid @RequestBody() UserAuthDTO userAuthDTO) {

        return new ResponseEntity<>(new ResultResponse(null, service.userLogin(userAuthDTO, domainUrl)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_TOKEN}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/authenticate/login/token/")
    @Operation(description = ConstantsDoc.METHOD_LOGIN_BY_TOKEN)
    public ResponseEntity<ResultResponse> userLogin() {
        return new ResponseEntity<>(new ResultResponse(null, service.userLoginByToken()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_CREDENTIALS}
     *
     * @param domainUrl   {@value ConstantsDoc#FIELD_DOMAIN_URL}
     * @param userAuthDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/authenticate/logout/")
    @Operation(description = ConstantsDoc.METHOD_LOGOUT_BY_CREDENTIALS)
    public ResponseEntity<ResultResponse> userLogout(@Parameter(description = "Tenant autenticato", required = true) @RequestHeader("x-tenant-id") String domainUrl,
                                                     @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT) @Valid @RequestBody() UserAuthDTO userAuthDTO) {
        return new ResponseEntity<>(new ResultResponse(null, service.userLogout(userAuthDTO, domainUrl)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_TOKEN}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/authenticate/logout/token/")
    @Operation(description = ConstantsDoc.METHOD_LOGOUT_BY_TOKEN)
    public ResponseEntity<ResultResponse> userLogoutByToken() {
        return new ResponseEntity<>(new ResultResponse(null, service.userLogoutByToken()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/authenticate/password/change/")
    @Operation(description = ConstantsDoc.METHOD_CHANGE_PASSWORD)
    public ResponseEntity<ResultResponse> userPasswordChange(@Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT) @Valid @RequestBody() UserChangePasswordDTO userChangePasswordDTO) {
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_RESULT_SAVE_OK, service.userPasswordChange(userChangePasswordDTO)), HttpStatus.OK);
    }

}
