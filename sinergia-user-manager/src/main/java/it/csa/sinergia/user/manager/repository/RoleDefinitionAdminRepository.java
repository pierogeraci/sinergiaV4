package it.csa.sinergia.user.manager.repository;

import it.csa.sinergia.user.manager.model.RoleDefinitionAdmin;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ROLE_DEFINITION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface RoleDefinitionAdminRepository extends BaseAbstractRepository<RoleDefinitionAdmin, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return RoleDefinitionAdmin
     */
    RoleDefinitionAdmin getByJcrUUIDEqualsAndIdOrganizationEquals(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param syncSession    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<RoleDefinitionAdmin> getAllByIdOrganizationEqualsAndSyncSessionNot(Long idOrganization, String syncSession);
}
