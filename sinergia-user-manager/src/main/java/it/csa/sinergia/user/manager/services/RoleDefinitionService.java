package it.csa.sinergia.user.manager.services;

import it.csa.sinergia.user.manager.model.RoleDefinition;
import it.csa.sinergia.user.manager.model.dto.InfoRoleDefinitionDTO;
import it.csa.sinergia.user.manager.model.dto.UpdateRoleDefinitionDTO;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_ROLE_DEFINITION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface RoleDefinitionService {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return User
     */
    RoleDefinition getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Boolean
     */
    InfoRoleDefinitionDTO getInfoByJcrUUID(String jcrUUID);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param id    {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return Boolean
     */
    InfoRoleDefinitionDTO getInfoById(Long id);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param idOrganization          {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @param syncSession             {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param updateRoleDefinitionDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return RoleDefinition
     */
    RoleDefinition save(Long idOrganization, String syncSession, UpdateRoleDefinitionDTO updateRoleDefinitionDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean delete(String jcrUUID, Long idOrganization);


    /**
     * {@value ConstantsDoc#METHOD_SYNC_ORGANIZATION_ROLE_DEFINITION}
     *
     * @param tokenAdmin     {@value ConstantsDoc#DOC_USED_JCR_TOKEN}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean sync(String tokenAdmin, Long idOrganization);

}
