package it.csa.sinergia.user.manager.repository;

import it.csa.sinergia.user.manager.model.AppEntity;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.util.List;


/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_APP_ENTITY}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */

public interface AppEntityRepository extends BaseAbstractRepository<AppEntity, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idApp {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<AppEntity> getAllByIdAppEquals(Long idApp);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idUserProfile {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<AppEntity> getAllByIdUserProfileEquals(Long idUserProfile);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idApp      {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param entityName {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return AppEntity
     */
    AppEntity getByIdAppEqualsAndAndEntityNameEqualsAndIdUserProfileNull(Long idApp, String entityName);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idApp {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<AppEntity> getAllByIdAppEqualsOrderByOrder(Long idApp);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idApp {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<AppEntity> getAllByIdAppEqualsAndIdUserProfileNullOrderByOrder(Long idApp);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idApp {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<AppEntity> getAllByIdAppEqualsAndIdUserProfileNotNull(Long idApp);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idApp         {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idUserProfile {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<AppEntity> getAllByIdAppEqualsAndIdUserProfile(Long idApp, Long idUserProfile);

}
