package it.csa.sinergia.user.manager.services;

import it.csa.sinergia.user.manager.model.App;
import it.csa.sinergia.user.manager.model.Role;
import it.csa.sinergia.user.manager.model.User;
import it.csa.sinergia.user.manager.model.UserProfile;
import it.csa.sinergia.user.manager.model.dto.AppDTO;
import it.csa.sinergia.user.manager.model.dto.AppProfileDTO;
import it.csa.sinergia.user.manager.model.dto.AppUpdateClientDTO;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_APP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface AppService {

    /**
     * {@value ConstantsDoc#DOC_GET_APP}
     *
     * @param id    {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return AppDTO
     */
    AppDTO getAdminApp(Long id);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param token     {@value ConstantsDoc#DOC_FIELD_TOKEN}
     * @param objectDTO {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return AppDTO
     */
    App createAppAdmin(String token, AppDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param token     {@value ConstantsDoc#DOC_FIELD_TOKEN}
     * @param objectDTO {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param idApp     {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return AppDTO
     */
    App updateAppAdmin(String token, AppDTO objectDTO, Long idApp);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param id {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return Boolean
     */
    Boolean deleteApp(Long id);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param appUpdateClientDTO {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param code               {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Object
     */
    Object updateAppClient(AppUpdateClientDTO appUpdateClientDTO, String code);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param code        {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean updateLastOpenedApp(String code);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @return Boolean
     */
    List<AppProfileDTO> getAppsProfile();

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param role {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean deleteRole(Role role);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param userProfile {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean deleteUserProfile(UserProfile userProfile);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param user {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean deleteUser(User user);

    /**
     * {@value ConstantsDoc#METHOD_GET_COUNT_APP}
     *
     * @return Object
     */
    Integer getCountApp();

    /**
     * {@value ConstantsDoc#METHOD_GET_LAST_CREATED}
     *
     * @param maxSize {@value ConstantsDoc#FIELD_MAX_SIZE}
     * @return ResponseEntity
     */
    List<LinkedHashMap<String, Object>> getLastCreatedApp(long maxSize);

    /**
     * {@value ConstantsDoc#METHOD_GET_LAST_MODIFIED}
     *
     * @param maxSize {@value ConstantsDoc#FIELD_MAX_SIZE}
     * @return ResponseEntity
     */
    List<LinkedHashMap<String, Object>> getLastModifiedApp(long maxSize);
}
