package it.hndigee.zoon.user.manager.repository;

import it.hndigee.zoon.user.manager.model.RoleDefinitionAdminConfigMenu;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ROLE_DEFINITION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface RoleDefinitionAdminConfigMenuRepository extends BaseAbstractRepository<RoleDefinitionAdminConfigMenu, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idRoleDefinitionAdmin {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<RoleDefinitionAdminConfigMenu> getAllByIdRoleDefinitionAdminEquals(Long idRoleDefinitionAdmin);
}
