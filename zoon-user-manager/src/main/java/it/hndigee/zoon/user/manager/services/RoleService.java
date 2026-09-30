package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.Role;
import it.hndigee.zoon.user.manager.model.dto.InfoRoleDTO;
import it.hndigee.zoon.user.manager.model.dto.UpdateRoleDTO;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_ROLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface RoleService {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return User
     */
    Role getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param syncSession    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param updateRoleDTO  {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Role
     */
    Role save(Long idOrganization, String syncSession, UpdateRoleDTO updateRoleDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean delete(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_ORGANIZATION_ROLE}
     *
     * @param tokenAdmin     {@value ConstantsDoc#DOC_USED_JCR_TOKEN}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean sync(String tokenAdmin, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Boolean
     */
    InfoRoleDTO getInfoById(Long id);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param token {@value ConstantsDoc#DOC_USED_TOKEN}
     * @return List
     */
    List<LinkedHashMap<String, Object>> getAvailableRole(String token);

}
