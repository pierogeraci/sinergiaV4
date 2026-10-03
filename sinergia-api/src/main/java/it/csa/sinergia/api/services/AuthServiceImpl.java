package it.csa.sinergia.api.services;

import it.csa.sinergia.api.utils.*;
import it.csa.sinergia.utils.model.UserAuthDTO;
import it.csa.sinergia.utils.model.UserChangePasswordDTO;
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
    public AuthServiceImpl(RestTemplateB2B restTemplate,
                           it.csa.sinergia.api.security.ExternalIdentityService identity) {
        this.restTemplate = restTemplate;
        this.identity = identity;
    }

    private final RestTemplateB2B restTemplate;
    private final it.csa.sinergia.api.security.ExternalIdentityService identity;
    
    @Override
    public String userLogin(UserAuthDTO userAuthDTO, String domainUrl) {
        return identity.login(userAuthDTO, domainUrl);
    }
    
    @Override
    public String userLoginByToken() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken))
            throw new it.csa.sinergia.api.security.ApiAccessFailure(401, "AUTHENTICATION_REQUIRED");
        return ((org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken) auth)
                .getToken().getTokenValue();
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
