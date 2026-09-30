package it.hndigee.zoon.client_ui.services;

import it.hndigee.zoon.client_ui.model.LoginResponse;
import it.hndigee.zoon.client_ui.security.KeycloakAuthClient;
import it.hndigee.zoon.client_ui.security.TokenResponse;
import it.hndigee.zoon.client_ui.utils.ConstantsDoc;
import it.hndigee.zoon.client_ui.utils.ConstantsParameters;
import it.hndigee.zoon.client_ui.utils.ConstantsUrl;
import it.hndigee.zoon.client_ui.utils.RestTemplateB2B;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;
import it.hndigee.zoon.zoon_utils.model.UserChangePasswordDTO;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#CLASS_AUTHENTICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public AuthServiceImpl(UserLoginService userLoginService, RestTemplateB2B restTemplate) {
        this.userLoginService = userLoginService;
        this.restTemplate = restTemplate;
    }
    @Autowired
    private it.hndigee.zoon.client_ui.security.AuthTokenClient keycloakAuthClient;
    @Autowired
    private final UserLoginService userLoginService;


    private final RestTemplateB2B restTemplate;

    @Override
    public ResponseEntity<LoginResponse> userLogin(UserAuthDTO userAuthDTO) {
        final String username = userAuthDTO != null ? userAuthDTO.getUsername() : null;
        if (username == null || username.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(new LoginResponse(new Multilingual("Username mancante", "Missing username"), null));
        }

        if (!userLoginService.checkUserLoginEligibility(username)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new LoginResponse(
                            new Multilingual("Limite di sessioni contemporanee raggiunto",
                                    "Max concurrent sessions limit reached"),
                            null));
        }

        TokenResponse tokenResponse = keycloakAuthClient.loginWithPassword(userAuthDTO.getUsername(), userAuthDTO.getPassword());
        userLoginService.login(username);

        return ResponseEntity.status(HttpStatus.OK)
                .body(new LoginResponse(
                        new Multilingual("Login effettuato con successo", "Login successful"),
                        tokenResponse.getAccessToken(),
                        tokenResponse.getRefreshToken()
                ));
    }

    @Override
    public String userLoginByToken() {
        return restTemplate.postForObject(ConstantsUrl.Core.LOGIN_BY_TOKEN, null, new HttpHeaders(), String.class);
    }

    @Override
    public ResponseEntity<ResultResponse> userLogout(String username, String refreshToken) {
        if (userLoginService.isUserLogged(username)) {
            userLoginService.logout(username);
        }

        keycloakAuthClient.logout(refreshToken);

        return ResponseEntity.status(HttpStatus.OK)
                .body(new ResultResponse(
                        new Multilingual("Logout effettuato con successo", "Logout successful"),
                        null
                ));
    }

    @Override
    public Boolean userLogoutByToken() {
        return restTemplate.postForObject(ConstantsUrl.Core.LOGOUT_BY_TOKEN, null, new HttpHeaders(), Boolean.class);
    }

    @Override
    public Boolean userPasswordRecoveryRequest(String emailAddress, String language) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.EMAIL_ADDRESS, emailAddress);
        requestHeaders.set(ConstantsParameters.LANGUAGE, language);
        return restTemplate.putForObject(ConstantsUrl.Core.PASSWORD_RECOVERY_REQUEST, null, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean userPasswordRecovery(String tokenRecovery) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.TOKEN_RECOVERY, tokenRecovery);
        return restTemplate.putForObject(ConstantsUrl.Core.PASSWORD_RECOVERY, null, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean userPasswordChange(UserChangePasswordDTO userChangePasswordDTO) {
        return restTemplate.putForObject(ConstantsUrl.Core.PASSWORD_CHANGE, userChangePasswordDTO, new HttpHeaders(), Boolean.class);
    }

    @Override
    public String userPasswordChangeUrl(String tenant, String userId) {
        String urlRealm = Strings.concat("/auth/admin/realms/", tenant);
        String urlUsers = Strings.concat(urlRealm + "/users/", userId);
        return Strings.concat(urlUsers, "/reset-password");
    }

    @Override
    public Boolean userPasswordExpired(UserChangePasswordDTO userChangePasswordDTO) {
        return restTemplate.putForObject(ConstantsUrl.Core.PASSWORD_EXPIRED, userChangePasswordDTO, new HttpHeaders(), Boolean.class);
    }

    @Override
    public Object getPasswordRegexInfo() {
        return restTemplate.getForObject(ConstantsUrl.Core.PASSWORD_REGEX_INFO, new HttpHeaders(), Object.class);
    }

}
