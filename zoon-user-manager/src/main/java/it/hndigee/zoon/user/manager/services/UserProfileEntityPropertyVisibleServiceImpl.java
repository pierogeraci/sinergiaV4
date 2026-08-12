package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.UserProfile;
import it.hndigee.zoon.user.manager.model.UserProfileEntityPropertyVisible;
import it.hndigee.zoon.user.manager.model.dto.PropertyVisibleDTO;
import it.hndigee.zoon.user.manager.repository.UserProfileEntityPropertyVisibleRepository;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_USER_PROFILE_ENTITY_PROPERTY_VISIBLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class UserProfileEntityPropertyVisibleServiceImpl implements UserProfileEntityPropertyVisibleService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public UserProfileEntityPropertyVisibleServiceImpl(UserProfileEntityPropertyVisibleRepository repository) {
        this.repository = repository;
    }
    
    private final UserProfileEntityPropertyVisibleRepository repository;

    @Override
    public Boolean createUserProfileEntityPropertiesVisible(String entityType, List<PropertyVisibleDTO> objectListDTO) {
        Long idProfile = RequestContext.getContext().getAuthInfo().getIdProfile();
        String syncSession = new Timestamp(new Date().getTime()).toString();
        for (PropertyVisibleDTO objectDTO : objectListDTO) {
            UserProfileEntityPropertyVisible objectBean = repository.getByIdUserProfileEqualsAndEntityNameEqualsAndPropertyNameEqualsAndPropertyRelatedNameEquals(idProfile, entityType, objectDTO.getPropertyName(), objectDTO.getPropertyRelatedName());
            if (objectBean == null) {
                objectBean = new UserProfileEntityPropertyVisible();
                objectBean.setEntityName(entityType);
                objectBean.setIdUserProfile(idProfile);
                objectBean.setPropertyName(objectDTO.getPropertyName());
                objectBean.setPropertyRelatedName(objectDTO.getPropertyRelatedName());
            }
            objectBean.setSyncSession(syncSession);
            repository.save(objectBean);
        }

        List<UserProfileEntityPropertyVisible> userProfileEntityPropertyVisibleList = repository.getAllByIdUserProfileEqualsAndEntityNameEqualsAndSyncSessionNot(idProfile, entityType, syncSession);
        // Per le Entità del Profilo Utente, elimino le colonne NON più visibile (diff. caricamento)
        for (UserProfileEntityPropertyVisible propertyVisible : userProfileEntityPropertyVisibleList) {
            repository.deleteById(propertyVisible.getId());
        }
        return Boolean.TRUE;
    }

    @Override
    public List<PropertyVisibleDTO> getUserProfileEntityPropertiesVisible(String entityType) {
        Long idProfile = RequestContext.getContext().getAuthInfo().getIdProfile();
        List<UserProfileEntityPropertyVisible> userProfileEntityPropertyVisibleList = repository.getAllByIdUserProfileEqualsAndEntityNameEquals(idProfile, entityType);
        List<PropertyVisibleDTO> propertyVisibleDTOList = new ArrayList<>();
        for (UserProfileEntityPropertyVisible userProfileEntityPropertyVisible : userProfileEntityPropertyVisibleList) {
            PropertyVisibleDTO propertyVisibleDTO = new PropertyVisibleDTO();
            propertyVisibleDTO.setPropertyName(userProfileEntityPropertyVisible.getPropertyName());
            propertyVisibleDTO.setPropertyRelatedName(userProfileEntityPropertyVisible.getPropertyRelatedName());
            propertyVisibleDTOList.add(propertyVisibleDTO);
        }
        return propertyVisibleDTOList;
    }

    @Override
    public Boolean deleteUserProfile(UserProfile userProfile) {
        List<UserProfileEntityPropertyVisible> userProfileEntityPropertyVisibleList = repository.getAllByIdUserProfileEquals(userProfile.getId());
        Boolean response = Boolean.TRUE;
        for (UserProfileEntityPropertyVisible userProfileEntityPropertyVisible : userProfileEntityPropertyVisibleList) {
            response = response && delete(userProfileEntityPropertyVisible);
        }
        return response;
    }

    private Boolean delete(UserProfileEntityPropertyVisible userProfileEntityPropertyVisible) {
        repository.delete(userProfileEntityPropertyVisible);
        return Boolean.TRUE;
    }

}
