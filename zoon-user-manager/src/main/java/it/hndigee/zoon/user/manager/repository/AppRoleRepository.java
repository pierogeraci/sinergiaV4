package it.hndigee.zoon.user.manager.repository;

import it.hndigee.zoon.user.manager.model.AppRole;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_APP_ROLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */

public interface AppRoleRepository extends BaseAbstractRepository<AppRole, Long> {

    /**
     * {@value ConstantsDoc#DOC_GET_APP}
     *
     * @param idApp {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<AppRole> getAllByIdAppEquals(Long idApp);

    /**
     * {@value ConstantsDoc#DOC_GET_APP}
     *
     * @param idRoleDefinition {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<AppRole> getAllByIdRoleEquals(Long idRoleDefinition);

    /**
     * {@value ConstantsDoc#DOC_GET_APP}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    @Query("SELECT ar FROM AppRole ar WHERE ar.idRole IN (SELECT role.id FROM Role role WHERE role.jcrUUID = ?1 AND role.idOrganization = ?2)")
    List<AppRole> getAllByJcrUUIDRoleEqualsAndIdOrganizationEquals(String jcrUUID, Long idOrganization);

}
