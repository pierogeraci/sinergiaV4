package it.hndigee.zoon.user.manager.repository;

import it.hndigee.zoon.user.manager.model.ConfigMenuAdmin;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_CONFIG_MENU_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface ConfigMenuAdminRepository extends BaseAbstractRepository<ConfigMenuAdmin, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idMenuRelated {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<ConfigMenuAdmin> getAllByIdMenuRelatedEqualsOrderByOrder(Long idMenuRelated);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idRoleDefinitionAdmin {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    @Query("SELECT cma FROM ConfigMenuAdmin cma WHERE cma.idMenuRelated IS NULL AND (cma.persistent = '1' OR cma.id IN (SELECT rdacm.idConfigMenuAdmin FROM RoleDefinitionAdminConfigMenu rdacm WHERE rdacm.idRoleDefinitionAdmin = ?1)) ORDER BY cma.order")
    List<ConfigMenuAdmin> getAllByIdMenuRelatedNullAndPersistentOrIdRoleDefinitionAdminEqualsOrderByOrder(Long idRoleDefinitionAdmin);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @return List
     */
    List<ConfigMenuAdmin> getAllByIdMenuRelatedNullOrderByOrder();

}
