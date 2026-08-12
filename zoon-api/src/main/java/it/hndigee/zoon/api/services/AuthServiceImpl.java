package it.hndigee.zoon.api.services;

import it.hndigee.zoon.api.utils.*;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;
import it.hndigee.zoon.zoon_utils.model.UserChangePasswordDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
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
    public AuthServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;
    
    @Override
    public String userLogin(UserAuthDTO userAuthDTO, String domainUrl) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.DOMAIN_URL, domainUrl);
        return restTemplate.postForObject(ConstantsUrl.Core.LOGIN_BY_CREDENTIALS, userAuthDTO, requestHeaders, String.class);
    }
    
    @Override
    public String userLoginByToken() {
        return restTemplate.postForObject(ConstantsUrl.Core.LOGIN_BY_TOKEN, null, new HttpHeaders(), String.class);
    }
    
    @Override
    public Boolean userLogout(UserAuthDTO userAuthDTO, String domainUrl) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.DOMAIN_URL, domainUrl);
        return restTemplate.putForObject(ConstantsUrl.Core.LOGOUT_BY_CREDENTIALS, userAuthDTO, requestHeaders, Boolean.class);
    }
    
    @Override
    public Boolean userLogoutByToken() {
        return restTemplate.postForObject(ConstantsUrl.Core.LOGOUT_BY_TOKEN, null, new HttpHeaders(), Boolean.class);
    }
    
    @Override
    public Boolean userPasswordChange(UserChangePasswordDTO userChangePasswordDTO) {
        return restTemplate.putForObject(ConstantsUrl.Core.PASSWORD_CHANGE, userChangePasswordDTO, new HttpHeaders(), Boolean.class);
    }

}
