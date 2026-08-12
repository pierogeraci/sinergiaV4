package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;

/**
 * {@value ConstantsDoc#CLASS_AUTHENTICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface AuthService {

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_CREDENTIALS}
     *
     * @param userAuthDTO {@value ConstantsDoc#DOC_USED_DTO}
     * @param zoonClient  {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @param keySession  {@value ConstantsDoc#DOC_USED_KEY_SESSION}
     * @return String
     */
    String userLogin(UserAuthDTO userAuthDTO, String zoonClient, String keySession);

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_TOKEN}
     *
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @param keySession {@value ConstantsDoc#DOC_USED_KEY_SESSION}
     * @return String
     */
    String userLoginByToken(String zoonClient, String keySession);

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_CREDENTIALS}
     *
     * @param userAuthDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param zoonClient  {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @return Boolean
     */
    Boolean userLogout(UserAuthDTO userAuthDTO, String zoonClient);

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_TOKEN}
     *
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @return Boolean
     */
    Boolean userLogoutByToken(String zoonClient);

    /**
     * {@value ConstantsDoc#METHOD_REQUEST_RECOVERY_PASSWORD}
     *
     * @param emailAddress {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param language     {@value ConstantsDoc#FIELD_LANGUAGE}
     * @param baseUrl      {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Boolean
     */
    Boolean userPasswordRecoveryRequest(String emailAddress, String language, String baseUrl);

    /**
     * {@value ConstantsDoc#METHOD_RECOVERY_PASSWORD}
     *
     * @param tokenRecovery {@value ConstantsDoc#FIELD_TOKEN_RECOVERY}
     * @param baseUrl       {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Boolean
     */
    Boolean userPasswordRecovery(String tokenRecovery, String baseUrl);

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Boolean
     */
    Boolean userPasswordChange(Object userChangePasswordDTO);

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_EXPIRED_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Boolean
     */
    Boolean userPasswordExpired(Object userChangePasswordDTO);

    /**
     * {@value ConstantsDoc#METHOD_GET_REGEX_PASSWORD_INFO}
     *
     * @return Object
     */
    Object getPasswordRegexInfo();

    /**
     * {@value ConstantsDoc#DOC_GET_USER_INFO}
     *
     * @return AuthInfoDTO
     */
    AuthInfoDTO getAuthInfo();

    /**
     * {@value ConstantsDoc#METHOD_VERIFY_TOKEN}
     *
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @param keySession {@value ConstantsDoc#DOC_USED_KEY_SESSION}
     * @return Boolean
     */
    Boolean verifyToken(String zoonClient, String keySession, Boolean countFlag);

}
