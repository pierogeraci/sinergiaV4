package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.model.dto.UpdateUserDTO;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.model.FileDTO;

/**
 * {@value ConstantsDoc#CLASS_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserService {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return User
     */
    User getUserByPK(Long id);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return User
     */
    User getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param updateUserDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return User
     */
    User save(Long idOrganization, String syncSession, UpdateUserDTO updateUserDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean delete(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param emailAddress   {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return User
     */
    User getUserByEmailAndIdOrganization(String emailAddress, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param username       {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return User
     */
    User getUserByUsernameAndIdOrganization(String username, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param fileDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return User
     */
    User saveAvatar(FileDTO fileDTO);

    /**
     * {@value ConstantsDoc#METHOD_SYNC_ORGANIZATION_USER}
     *
     * @param tokenAdmin     {@value ConstantsDoc#DOC_USED_JCR_TOKEN}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean sync(String tokenAdmin, Long idOrganization);

}
