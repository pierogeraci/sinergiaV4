package it.hndigee.zoon.user.manager.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.hndigee.zoon.user.manager.config.ConfigUrlProperties;
import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.model.UserOnline;
import it.hndigee.zoon.user.manager.model.dto.InfoDTO;
import it.hndigee.zoon.user.manager.model.dto.TokenContentDTO;
import it.hndigee.zoon.user.manager.model.dto.TokenContentResetPasswordDTO;
import it.hndigee.zoon.user.manager.model.dto.UserOnlineDTO;
import it.hndigee.zoon.user.manager.utils.*;
import it.hndigee.zoon.zoon_utils.exceptions.*;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import it.hndigee.zoon.zoon_utils.model.UserAuthDTO;
import it.hndigee.zoon.zoon_utils.model.UserChangePasswordDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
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
     * @param restTemplate               {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     * @param userService                {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param userOnlineService          {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param userProfileService         {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param roleDefinitionAdminService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public AuthServiceImpl(RestTemplateB2B restTemplate, UserService userService, RoleService roleService, GroupService groupService, RoleDefinitionService roleDefinitionService,
                           UserOnlineService userOnlineService, UserProfileService userProfileService, RoleDefinitionAdminService roleDefinitionAdminService, ConfigUrlProperties configUrlProperties) {
        this.restTemplate = restTemplate;
        this.userService = userService;
        this.userOnlineService = userOnlineService;
        this.userProfileService = userProfileService;
        this.roleService = roleService;
        this.groupService = groupService;
        this.roleDefinitionService = roleDefinitionService;
        this.roleDefinitionAdminService = roleDefinitionAdminService;
        this.configUrlProperties = configUrlProperties;
    }

    private final RestTemplateB2B restTemplate;

    private final UserOnlineService userOnlineService;

    private final UserService userService;

    private final UserProfileService userProfileService;

    private final RoleService roleService;

    private final GroupService groupService;

    private final RoleDefinitionService roleDefinitionService;

    private final RoleDefinitionAdminService roleDefinitionAdminService;

    private final ConfigUrlProperties configUrlProperties;

    /** Modalità di autenticazione: keycloak (default) o local */
    @org.springframework.beans.factory.annotation.Value("${auth.mode:keycloak}")
    private String authMode;

    /** Presente solo con auth.mode=local */
    @Autowired(required = false)
    private LocalAuthService localAuthService;

    @org.springframework.beans.factory.annotation.Value("${headers.username}")
    private String headerUsername;

    /** Regex della password locale (coerente con la policy del seed: min 8, maiuscola, minuscola, cifra, carattere speciale) */
    private static final String LOCAL_PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$";

    private boolean isLocalAuth() {
        return "local".equalsIgnoreCase(authMode) && localAuthService != null;
    }

    /** Ricava lo username corrente dall'header propagato dai servizi a monte. */
    private String currentUsernameFromRequest() {
        org.springframework.web.context.request.RequestAttributes attrs =
                org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        if (attrs instanceof org.springframework.web.context.request.ServletRequestAttributes) {
            return ((org.springframework.web.context.request.ServletRequestAttributes) attrs)
                    .getRequest().getHeader(headerUsername);
        }
        return null;
    }

    /** Cambio password in modalità locale: verifica la vecchia password e aggiorna l'hash. */
    private Boolean localPasswordChange(String username, String oldPassword, String newPassword) {
        if (ObjectUtils.isEmpty(username) || ObjectUtils.isEmpty(oldPassword) || ObjectUtils.isEmpty(newPassword)) {
            throw new BadRequestException();
        }
        if (!newPassword.matches(LOCAL_PASSWORD_REGEX)) {
            throw new BadRequestException();
        }
        it.hndigee.zoon.user.manager.model.localauth.LocalAuthRequest verifyRequest =
                new it.hndigee.zoon.user.manager.model.localauth.LocalAuthRequest();
        verifyRequest.setUsername(username);
        verifyRequest.setPassword(oldPassword);
        it.hndigee.zoon.user.manager.model.localauth.LocalAuthResponse verify = localAuthService.verify(verifyRequest);
        if (verify == null || !verify.isValid()) {
            return Boolean.FALSE;
        }
        localAuthService.setPassword(verify.getUserId(), newPassword, username, verify.getEmail(), null, null);
        return Boolean.TRUE;
    }

    @Override
    public String userLoginByCredentials(UserAuthDTO objectDTO, String keySession, String zoonClient) {
        if (objectDTO.getUsername() == null || objectDTO.getPassword() == null) {
            throw new BadRequestException();
        }
        return this.userLogin(objectDTO.getUsername(), objectDTO.getPassword(), keySession, zoonClient);
    }

    @Override
    public String userLoginByToken(String token, String zoonClient, String keySession) {
        TokenContentDTO tokenContentDTO = ProtectionUtils.decodeToken(token);
        if (tokenContentDTO == null) {
            throw new TechnicalException();
        }
        return this.userLogin(tokenContentDTO.getUsername(), null, keySession, zoonClient);
    }

    @SneakyThrows
    private String userLogin(String username, String password, String keySession, String zoonClient) {
        FrameworkServerConfigDTO frameworkServerConfig = RequestContext.getContext().getFrameworkServerConfig();
        Long idOrganization = frameworkServerConfig.getIdOrganization();
        String jcrURL = Utils.getJcrURLFromFrameworkConfig(frameworkServerConfig);
        String tokenApp;
        String jcrToken = null;
        Timestamp timestamp = new Timestamp(System.currentTimeMillis());
        try {
            User user = userService.getUserByUsernameAndIdOrganization(username, idOrganization);
            if (user == null) {
                throw new UnauthorizedException();
            }

            // Eliminazione utenze attive ma scadute
            List<UserOnline> userOnlineList = userOnlineService.getUsersOnlineByUsernameAndIdOrganization(username, idOrganization);
            for (UserOnline userOnlineToDelete : userOnlineList) {
                if (!verifyToken(userOnlineToDelete.getAppToken(), userOnlineToDelete.getZoonClient(), userOnlineToDelete.getKeySession(), false)) {
                    userOnlineService.deleteUserOnline(userOnlineToDelete);
                }
            }

            jcrToken = this.getJcrTokenUser(user.getUsername(), password);

            // Se esiste un utente online per il client in questione ritorna un eccezione
            UserOnline userOnline = userOnlineService.getUserOnlineByUsernameAndZoonClientAndIdOrganization(username, zoonClient, idOrganization);
            if (userOnline != null) {
                throw new ConflictException();
            }

            // Se l'utente sta provando a loggarsi nel client-admin controllo che abbia i permessi di amministratore
            if (zoonClient.equals((ConstantsParameters.MS_ZOON_ADMIN_CLIENT_NAME))) {
                AuthInfoDTO authInfo = getAuthInfoByJcrToken(jcrToken);
                if (authInfo.getJcrUUIDRoleDefinitionAdmin() == null) {
                    throw new UnauthorizedException(ConstantsResponse.NOT_ADMIN_EXCEPTION.getCode(), null, ConstantsResponse.NOT_ADMIN_EXCEPTION.getMessageMultilingual(), null);
                }
            }

            // Controllo se esistono utenti online con questo username ma per client diversi in modo da recuperare i token già utilizzati
            userOnlineList = userOnlineService.getUsersOnlineByUsernameAndIdOrganization(username, idOrganization);
            if (ObjectUtils.isEmpty(userOnlineList)) {
                TokenContentDTO tokenContentDTO = new TokenContentDTO();
                tokenContentDTO.setJcrToken(jcrToken);
                tokenContentDTO.setRequestCreation(timestamp);
                tokenContentDTO.setIdUser(user.getId());
                tokenContentDTO.setIdOrganization(user.getIdOrganization());
                tokenContentDTO.setUsername(user.getUsername());
                tokenContentDTO.setJcrURL(jcrURL);

                ObjectMapper mapper = new ObjectMapper();
                tokenApp = ProtectionUtils.getToken(mapper.writeValueAsString(tokenContentDTO));

                if (tokenApp == null) {
                    throw new TechnicalException();
                }
            } else {
                logoutJcrUserByToken(jcrToken);
                jcrToken = null;
                tokenApp = userOnlineList.get(0).getAppToken();
                jcrToken = userOnlineList.get(0).getJcrToken();
            }

            UserOnlineDTO userOnlineDTO = new UserOnlineDTO();
            userOnlineDTO.setIdUser(user.getId());
            userOnlineDTO.setZoonClient(zoonClient);
            userOnlineDTO.setKeySession(keySession);
            userOnlineDTO.setAccessTime(LocalDateTime.ofInstant(timestamp.toInstant(), ZoneId.systemDefault()));
            userOnlineDTO.setJcrToken(jcrToken);
            userOnlineDTO.setAppToken(tokenApp);

            userOnlineService.createUserOnline(userOnlineDTO);

            return tokenApp;
        } catch (Exception ex) {
            if (jcrToken != null) {
                logoutJcrUserByToken(jcrToken);
            }
            throw ex;
        }
    }

    @Override
    public Boolean userLogoutByCredentials(UserAuthDTO userAuthClientDTO, String zoonClient) {
        if (userAuthClientDTO.getUsername() == null || userAuthClientDTO.getPassword() == null) {
            throw new UnauthorizedException();
        }
        return userLogout(userAuthClientDTO.getUsername(), userAuthClientDTO.getPassword(), zoonClient, RequestContext.getContext().getFrameworkServerConfig().getIdOrganization());
    }

    @Override
    public Boolean userLogoutByToken(String token, String zoonClient) {
        TokenContentDTO tokenContentDTO = ProtectionUtils.decodeToken(token);
        if (tokenContentDTO == null) {
            throw new TechnicalException();
        }
        return userLogout(tokenContentDTO.getUsername(), null, zoonClient, tokenContentDTO.getIdOrganization());
    }

    private Boolean userLogout(String username, String password, String zoonClient, Long idOrganization) {
        UserOnline userOnline = userOnlineService.getUserOnlineByUsernameAndZoonClientAndIdOrganization(username, zoonClient, idOrganization);
        if (userOnline == null) {
            throw new BadRequestException();
        }
        TokenContentDTO tokenContentDTO = ProtectionUtils.decodeToken(userOnline.getAppToken());
        if (tokenContentDTO == null) {
            throw new BadRequestException();
        }
        if (password != null && !checkCredentials(username, password)) {
            throw new UnauthorizedException();
        }
        boolean response = userOnlineService.deleteUserOnline(userOnline);

        List<UserOnline> userOnlineList = userOnlineService.getUsersOnlineByUsernameAndIdOrganization(username, idOrganization);
        if (ObjectUtils.isEmpty(userOnlineList)) {
            this.logoutJcrUserByToken(tokenContentDTO.getJcrToken());
        }
        return response;
    }

    @Override
    public String userPasswordRecoveryRequest(String emailAddress, String language) {
        FrameworkServerConfigDTO frameworkServerConfig = RequestContext.getContext().getFrameworkServerConfig();
        User user = userService.getUserByEmailAndIdOrganization(emailAddress, frameworkServerConfig.getIdOrganization());
        TokenContentResetPasswordDTO tokenContentResetPasswordDTO = new TokenContentResetPasswordDTO();
        tokenContentResetPasswordDTO.setIdUser(user.getId());
        tokenContentResetPasswordDTO.setUsername(user.getUsername());
        tokenContentResetPasswordDTO.setRequestCreation(new Timestamp(System.currentTimeMillis()));
        tokenContentResetPasswordDTO.setJcrURL(Utils.getJcrURLFromFrameworkConfig(frameworkServerConfig));
        tokenContentResetPasswordDTO.setEmailAddress(emailAddress);
        tokenContentResetPasswordDTO.setLanguage(language);
        tokenContentResetPasswordDTO.setIdOrganization(user.getIdOrganization());

        String tokenPasswordRecovery;
        try {
            ObjectMapper mapper = new ObjectMapper();
            tokenPasswordRecovery = ProtectionUtils.getToken(mapper.writeValueAsString(tokenContentResetPasswordDTO));
        } catch (Exception ex) {
            throw new TechnicalException(null, ex, null, null);
        }
        return tokenPasswordRecovery;
    }

    @Override
    public LinkedHashMap<String, String> userPasswordRecovery(String tokenRecovery) {
        TokenContentResetPasswordDTO tokenContentResetPasswordDTO = ProtectionUtils.decodeTokenPasswordRecovery(tokenRecovery);

        LinkedHashMap<String, Object> responseJcr = restTemplate.postForObject(ConstantsUrl.Framework.RESET_PASSWORD, tokenContentResetPasswordDTO.getUsername(), new HttpHeaders(), LinkedHashMap.class);
        if (responseJcr != null && (Boolean) responseJcr.getOrDefault("succeeded", Boolean.FALSE)) {
            String password = (String) responseJcr.get("content");
            LinkedHashMap<String, String> response = new LinkedHashMap<>();
            response.put("username", tokenContentResetPasswordDTO.getUsername());
            response.put("password", password);
            response.put("emailAddress", tokenContentResetPasswordDTO.getEmailAddress());
            response.put("language", tokenContentResetPasswordDTO.getLanguage());
            response.put("idOrganization", tokenContentResetPasswordDTO.getIdOrganization().toString());
            return response;
        } else {
            throw new TechnicalException();
        }
    }

    @Override
    public Boolean userPasswordChange(UserChangePasswordDTO userChangePasswordDTO) {
        if (isLocalAuth()) {
            // Identità dall'header propagato dal servizio autenticato (x-username),
            // MAI dal payload del browser: impedisce di cambiare la password di un altro utente.
            String username = currentUsernameFromRequest();
            if (ObjectUtils.isEmpty(username)) {
                throw new UnauthorizedException();
            }
            return localPasswordChange(username, userChangePasswordDTO.getPasswordOld(), userChangePasswordDTO.getPasswordNew());
        }
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("oldPassword", userChangePasswordDTO.getPasswordOld());
        queryParams.put("newPassword", userChangePasswordDTO.getPasswordNew());
        return restTemplate.putForObject(ConstantsUrl.Framework.CHANGE_PASSWORD, null, new HttpHeaders(), null, queryParams, Boolean.class);
    }

    @Override
    public Boolean userPasswordExpired(UserChangePasswordDTO userChangePasswordDTO) {
        if (isLocalAuth()) {
            return localPasswordChange(userChangePasswordDTO.getUsername(),
                    userChangePasswordDTO.getPasswordOld(), userChangePasswordDTO.getPasswordNew());
        }
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("username", userChangePasswordDTO.getUsername());
        queryParams.put("oldPassword", userChangePasswordDTO.getPasswordOld());
        queryParams.put("newPassword", userChangePasswordDTO.getPasswordNew());
        return restTemplate.putForObject(ConstantsUrl.Framework.CHANGE_PASSWORD_EXPIRED, null, new HttpHeaders(), null, queryParams, Boolean.class);
    }

    @Override
    public Object getPasswordRegexInfo() {
        if (isLocalAuth()) {
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("regex", LOCAL_PASSWORD_REGEX);
            info.put("it", "La password deve contenere almeno 8 caratteri, una lettera maiuscola, una minuscola, un numero e un carattere speciale.");
            info.put("en", "The password must contain at least 8 characters, one uppercase letter, one lowercase letter, one number and one special character.");
            return info;
        }
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_REGEX_PASSWORD, new HttpHeaders(), Object.class);
    }

    @Override
    public Boolean verifyToken(String token, String zoonClient, String keySession, Boolean countFlag) {
        TokenContentDTO tokenContentDTO = ProtectionUtils.decodeToken(token);
        if (tokenContentDTO != null) {
            UserOnline userOnline = userOnlineService.getUserOnlineByAppTokenEqualsAndZoonClientEqualsAndKeySessionEquals(token, zoonClient, keySession);
            if (userOnline == null) {
                throw new ExpiredSessionException();
            }
            if (verifyJcrToken(tokenContentDTO.getJcrToken())) {
                LocalDateTime accessTime = userOnline.getAccessTime();
                LocalDateTime currentTime = LocalDateTime.now();
                long minutesElapsed = ChronoUnit.MINUTES.between(accessTime, currentTime);
                if (minutesElapsed < 30) {
                    if (Boolean.TRUE.equals(countFlag)) {
                        userOnline.setAccessTime(currentTime);
                        userOnlineService.save(userOnline);
                    }
                    return Boolean.TRUE;

                } else {
                    userLogout(tokenContentDTO.getUsername(), null, zoonClient, tokenContentDTO.getIdOrganization());
                }
            } else {
                try {
                    userOnlineService.deleteUserOnline(userOnline);
                } catch (Exception ignored) {
                }
                return Boolean.FALSE;
            }
        } else {
            throw new BadRequestException();
        }
        return Boolean.FALSE;
    }

    private Boolean verifyJcrToken(String jcrToken) {
        Boolean response;
        try {
            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.set(Constants.HEADER_TOKEN.getValue(), jcrToken);
            response = restTemplate.getForObject(ConstantsUrl.Framework.VERIFY_JCR_TOKEN, requestHeaders, Boolean.class);
        } catch (Exception ex) {
            response = Boolean.FALSE;
        }
        return response;
    }

    @Override
    public Boolean setCurrentlyUsedProfile(String jcrUUID) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.putForObject(ConstantsUrl.Framework.SET_CURRENT_PROFILE, null, new HttpHeaders(), null, queryParams, Boolean.class);
    }

    @Override
    public String getJcrTokenUser(String username, String password) {
        String jcrToken = null;
        // Login per ottenere il TOKEN con il profilo corrente in zoonFramework

        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        map.put("userName", username);
        map.put("password", password);
        map.put("workspace", "default");
        LinkedHashMap<String, String> tokenResponse = (LinkedHashMap<String, String>) restTemplate.postForObject(ConstantsUrl.Framework.LOGIN, map, new HttpHeaders(), LinkedHashMap.class);
        if (tokenResponse != null) {
            jcrToken = tokenResponse.get(Constants.TOKEN.getValue());
        }
        if (jcrToken == null) {
            throw new TechnicalException();
        }
        return jcrToken;
    }

    @Override
    public void logoutJcrUserByToken(String jcrToken) {
        try {
            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.set(Constants.HEADER_TOKEN.getValue(), jcrToken);
            restTemplate.getForObject(ConstantsUrl.Framework.LOGOUT, requestHeaders, Void.class);
        } catch (Exception ex) {
            log.warn("Something in the jcr logout went wrong");
        }
    }

    private Boolean checkCredentials(String username, String password) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("username", username);
        queryParams.put("password", password);
        return restTemplate.getForObject(ConstantsUrl.Framework.CHECK_CREDENTIALS, new HttpHeaders(), null, queryParams, Boolean.class);
    }

    @Override
    public InfoDTO getInfo() {
        return restTemplate.getForObject(ZoonEngineConstantsUrl.ZoonEngineEndpoint.GET_AUTH_INFO, new HttpHeaders(), InfoDTO.class);
    }

    @Override
    public AuthInfoDTO getAuthInfoByToken(String token) {
        TokenContentDTO tokenContentDTO = ProtectionUtils.decodeToken(token);
        return getAuthInfoByJcrToken(tokenContentDTO.getJcrToken());
    }

    private AuthInfoDTO getAuthInfoByJcrToken(String jcrToken) {
        Long idOrganization = RequestContext.getContext().getFrameworkServerConfig().getIdOrganization();
        HttpHeaders headers = new HttpHeaders();
        headers.set(Constants.HEADER_TOKEN.getValue(), jcrToken);
        AuthInfoDTO authInfoDTO = restTemplate.getForObject(ConstantsUrl.Framework.GET_AUTH_INFO2, headers, AuthInfoDTO.class);
        authInfoDTO.setIdUser(userService.getByJcrUUIDAndIdOrganization(authInfoDTO.getJcrUUIDUser(), idOrganization).getId());
        authInfoDTO.setIdProfile(userProfileService.getByJcrUUIDAndIdOrganization(authInfoDTO.getJcrUUIDProfile(), idOrganization).getId());
        authInfoDTO.setIdRole(roleService.getByJcrUUIDAndIdOrganization(authInfoDTO.getJcrUUIDRole(), idOrganization).getId());
        authInfoDTO.setIdRoleDefinition(roleDefinitionService.getByJcrUUIDAndIdOrganization(authInfoDTO.getJcrUUIDRoleDefinition(), idOrganization).getId());
        authInfoDTO.setIdGroup(groupService.getByJcrUUIDAndIdOrganization(authInfoDTO.getJcrUUIDGroup(), idOrganization).getId());
        if (authInfoDTO.getJcrUUIDRoleDefinitionAdmin() != null) {
            authInfoDTO.setIdRoleDefinitionAdmin(roleDefinitionAdminService.getByJcrUUIDAndIdOrganization(authInfoDTO.getJcrUUIDRoleDefinitionAdmin(), idOrganization).getId());
        }
        return authInfoDTO;

    }
}
