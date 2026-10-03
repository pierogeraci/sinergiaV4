package it.csa.sinergia.user.manager.repository;

import it.csa.sinergia.user.manager.model.App;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.util.List;


/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_APP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */

public interface AppRepository extends BaseAbstractRepository<App, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param code {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Boolean
     */
    Boolean existsAppsByCodeEquals(String code);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param code {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return App
     */
    App getAppByCode(String code);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idUserCreator    {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idUserLastUpdate {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return App
     */
    List<App> getAllByIdUserCreatorEqualsOrIdUserLastUpdateEquals(Long idUserCreator, Long idUserLastUpdate);

    int countAppByIdOrganization(Long idOrganization);
}
