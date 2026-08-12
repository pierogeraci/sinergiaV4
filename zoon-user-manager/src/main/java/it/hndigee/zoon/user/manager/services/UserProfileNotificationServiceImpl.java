package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.model.UserProfile;
import it.hndigee.zoon.user.manager.model.UserProfileNotification;
import it.hndigee.zoon.user.manager.model.dto.ItemNotificationUpdateDTO;
import it.hndigee.zoon.user.manager.model.dto.UserProfileNotificationDTO;
import it.hndigee.zoon.user.manager.repository.UserProfileNotificationRepository;
import it.hndigee.zoon.user.manager.repository.UserProfileRepository;
import it.hndigee.zoon.user.manager.repository.UserRepository;
import it.hndigee.zoon.user.manager.utils.Constants;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.Utils;
import it.hndigee.zoon.zoon_utils.exceptions.PreconditionFailedException;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_USER_PROFILE_NOTIFICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class UserProfileNotificationServiceImpl implements UserProfileNotificationService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository            {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param userRepository        {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param userProfileRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public UserProfileNotificationServiceImpl(UserProfileNotificationRepository repository, UserRepository userRepository, UserProfileRepository userProfileRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
    }
    
    private final UserProfileNotificationRepository repository;
    
    private final UserRepository userRepository;
    
    private final UserProfileRepository userProfileRepository;

    @Override
    public UserProfileNotification saveUserProfileNotification(UserProfileNotificationDTO objectDTO) {
        Long idOrganization = RequestContext.getContext().getFrameworkServerConfig().getIdOrganization();
        UserProfileNotification objectBean;
        // Controllo che esista il Utente che ha inviato la Notifica ed il Profilo Utente che riceve la notifica
        User userObject = userRepository.getUserByJcrUUIDEqualsAndIdOrganizationEquals(objectDTO.getUserJcrUUIDNotificationSender(), idOrganization);
        UserProfile userProfileObject = userProfileRepository.getUserProfileByJcrUUIDEqualsAndIdOrganizationEquals(objectDTO.getUserProfileJcrUUID(), idOrganization);
        if (userObject != null && userProfileObject != null) {
            objectBean = repository.save(this.setBeanFromDTO(objectDTO, userProfileObject.getId(), userObject.getId()));
        } else {
            throw new PreconditionFailedException();
        }
        return objectBean;
    }

    @Override
    public Boolean saveUserProfileNotificationRead(UserProfileNotification objectBean) {
        objectBean.setRead(Constants.IS_ACTIVE.getValue());
        repository.save(objectBean);
        return Boolean.TRUE;
    }

    @Override
    public Boolean saveUserProfileNotificationUnread(UserProfileNotification objectBean) {
        objectBean.setRead(Constants.NOT_ACTIVE.getValue());
        repository.save(objectBean);
        return Boolean.TRUE;
    }

    @Override
    @Transactional
    public Boolean saveAllNotificationByUserProfileRead() {
        List<UserProfileNotification> userProfileNotificationList = repository.getAllByIdUserProfileEquals(RequestContext.getContext().getAuthInfo().getIdProfile());
        for (UserProfileNotification userProfileNotification : userProfileNotificationList) {
            this.saveUserProfileNotificationRead(userProfileNotification);
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean updateNotificationsItemData(ItemNotificationUpdateDTO objectDTO) {
        List<UserProfileNotification> itemsNotifications = repository.getAllByItemJcrUUIDEquals(objectDTO.getItemJcrUUID());
        for (UserProfileNotification objectBean : itemsNotifications) {
            repository.save(this.setBeanFromItemDTO(objectBean, objectDTO));
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteNotificationsByJcrUUID(String itemJcrUUID) {
        List<UserProfileNotification> userProfileNotificationList = repository.getAllByItemJcrUUIDEquals(itemJcrUUID);
        for (UserProfileNotification userProfileNotification : userProfileNotificationList) {
            delete(userProfileNotification);
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteUserProfile(UserProfile userProfile) {
        List<UserProfileNotification> userProfileNotificationList = repository.getAllByIdUserProfileEquals(userProfile.getId());
        return deleteAll(userProfileNotificationList);
    }

    @Override
    public Boolean deleteUser(User user) {
        List<UserProfileNotification> userProfileNotificationList = repository.getAllByUserNotificationSenderEquals(user);
        return deleteAll(userProfileNotificationList);
    }

    private Boolean deleteAll(List<UserProfileNotification> userProfileNotificationList) {
        Boolean response = Boolean.TRUE;
        for (UserProfileNotification userProfileNotification : userProfileNotificationList) {
            response = response && delete(userProfileNotification);
        }
        return response;
    }

    private Boolean delete(UserProfileNotification userProfileNotification) {
        repository.delete(userProfileNotification);
        return Boolean.TRUE;
    }

    private UserProfileNotification setBeanFromDTO(UserProfileNotificationDTO objectDTO, Long idUserProfile, Long idUserNotificationSender) {
        UserProfileNotification objectBean = new UserProfileNotification();
        objectBean.setCreationDate(LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault()));
        objectBean.setEntityJcrName(objectDTO.getEntityJcrName());
        objectBean.setEntityColor(objectDTO.getEntityColor());
        objectBean.setEntityLabelMultilingual(objectDTO.getEntityLabelMultilingual() != null ? Utils.getMultilingualText(objectDTO.getEntityLabelMultilingual()) : null);
        objectBean.setIdUserProfile(idUserProfile);
        objectBean.setItemTitle(objectDTO.getItemTitle());
        objectBean.setItemJcrUUID(objectDTO.getItemJcrUUID());
        objectBean.setIdUserNotificationSender(idUserNotificationSender);
        objectBean.setMessage(objectDTO.getMessage());
        objectBean.setRead(Constants.NOT_ACTIVE.getValue());
        return objectBean;
    }

    private UserProfileNotification setBeanFromItemDTO(UserProfileNotification objectBean, ItemNotificationUpdateDTO objectDTO) {
        objectBean.setItemTitle(objectDTO.getItemTitle());
        return objectBean;
    }

}
