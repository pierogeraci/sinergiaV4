package it.hndigee.zoon.user.manager.repository;

import it.hndigee.zoon.user.manager.model.Role;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ROLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface RoleRepository extends BaseAbstractRepository<Role, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Role
     */
    Role getRoleByJcrUUIDEqualsAndIdOrganizationEquals(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param syncSession    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<Role> getAllByIdOrganizationEqualsAndSyncSessionNot(Long idOrganization, String syncSession);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<Role> getAllByIdOrganizationEquals(Long idOrganization);

}
