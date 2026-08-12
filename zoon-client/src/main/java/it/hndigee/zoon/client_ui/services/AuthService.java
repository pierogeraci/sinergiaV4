package it.hndigee.zoon.client_ui.services;

import it.hndigee.zoon.client_ui.model.LoginResponse;
import it.hndigee.zoon.client_ui.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;
import it.hndigee.zoon.zoon_utils.model.UserChangePasswordDTO;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
import org.springframework.http.ResponseEntity;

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
     * @return String
     */
    ResponseEntity<LoginResponse> userLogin(UserAuthDTO userAuthDTO);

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
     * @return Boolean
     */
    ResponseEntity<ResultResponse> userLogout(String username, String refreshToken);

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_TOKEN}
     *
     * @return Boolean
     */
    Boolean userLogoutByToken();

    /**
     * {@value ConstantsDoc#METHOD_REQUEST_RECOVERY_PASSWORD}
     *
     * @param emailAddress {@value ConstantsDoc#FIELD_EMAIL_ADDRESS}
     * @param language     {@value ConstantsDoc#FIELD_LANGUAGE}
     * @return Boolean
     */
    Boolean userPasswordRecoveryRequest(String emailAddress, String language);

    /**
     * {@value ConstantsDoc#METHOD_RECOVERY_PASSWORD}
     *
     * @param tokenRecovery {@value ConstantsDoc#FIELD_TOKEN_RECOVERY}
     * @return Boolean
     */
    Boolean userPasswordRecovery(String tokenRecovery);

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Boolean
     */
    Boolean userPasswordChange(UserChangePasswordDTO userChangePasswordDTO);
    /**
     * {@value ConstantsDoc#METHOD_CHANGE_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return String
     */
    String userPasswordChangeUrl(String tenant, String userId);

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_EXPIRED_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Boolean
     */
    Boolean userPasswordExpired(UserChangePasswordDTO userChangePasswordDTO);

    /**
     * {@value ConstantsDoc#METHOD_GET_REGEX_PASSWORD_INFO}
     *
     * @return Object
     */
    Object getPasswordRegexInfo();

}
