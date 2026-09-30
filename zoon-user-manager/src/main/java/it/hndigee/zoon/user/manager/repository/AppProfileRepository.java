package it.hndigee.zoon.user.manager.repository;

import it.hndigee.zoon.user.manager.model.App;
import it.hndigee.zoon.user.manager.model.AppProfile;
import it.hndigee.zoon.user.manager.model.UserProfile;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_APP_PROFILE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */

public interface AppProfileRepository extends BaseAbstractRepository<AppProfile, Long> {

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param profile {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return AppProfile
     */
    AppProfile findByProfile(UserProfile profile);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param appDefault  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param lastAppOpen {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<AppProfile> findAllByAppDefaultOrLastAppOpen(App appDefault, App lastAppOpen);

}
