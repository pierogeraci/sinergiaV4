package it.csa.sinergia.user.manager.services;

import it.csa.sinergia.user.manager.model.RoleDefinitionAdmin;
import it.csa.sinergia.user.manager.model.dto.InfoRoleDefinitionAdminDTO;
import it.csa.sinergia.user.manager.model.dto.UpdateRoleDefinitionAdminDTO;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_ROLE_DEFINITION_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface RoleDefinitionAdminService {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return UserProfile
     */
    RoleDefinitionAdmin getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return InfoRoleDefinitionAdminDTO
     */
    InfoRoleDefinitionAdminDTO getInfoByJcrUUID(String jcrUUID);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param id    {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return InfoRoleDefinitionAdminDTO
     */
    InfoRoleDefinitionAdminDTO getInfoById(Long id);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param idOrganization               {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @param syncSession                  {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param UpdateRoleDefinitionAdminDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return RoleDefinition
     */
    RoleDefinitionAdmin save(Long idOrganization, String syncSession, UpdateRoleDefinitionAdminDTO UpdateRoleDefinitionAdminDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean delete(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_ORGANIZATION_ROLE_DEFINITION_ADMIN}
     *
     * @param tokenAdmin     {@value ConstantsDoc#DOC_USED_JCR_TOKEN}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean sync(String tokenAdmin, Long idOrganization);

}
