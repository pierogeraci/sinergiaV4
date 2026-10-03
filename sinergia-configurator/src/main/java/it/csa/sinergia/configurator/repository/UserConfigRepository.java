package it.csa.sinergia.configurator.repository;

import it.csa.sinergia.configurator.model.UserConfig;
import it.csa.sinergia.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_USER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserConfigRepository extends BaseAbstractRepository<UserConfig, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_ALL}
     *
     * @param idUser {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    UserConfig getUserConfigByIdUserEquals(Long idUser);

}
