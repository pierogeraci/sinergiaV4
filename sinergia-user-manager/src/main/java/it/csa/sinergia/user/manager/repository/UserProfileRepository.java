package it.csa.sinergia.user.manager.repository;

import it.csa.sinergia.user.manager.model.UserProfile;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_USER_PROFILE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserProfileRepository extends BaseAbstractRepository<UserProfile, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return UserProfile
     */
    UserProfile getUserProfileByJcrUUIDEqualsAndIdOrganizationEquals(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param syncSession    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<UserProfile> getAllByIdOrganizationEqualsAndSyncSessionNot(Long idOrganization, String syncSession);

}
