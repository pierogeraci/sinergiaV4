package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.Group;
import it.hndigee.zoon.user.manager.model.dto.UpdateGroupDTO;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_GROUP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface GroupService {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return User
     */
    Group getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param syncSession    {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @param updateGroupDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Group
     */
    Group save(Long idOrganization, String syncSession, UpdateGroupDTO updateGroupDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean delete(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_ORGANIZATION_GROUP}
     *
     * @param tokenAdmin     {@value ConstantsDoc#DOC_USED_JCR_TOKEN}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean sync(String tokenAdmin, Long idOrganization);

}
