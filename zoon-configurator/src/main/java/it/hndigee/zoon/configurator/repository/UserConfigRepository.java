package it.hndigee.zoon.configurator.repository;

import it.hndigee.zoon.configurator.model.UserConfig;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;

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
