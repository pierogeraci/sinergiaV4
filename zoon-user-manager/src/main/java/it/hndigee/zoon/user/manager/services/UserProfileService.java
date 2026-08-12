package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.UserProfile;
import it.hndigee.zoon.user.manager.model.dto.InfoDTO;
import it.hndigee.zoon.user.manager.model.dto.UpdateUserProfileDTO;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;

import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#CLASS_PROFILE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserProfileService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param updateUserProfileDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return UserProfile
     */
    UserProfile save(Long idOrganization, String syncSession, UpdateUserProfileDTO updateUserProfileDTO);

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
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return UserProfile
     */
    UserProfile getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param infoDTO
     * @return UserProfile
     */
    LinkedHashMap<String, Object> getCurrentlyUsedProfileInfo(InfoDTO infoDTO);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @return Object
     */
    Object getMyProfiles();

    /**
     * {@value ConstantsDoc#METHOD_SYNC_ORGANIZATION_PROFILE}
     *
     * @param tokenAdmin     {@value ConstantsDoc#DOC_USED_JCR_TOKEN}
     * @param idOrganization {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return Boolean
     */
    Boolean sync(String tokenAdmin, Long idOrganization);
}
