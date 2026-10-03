package it.csa.sinergia.user.manager.repository;

import it.csa.sinergia.user.manager.model.UserProfileEntityPropertyVisible;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_USER_PROFILE_ENTITY_PROPERTY_VISIBLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserProfileEntityPropertyVisibleRepository extends BaseAbstractRepository<UserProfileEntityPropertyVisible, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idUserProfile {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<UserProfileEntityPropertyVisible> getAllByIdUserProfileEquals(Long idUserProfile);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idUserProfile {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param entityName    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<UserProfileEntityPropertyVisible> getAllByIdUserProfileEqualsAndEntityNameEquals(Long idUserProfile, String entityName);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idUserProfile {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param entityName    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<UserProfileEntityPropertyVisible> getAllByIdUserProfileEqualsAndEntityNameEqualsAndSyncSessionNot(Long idUserProfile, String entityName, String syncSession);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idUserProfile       {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param entityName          {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param propertyName        {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param propertyRelatedName {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return UserProfileEntityPropertyVisible
     */
    UserProfileEntityPropertyVisible getByIdUserProfileEqualsAndEntityNameEqualsAndPropertyNameEqualsAndPropertyRelatedNameEquals(Long idUserProfile, String entityName, String propertyName, String propertyRelatedName);

}
