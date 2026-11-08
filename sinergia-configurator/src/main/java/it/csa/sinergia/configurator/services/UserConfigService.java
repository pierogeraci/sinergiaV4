package it.csa.sinergia.configurator.services;

import it.csa.sinergia.configurator.model.UserConfig;
import it.csa.sinergia.configurator.model.dto.UserConfigDTO;
import it.csa.sinergia.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_USER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserConfigService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return UserConfig
     */
    UserConfig saveUserConfig(UserConfig objectBean, UserConfigDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteUserConfig(UserConfig objectBean);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idUser {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return UserConfig
     */
    UserConfig getUserConfigByIdUserEquals(Long idUser);

}
