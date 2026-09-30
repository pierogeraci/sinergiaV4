package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.model.dto.UserConfigDTO;
import it.hndigee.zoon.core.model.dto.UserProfileNotificationDTO;
import it.hndigee.zoon.core.utils.*;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class UserServiceImpl implements UserService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public UserServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    @SuppressWarnings("unchecked")
    public List<Object> getMyActiveProfiles() {
        return (List<Object>) restTemplate.getForObject(ConstantsUrl.UserManager.GET_PROFILE_LIST, new HttpHeaders(), List.class);
    }

    @Override
    public Object setUserProfileCurrentlyUsed(String itemId) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.SET_PROFILE_CURRENTLY_USED.replace("{itemId}", itemId), null, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getUserProfileCurrentlyUsed() {
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_PROFILE_CURRENTLY_USED, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getAllPagedUserProfileNotificationsByUserProfile(String limit, String offset, String orderBy, String type, UserConfigDTO userConfig) {
        LocalDate dateValidityStart = LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault()).minusMonths(userConfig.getNotificationQuantityValidity()).toLocalDate();
        long limitData = Long.parseLong(limit);
        // Pagina 0 - controllare se limite richiesto è maggiore della quantità massima di dati
        if (offset.equalsIgnoreCase("0") && limitData > userConfig.getNotificationQuantityMax()) {
            // Impostare il limite con la quantità massima di dati
            limit = String.valueOf(userConfig.getNotificationQuantityMax());
        }
        if (!offset.equalsIgnoreCase("0")) {
            Long limitDemand = (Long.parseLong(offset) + 1) * limitData;
            if (limitDemand > userConfig.getNotificationQuantityMax()) {
                limitDemand = Long.parseLong(offset) * Long.parseLong(limit);
                // Impostare il limite con la quantità massima di dati togliendo i dati restituiti in precedenza
                limit = String.valueOf(userConfig.getNotificationQuantityMax() - limitDemand);
            }
        }
        HttpHeaders requestHeaders = this.getHttpHeadersSearch(limit, offset, orderBy, type);
        requestHeaders.set(ConstantsParameters.SEARCH, "creationDate=ge=".concat(dateValidityStart.toString()));
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_NOTIFICATION_PAGED, requestHeaders, Object.class);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public Boolean saveUserProfileNotification(UserProfileNotificationDTO userProfileNotificationDTO) {
        if (userProfileNotificationDTO.getEntityJcrName() != null) {
            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.set(ConstantsParameters.ENTITY_TYPE, userProfileNotificationDTO.getEntityJcrName());
            var dataEntity = restTemplate.getForObject(ConstantsUrl.Entity.GET_ENTITIES_CONFIG, requestHeaders, LinkedHashMap.class);
            if (dataEntity != null) {
                var labelMultilingual = (LinkedHashMap) dataEntity.get("labelMultilingual");
                userProfileNotificationDTO.setEntityLabelMultilingual(Utils.getMultilingualText("{\"it\":\"" + labelMultilingual.get("it") + "\", \"en\":\"" + labelMultilingual.get("en") + "\"}"));
                userProfileNotificationDTO.setEntityColor((String) dataEntity.get("color"));
            } else {
                userProfileNotificationDTO.setEntityLabelMultilingual(Utils.getMultilingualText("label"));
                userProfileNotificationDTO.setEntityColor(ConstantsParameters.ENTITY_COLOR);
            }
        }
        HttpHeaders requestHeaders = new HttpHeaders();
        try {
            restTemplate.postForObject(ConstantsUrl.UserManager.POST_NOTIFICATION, userProfileNotificationDTO, requestHeaders, Object.class);
        } catch (RuntimeException ex) {
            log.error("[Notify] Salvataggio notifica fallito su zoon-user-manager - mittente={} destinatario={} item={}: {}",
                    userProfileNotificationDTO.getUserJcrUUIDNotificationSender(),
                    userProfileNotificationDTO.getUserProfileJcrUUID(),
                    userProfileNotificationDTO.getItemJcrUUID(),
                    ex.getMessage(), ex);
            throw ex;
        }
        log.info("[Notify] Notifica salvata - destinatario={} item={} entita={}",
                userProfileNotificationDTO.getUserProfileJcrUUID(),
                userProfileNotificationDTO.getItemJcrUUID(),
                userProfileNotificationDTO.getEntityJcrName());
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteUserProfileNotification(String idUserProfileNotification) {
        return restTemplate.deleteForObject(ConstantsUrl.UserManager.DELETE_NOTIFICATION.replace("{idUserProfileNotification}", idUserProfileNotification), new HttpHeaders(), Boolean.class);
    }

    @Override
    public Boolean saveUserProfileNotificationRead(String idUserProfileNotification) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.READ_NOTIFICATION.replace("{idUserProfileNotification}", idUserProfileNotification), null, new HttpHeaders(), Boolean.class);
    }

    @Override
    public Boolean saveUserProfileNotificationUnread(String idUserProfileNotification) {
        return restTemplate.putForObject(ConstantsUrl.UserManager.UNREAD_NOTIFICATION.replace("{idUserProfileNotification}", idUserProfileNotification), null, new HttpHeaders(), Boolean.class);
    }

    @Override
    public Boolean saveUserProfileNotificationReadAll() {
        return restTemplate.putForObject(ConstantsUrl.UserManager.READ_ALL_NOTIFICATION, null, new HttpHeaders(), Boolean.class);
    }

    @Override
    public Integer getCountAllNotificationsUnreadByUserProfile(UserConfigDTO userConfig) {
        LocalDate dateValidityStart = LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault()).minusMonths(userConfig.getNotificationQuantityValidity()).toLocalDate();
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.LIMIT, String.valueOf(userConfig.getNotificationQuantityMax()));
        requestHeaders.set(ConstantsParameters.SEARCH, "read==0;creationDate=ge=".concat(dateValidityStart.toString()));
        return restTemplate.getForObject(ConstantsUrl.UserManager.COUNT_UNREAD_NOTIFICATIONS, requestHeaders, Integer.class);
    }

    @Override
    public Boolean saveAvatar(Object fileDTO) {
        restTemplate.putForObject(ConstantsUrl.UserManager.SAVE_AVATAR, fileDTO, new HttpHeaders(), Object.class);
        return Boolean.TRUE;
    }

    @Override
    public Object getAllPagedUserProfileHistoriesByUserProfile(String limit, String offset, String orderBy, String type) {
        HttpHeaders requestHeaders = this.getHttpHeadersSearch(limit, offset, orderBy, type);
        requestHeaders.set(ConstantsParameters.ID_USER_PROFILE, String.valueOf(RequestContext.getContext().getAuthInfo().getIdProfile()));
        return restTemplate.getForObject(ConstantsUrl.LogManager.GET_USER_HISTORY, requestHeaders, Object.class);
    }

    private HttpHeaders getHttpHeadersSearch(String limit, String offset, String orderBy, String type) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.LIMIT, limit);
        requestHeaders.set(ConstantsParameters.OFFSET, offset);
        requestHeaders.set(ConstantsParameters.ORDER_BY, orderBy);
        requestHeaders.set(ConstantsParameters.TYPE, type);
        return requestHeaders;
    }

}
