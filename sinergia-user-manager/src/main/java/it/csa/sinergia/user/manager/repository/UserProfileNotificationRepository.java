package it.csa.sinergia.user.manager.repository;

import it.csa.sinergia.user.manager.model.User;
import it.csa.sinergia.user.manager.model.UserProfileNotification;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_USER_PROFILE_NOTIFICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface UserProfileNotificationRepository extends BaseAbstractRepository<UserProfileNotification, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idUserProfile {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<UserProfileNotification> findAllByTenantIdAndRecipientProfileId(String tenantId, String recipientProfileId);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param user {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return List
     */
    List<UserProfileNotification> getAllByUserNotificationSenderEquals(User user);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param itemJcrUUID {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<UserProfileNotification> getAllByItemJcrUUIDEquals(String itemJcrUUID);

}
