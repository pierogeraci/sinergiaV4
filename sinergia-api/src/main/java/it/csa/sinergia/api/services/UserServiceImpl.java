package it.csa.sinergia.api.services;

import it.csa.sinergia.api.utils.ConstantsDoc;
import it.csa.sinergia.api.utils.ConstantsParameters;
import it.csa.sinergia.api.utils.ConstantsUrl;
import it.csa.sinergia.api.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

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
    public Object getEntitiesUsersProfiles() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ENTITIES, new HttpHeaders(), Object.class);
    }

    @Override
    public List<Object> getAllUserProfiles() {
        return (List<Object>) restTemplate.getForObject(ConstantsUrl.Core.GET_PROFILE_LIST, new HttpHeaders(), List.class);
    }

    @Override
    public Object getUserProfileCurrentlyUsed() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_PROFILE_CURRENTLY_USED, new HttpHeaders(), Object.class);
    }

    @Override
    public Object setUserProfileCurrentlyUsed(String jcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.JCRUUID, jcrUUID);
        restTemplate.putForObject(ConstantsUrl.Core.SET_PROFILE_CURRENTLY_USED, null, requestHeaders, Object.class);
        return this.getUserProfileCurrentlyUsed();
    }

    @Override
    public Object getUserProfileEntitiesConfig(String entityTypes) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPES, entityTypes);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ENTITIES_CONFIG, requestHeaders, Object.class);
    }

    @Override
    public Object getWidgetsConfigs() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_CONFIG_WIDGET, new HttpHeaders(), Object.class);
    }

    @Override
    public Object findPagedItemsByFilters(String limit, String orderBy, String type, Object search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.LIMIT, limit);
        requestHeaders.set(ConstantsParameters.ORDER_BY, orderBy);
        requestHeaders.set(ConstantsParameters.TYPE, type);
        return restTemplate.postForObject(ConstantsUrl.Core.POST_QUERY, search, requestHeaders, Object.class);
    }

    @Override
    public Object deleteQuery(String searchId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.SEARCH_ID, searchId);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_QUERY, requestHeaders, Object.class);
    }

    @Override
    public Object getPage(String searchId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.SEARCH_ID, searchId);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_QUERY_PAGE, requestHeaders, Object.class);
    }

    @Override
    public Object getCount(String searchId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.SEARCH_ID, searchId);
        return restTemplate.getForObject(ConstantsUrl.Core.COUNT_QUERY, requestHeaders, Object.class);
    }

    @Override
    public Integer getCountAllNotificationsUnreadByUserProfile() {
        return restTemplate.getForObject(ConstantsUrl.Core.COUNT_UNREAD_NOTIFICATION, new HttpHeaders(), Integer.class);
    }

    @Override
    public Object getAllPagedUserProfileNotificationsItemsByUserProfile(String limit, String offset, String orderBy, String type) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.LIMIT, limit);
        requestHeaders.set(ConstantsParameters.OFFSET, offset);
        requestHeaders.set(ConstantsParameters.ORDER_BY, orderBy);
        requestHeaders.set(ConstantsParameters.TYPE, type);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_NOTIFICATION_PAGED, requestHeaders, Object.class);
    }

    @Override
    public Boolean saveReadUserProfileNotification(String idUserProfileNotification) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ID_USER_PROFILE_NOTIFICATION, idUserProfileNotification);
        return restTemplate.putForObject(ConstantsUrl.Core.READ_NOTIFICATION, null, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean saveReadAllUserProfileNotification() {
        return restTemplate.putForObject(ConstantsUrl.Core.READ_ALL_NOTIFICATION, null, new HttpHeaders(), Boolean.class);
    }



}
