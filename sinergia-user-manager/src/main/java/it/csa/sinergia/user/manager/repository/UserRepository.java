package it.csa.sinergia.user.manager.repository;

import it.csa.sinergia.user.manager.model.User;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserRepository extends BaseAbstractRepository<User, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return User
     */
    User getUserByJcrUUIDEqualsAndIdOrganizationEquals(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param username       {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return User
     */
    User getUserByUsernameEqualsAndIdOrganizationEquals(String username, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param emailAddress {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return User
     */
    List<User> getAllByEmailAddressEqualsAndIdOrganizationEquals(String emailAddress, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param syncSession    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<User> getAllByIdOrganizationEqualsAndSyncSessionNot(Long idOrganization, String syncSession);

}
