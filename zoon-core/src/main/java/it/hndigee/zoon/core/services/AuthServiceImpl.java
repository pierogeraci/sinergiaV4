package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.utils.*;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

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
     * @param emailService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param configService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public AuthServiceImpl(RestTemplateB2B restTemplate, EmailService emailService, ConfigService configService) {
        this.restTemplate = restTemplate;
        this.emailService = emailService;
        this.configService = configService;
    }

    private final RestTemplateB2B restTemplate;

    private final EmailService emailService;

    private final ConfigService configService;
    @Override
    public Boolean verifyToken(String zoonClient, String keySession, Boolean flagCount) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ZOON_CLIENT, zoonClient);
        if (keySession == null) {
            keySession = RequestContext.getContext().getHeaderParameter("x-session-key");
        }
        requestHeaders.set(ConstantsParameters.KEY_SESSION, keySession);
        requestHeaders.set(ConstantsParameters.COUNT_FLAG, String.valueOf(flagCount));
        return restTemplate.putForObject(ConstantsUrl.UserManager.VERIFY_TOKEN, null, requestHeaders, Boolean.class);
    }

    @Override
    public String userLogin(UserAuthDTO userAuthDTO, String zoonClient, String keySession) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ZOON_CLIENT, zoonClient);
        requestHeaders.set(ConstantsParameters.KEY_SESSION, keySession);
        String token = restTemplate.postForObject(ConstantsUrl.UserManager.LOGIN_BY_CREDENTIALS, userAuthDTO, requestHeaders, String.class);
        RequestContext.getContext().setHeaderParameter(ConstantsParameters.TOKEN, token);
        AuthInfoDTO authInfo = getAuthInfo();
        RequestContext.getContext().setAuthInfo(authInfo);
        configService.configUserSetCurrentLanguage(userAuthDTO.getLanguage());
        return token;
    }

    @Override
    public String userLoginByToken(String zoonClient, String keySession) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ZOON_CLIENT, zoonClient);
        requestHeaders.set(ConstantsParameters.KEY_SESSION, keySession);
        return restTemplate.postForObject(ConstantsUrl.UserManager.LOGIN_BY_TOKEN, null, requestHeaders, String.class);
    }

    @Override
    public Boolean userLogout(UserAuthDTO userAuthDTO, String zoonClient) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ZOON_CLIENT, zoonClient);
        return restTemplate.putForObject(ConstantsUrl.UserManager.LOGOUT_BY_CREDENTIALS, userAuthDTO, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean userLogoutByToken(String zoonClient) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ZOON_CLIENT, zoonClient);
        return restTemplate.putForObject(ConstantsUrl.UserManager.LOGOUT_BY_TOKEN, null, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean userPasswordRecoveryRequest(String emailAddress, String language, String baseUrl) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.EMAIL_ADDRESS, emailAddress);
        requestHeaders.set(ConstantsParameters.LANGUAGE, language);
        String tokenRecovery = restTemplate.putForObject(ConstantsUrl.UserManager.PASSWORD_RECOVERY_REQUEST, null, requestHeaders, String.class);

        // Valorizzo i dati del template
        Map<String, Object> mailData = new HashMap<>();
        mailData.put("baseUrl", Utils.getBaseUrl(baseUrl));
        mailData.put("tokenRecovery", tokenRecovery);
        return emailService.sendMailUser(RequestContext.getContext().getFrameworkServerConfig().getIdOrganization(), emailAddress, language, ConstantsParameters.TEMPLATE_RESET_PASSWORD_REQUEST_USER, mailData);
    }

    @Override
    public Boolean userPasswordRecovery(String tokenRecovery, String baseUrl) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.TOKEN_RECOVERY, tokenRecovery);
        var recoveryResult = restTemplate.putForObject(ConstantsUrl.UserManager.PASSWORD_RECOVERY, null, requestHeaders, LinkedHashMap.class);
        if (recoveryResult != null) {
            // Valorizzo i dati del template
            Map<String, Object> mailData = new HashMap<>();
            mailData.put("username", recoveryResult.get("username"));
            mailData.put("password", recoveryResult.get("password"));
            mailData.put("baseUrl", Utils.getBaseUrl(baseUrl));
            return emailService.sendMailUser(Long.valueOf((String) recoveryResult.get("idOrganization")), (String) recoveryResult.get("emailAddress"), (String) recoveryResult.get("language"), ConstantsParameters.TEMPLATE_RESET_PASSWORD_USER, mailData);
        }
        return Boolean.FALSE;
    }

    @Override
    public Boolean userPasswordChange(Object userChangePasswordDTO) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.PASSWORD_CHANGE, userChangePasswordDTO, new HttpHeaders(), Boolean.class);
    }

    @Override
    public Boolean userPasswordExpired(Object userChangePasswordDTO) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.PASSWORD_CHANGE_EXPIRED, userChangePasswordDTO, new HttpHeaders(), Boolean.class);
    }

    @Override
    public Object getPasswordRegexInfo() {
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_PASSWORD_REGEX_INFO, new HttpHeaders(), Object.class);
    }

    @Override
    public AuthInfoDTO getAuthInfo() {
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_AUTH_INFO, new HttpHeaders(), AuthInfoDTO.class);
    }

}
