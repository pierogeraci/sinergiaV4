package it.csa.sinergia.user.manager.repository;

import it.csa.sinergia.user.manager.model.Group;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_GROUP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface GroupRepository extends BaseAbstractRepository<Group, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Group
     */
    Group getGroupByJcrUUIDEqualsAndIdOrganizationEquals(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param syncSession    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<Group> getAllByIdOrganizationEqualsAndSyncSessionNot(Long idOrganization, String syncSession);

}
