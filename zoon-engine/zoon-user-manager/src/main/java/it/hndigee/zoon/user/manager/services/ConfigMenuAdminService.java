package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.ConfigMenuAdmin;
import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.model.dto.ConfigMenuAdminDTO;
import it.hndigee.zoon.user.manager.model.dto.ConfigMenuAdminResponseDTO;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_CONFIG_MENU_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface ConfigMenuAdminService {


    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ConfigMenuAdmin
     */
    ConfigMenuAdmin saveConfigMenuAdmin(ConfigMenuAdmin objectBean, ConfigMenuAdminDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @return List
     */
    List<ConfigMenuAdminResponseDTO> getMenuByUserInfo();

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean deleteConfigMenuAdmin(ConfigMenuAdmin objectBean);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @return Boolean
     */
    List<Long> getAllIdMenuEnabledByIdRoleDefinitionAdmin(String roleDefinitionAdminJcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @return Boolean
     */
    boolean updateMenuEnabledByIdRoleDefinition(String roleDefinitionAdminJcrUUID, Long idOrganization, List<Long> idMenuList);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @return Boolean
     */
    List<Long> getAllIdMenuEnabledByIdRoleDefinitionAdmin(Long idRoleDefinitionAdmin);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @return Boolean
     */
    boolean updateMenuEnabledByIdRoleDefinition(Long idRoleDefinitionAdmin, List<Long> idMenuList);

    /**
     * {@value ConstantsDoc#METHOD_PIN_MENU}
     *
     * @param idMenu   {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean pinMenu(Long idMenu);

    /**
     * {@value ConstantsDoc#METHOD_UNPIN_MENU}
     *
     * @param idMenu   {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean unpinMenu(Long idMenu);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param user {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean deleteUser(User user);

}
