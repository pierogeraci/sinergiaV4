package it.csa.sinergia.api.services;

import it.csa.sinergia.api.utils.ConstantsDoc;
import it.csa.sinergia.utils.model.UserAuthDTO;
import it.csa.sinergia.utils.model.UserChangePasswordDTO;

/**
 * {@value ConstantsDoc#CLASS_AUTHENTICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface AuthService {

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_CREDENTIALS}
     *
     * @param userAuthDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @param domainUrl   {@value ConstantsDoc#FIELD_DOMAIN_URL}
     * @return String
     */
    String userLogin(UserAuthDTO userAuthDTO, String domainUrl);

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_TOKEN}
     *
     * @return String
     */
    String userLoginByToken();

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_CREDENTIALS}
     *
     * @param userAuthDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @param domainUrl   {@value ConstantsDoc#FIELD_DOMAIN_URL}
     * @return Boolean
     */
    Boolean userLogout(UserAuthDTO userAuthDTO, String domainUrl);

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_TOKEN}
     *
     * @return Boolean
     */
    Boolean userLogoutByToken();

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Boolean
     */
    Boolean userPasswordChange(UserChangePasswordDTO userChangePasswordDTO);

}
