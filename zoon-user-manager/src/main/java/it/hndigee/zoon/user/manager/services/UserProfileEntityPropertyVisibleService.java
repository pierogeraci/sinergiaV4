package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.UserProfile;
import it.hndigee.zoon.user.manager.model.dto.PropertyVisibleDTO;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_USER_PROFILE_ENTITY_PROPERTY_VISIBLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserProfileEntityPropertyVisibleService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param objectListDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Boolean
     */
    Boolean createUserProfileEntityPropertiesVisible(String entityType, List<PropertyVisibleDTO> objectListDTO);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param entityType    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<PropertyVisibleDTO> getUserProfileEntityPropertiesVisible(String entityType);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param userProfile {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Boolean
     */
    Boolean deleteUserProfile(UserProfile userProfile);

}
