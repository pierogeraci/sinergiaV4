package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.dto.InfoDTO;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;
import it.hndigee.zoon.zoon_utils.model.UserChangePasswordDTO;

import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#CLASS_AUTHENTICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface AuthService {

    /**
     * {@value ConstantsDoc#METHOD_REQUEST_RECOVERY_PASSWORD}
     *
     * @param emailAddress {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param language     {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return String
     */
    String userPasswordRecoveryRequest(String emailAddress, String language);

    /**
     * {@value ConstantsDoc#METHOD_RECOVERY_PASSWORD}
     *
     * @param tokenRecovery {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return UserDTO
     */
    LinkedHashMap<String, String> userPasswordRecovery(String tokenRecovery);

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Boolean
     */
    Boolean userPasswordChange(UserChangePasswordDTO userChangePasswordDTO);

    /**
     * {@value ConstantsDoc#METHOD_CHANGE_EXPIRED_PASSWORD}
     *
     * @param userChangePasswordDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Boolean
     */
    Boolean userPasswordExpired(UserChangePasswordDTO userChangePasswordDTO);

    /**
     * {@value ConstantsDoc#METHOD_GET_REGEX_PASSWORD_INFO}
     *
     * @return Boolean
     */
    Object getPasswordRegexInfo();

    /**
     * {@value ConstantsDoc#METHOD_VERIFY_TOKEN}
     *
     * @param token      {@value ConstantsDoc#DOC_USED_HTTP_HEADERS}
     * @param zoonClient
     * @param keySession
     * @return Boolean
     */
    Boolean verifyToken(String token, String zoonClient, String keySession, Boolean countFlag);

    /**
     * {@value ConstantsDoc#METHOD_PUT_USER_PROFILE_USED}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return UserProfile
     */
    Boolean setCurrentlyUsedProfile(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_CREDENTIALS}
     *
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_DTO}
     * @param keySession {@value ConstantsDoc#DOC_USED_KEY_SESSION}
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @return String
     */
    String userLoginByCredentials(UserAuthDTO objectDTO, String keySession, String zoonClient);

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_CREDENTIALS}
     *
     * @param userAuthClientDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param zoonClient        {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @return Boolean
     */
    Boolean userLogoutByCredentials(UserAuthDTO userAuthClientDTO, String zoonClient);

    /**
     * {@value ConstantsDoc#METHOD_LOGIN_BY_TOKEN}
     *
     * @param token      {@value ConstantsDoc#DOC_USED_TOKEN}
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @param keySession {@value ConstantsDoc#DOC_USED_KEY_SESSION}
     * @return Boolean
     */
    String userLoginByToken(String token, String zoonClient, String keySession);

    /**
     * {@value ConstantsDoc#METHOD_LOGOUT_BY_TOKEN}
     *
     * @param token      {@value ConstantsDoc#DOC_USED_TOKEN}
     * @param zoonClient {@value ConstantsDoc#DOC_USED_ZOON_CLIENT}
     * @return Boolean
     */
    Boolean userLogoutByToken(String token, String zoonClient);

    /**
     * {@value ConstantsDoc#DOC_GET_JCR_TOKEN}
     *
     * @param username {@value ConstantsDoc#FIELD_USERNAME}
     * @param password {@value ConstantsDoc#FIELD_PASSWORD}
     * @return String
     */
    String getJcrTokenUser(String username, String password);

    /**
     * {@value ConstantsDoc#DOC_LOGOUT_JCR_TOKEN}
     *
     * @param jcrToken {@value ConstantsDoc#DOC_USED_JCR_TOKEN}
     */
    void logoutJcrUserByToken(String jcrToken);

    /**
     * {@value ConstantsDoc#DOC_GET_USER_INFO}
     */
    InfoDTO getInfo();

    /**
     * {@value ConstantsDoc#DOC_GET_USER_INFO}
     *
     * @param token {@value ConstantsDoc#DOC_USED_JCR_TOKEN}
     */
    AuthInfoDTO getAuthInfoByToken(String token);
}
