package it.csa.sinergia.user.manager.services;

import it.csa.sinergia.user.manager.model.User;
import it.csa.sinergia.user.manager.model.UserProfile;
import it.csa.sinergia.user.manager.model.UserProfileNotification;
import it.csa.sinergia.user.manager.model.dto.ItemNotificationUpdateDTO;
import it.csa.sinergia.user.manager.model.dto.UserProfileNotificationDTO;
import it.csa.sinergia.user.manager.repository.UserProfileNotificationRepository;
import it.csa.sinergia.user.manager.repository.UserProfileRepository;
import it.csa.sinergia.user.manager.repository.UserRepository;
import it.csa.sinergia.user.manager.utils.Constants;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import it.csa.sinergia.user.manager.utils.Utils;
import it.csa.sinergia.utils.exceptions.PreconditionFailedException;
import it.csa.sinergia.utils.utils.RequestContext;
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
    public UserProfileNotificationServiceImpl(UserProfileNotificationRepository repository, UserRepository userRepository, NotificationIdentity identity) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.identity = identity;
    }
    
    private final UserProfileNotificationRepository repository;
    
    private final UserRepository userRepository;
    
    private final NotificationIdentity identity;

    @Override
    public UserProfileNotification saveUserProfileNotification(UserProfileNotificationDTO objectDTO) {
        NotificationIdentity.Scope recipient = identity.recipient(objectDTO.getUserProfileJcrUUID(), objectDTO.getUserJcrUUIDNotificationSender());
        // The SQL sender is optional display enrichment, never an identity prerequisite.
        var config = RequestContext.getContext().getFrameworkServerConfig();
        User userObject = config == null ? null : userRepository.getUserByJcrUUIDEqualsAndIdOrganizationEquals(recipient.getUserId(), config.getIdOrganization());
        UserProfileNotification bean = setBeanFromDTO(objectDTO, recipient.getProfileId(), userObject == null ? null : userObject.getId());
        bean.setTenantId(recipient.getTenantId());
        bean.setSenderEngineUserId(recipient.getUserId());
        return repository.save(bean);
    }

    @Override
    public Boolean saveUserProfileNotificationRead(UserProfileNotification objectBean) {
        assertOwned(objectBean);
        objectBean.setRead(Constants.IS_ACTIVE.getValue());
        repository.save(objectBean);
        return Boolean.TRUE;
    }

    @Override
    public Boolean saveUserProfileNotificationUnread(UserProfileNotification objectBean) {
        assertOwned(objectBean);
        objectBean.setRead(Constants.NOT_ACTIVE.getValue());
        repository.save(objectBean);
        return Boolean.TRUE;
    }

    @Override
    @Transactional
    public Boolean saveAllNotificationByUserProfileRead() {
        NotificationIdentity.Scope scope = identity.current();
        List<UserProfileNotification> userProfileNotificationList = repository.findAllByTenantIdAndRecipientProfileId(scope.getTenantId(), scope.getProfileId());
        for (UserProfileNotification userProfileNotification : userProfileNotificationList) {
            this.saveUserProfileNotificationRead(userProfileNotification);
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean updateNotificationsItemData(ItemNotificationUpdateDTO objectDTO) {
        List<UserProfileNotification> itemsNotifications = ownItemNotifications(objectDTO.getItemJcrUUID());
        for (UserProfileNotification objectBean : itemsNotifications) {
            repository.save(this.setBeanFromItemDTO(objectBean, objectDTO));
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteNotificationsByJcrUUID(String itemJcrUUID) {
        List<UserProfileNotification> userProfileNotificationList = ownItemNotifications(itemJcrUUID);
        for (UserProfileNotification userProfileNotification : userProfileNotificationList) {
            delete(userProfileNotification);
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteUserProfile(UserProfile userProfile) {
        // Historical notifications are not coupled to deletion of legacy SQL profiles.
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteUser(User user) {
        // Keep historical sender identity even if the SQL mirror is removed.
        return Boolean.TRUE;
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

    private UserProfileNotification setBeanFromDTO(UserProfileNotificationDTO objectDTO, String profileId, Long idUserNotificationSender) {
        UserProfileNotification objectBean = new UserProfileNotification();
        objectBean.setCreationDate(LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault()));
        objectBean.setEntityJcrName(objectDTO.getEntityJcrName());
        objectBean.setEntityColor(objectDTO.getEntityColor());
        objectBean.setEntityLabelMultilingual(objectDTO.getEntityLabelMultilingual() != null ? Utils.getMultilingualText(objectDTO.getEntityLabelMultilingual()) : null);
        objectBean.setRecipientProfileId(profileId);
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

    private void assertOwned(UserProfileNotification bean) {
        NotificationIdentity.Scope scope = identity.current();
        if (!scope.getTenantId().equals(bean.getTenantId()) || !scope.getProfileId().equals(bean.getRecipientProfileId()))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND");
    }

    private List<UserProfileNotification> ownItemNotifications(String itemId) {
        NotificationIdentity.Scope scope = identity.current();
        return repository.findAllByTenantIdAndRecipientProfileId(scope.getTenantId(), scope.getProfileId())
                .stream().filter(n -> java.util.Objects.equals(itemId, n.getItemJcrUUID())).collect(java.util.stream.Collectors.toList());
    }

}
