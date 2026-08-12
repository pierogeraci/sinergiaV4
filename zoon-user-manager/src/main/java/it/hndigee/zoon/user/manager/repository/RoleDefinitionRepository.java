package it.hndigee.zoon.user.manager.repository;

import it.hndigee.zoon.user.manager.model.RoleDefinition;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ROLE_DEFINITION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface RoleDefinitionRepository extends BaseAbstractRepository<RoleDefinition, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return RoleDefinition
     */
    RoleDefinition getByJcrUUIDEqualsAndIdOrganizationEquals(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param syncSession    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<RoleDefinition> getAllByIdOrganizationEqualsAndSyncSessionNot(Long idOrganization, String syncSession);
}
