package it.csa.sinergia.client_doc.services;

import it.csa.sinergia.client_doc.utils.*;
import it.csa.sinergia.utils.exceptions.TechnicalException;
import it.csa.sinergia.utils.model.FileDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
        return nonFolderEntities(restTemplate.getForObject(
                ConstantsUrl.Core.GET_ENTITIES, new HttpHeaders(), Object.class));
    }

    // Core remains authoritative for publication, menu visibility and permissions.
    // Documentale adds its own restriction without changing the original Client.
    static List<?> nonFolderEntities(Object catalog) {
        if (!(catalog instanceof List<?>)) {
            throw new IllegalStateException("Expected an authorized entity catalog");
        }
        return ((List<?>) catalog).stream().filter(entity -> {
            if (!(entity instanceof Map<?, ?>)) {
                throw new IllegalStateException("Invalid entity catalog entry");
            }
            Object folder = ((Map<?, ?>) entity).get("sinergiaFolder");
            if (folder != null && !(folder instanceof Boolean)) {
                throw new IllegalStateException("Invalid entity folder flag");
            }
            return !Boolean.TRUE.equals(folder);
        }).collect(Collectors.toList());
    }

    @Override
    public Object getSearchableEntities() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_SEARCHABLE_ENTITIES, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getReferenceSearchEntities() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_REFERENCE_SEARCH_ENTITIES, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getAllUserProfileActive() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_PROFILE_LIST, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getUserProfileCurrentlyUsed() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_PROFILE_CURRENTLY_USED, new HttpHeaders(), Object.class);
    }

    @Override
    public Object setUserProfileCurrentlyUsed(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        restTemplate.putForObject(ConstantsUrl.Core.SET_PROFILE_CURRENTLY_USED, null, requestHeaders, Object.class);
        return this.getUserProfileCurrentlyUsed();
    }

    @Override
    public Object getAllPagedUserProfileHistoriesByUserProfile(String limit, String offset, String orderBy, String type) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.LIMIT, limit);
        requestHeaders.set(ConstantsParameters.OFFSET, offset);
        requestHeaders.set(ConstantsParameters.ORDER_BY, orderBy);
        requestHeaders.set(ConstantsParameters.TYPE, type);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_USER_PROFILE_HISTORY_PAGED, requestHeaders, Object.class);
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
    public Boolean saveUnreadUserProfileNotification(String idUserProfileNotification) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ID_USER_PROFILE_NOTIFICATION, idUserProfileNotification);
        return restTemplate.putForObject(ConstantsUrl.Core.UNREAD_NOTIFICATION, null, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean saveReadAllUserProfileNotification() {
        return restTemplate.putForObject(ConstantsUrl.Core.READ_ALL_NOTIFICATION, null, new HttpHeaders(), Boolean.class);
    }

    @Override
    public Integer getCountAllNotificationsUnreadByUserProfile() {
        return restTemplate.getForObject(ConstantsUrl.Core.COUNT_UNREAD_NOTIFICATION, new HttpHeaders(), Integer.class);
    }

    @Override
    public Object getUserProfileToDoChart() {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.Core.GET_CHART_TODOLIST, requestHeaders, Object.class);
    }

    @Override
    public Object getUserProfileToDoOthersChart() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_CHART_TODOLIST_OTHERS, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getUserProfileEntitiesConfig(String entityTypes) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPES, entityTypes);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ENTITIES_CONFIG, requestHeaders, Object.class);
    }

    @Override
    public Object configUserSetEntityTableVisibleColumns(String entityType, Object entityPropertyVisibleConfigList) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        return restTemplate.postForObject(ConstantsUrl.Core.PUT_CONFIG_VISIBLE_COLUMN, entityPropertyVisibleConfigList, requestHeaders, Boolean.class);
    }

    @Override
    public Object findPagedItemsByFilters(String collectionName, Object search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.POST_QUERY, search, requestHeaders, Object.class);
    }

    @Override
    public Object runActionOnItems(String actionName, List<String> jcrUUIDList, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ACTION_NAME, actionName);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_ITEM_MULTI_ACTION, jcrUUIDList, requestHeaders, Object.class);
    }

    @Override
    public Object saveAvatar(MultipartFile file) {
        FileDTO fileDTO = Utils.fromMultipartToFileDTO(file);
        fileDTO.setFileContent(Utils.resizeAvatar(fileDTO.getFileContent(), fileDTO.getExtension()));
        if (restTemplate.putForObject(ConstantsUrl.Core.UPDATE_USER_AVATAR, fileDTO, new HttpHeaders(), Boolean.class)) {
            return this.getUserProfileCurrentlyUsed();
        } else {
            throw new TechnicalException();
        }
    }

    @Override
    public Object updateApp(String code, Object objectDTO) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.CODE, code);
        return restTemplate.putForObject(ConstantsUrl.Core.UPDATE_APP, objectDTO, requestHeaders, Object.class);
    }

    @Override
    public Object updateLastOpenApp(String code) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.CODE, code);
        return restTemplate.putForObject(ConstantsUrl.Core.UPDATE_APP_LAST_OPEN, null, requestHeaders, Object.class);
    }

    @Override
    public Object getAllUserProfileTags() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ALL_TAGS, new HttpHeaders(), Object.class);
    }

    @Override
    public Boolean saveUserProfileTag(String tag, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.TAG, tag);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.POST_TAG, null, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean deleteUserProfileTag(String tagId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.TAG_JCRUUID, tagId);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_TAG, requestHeaders, Boolean.class);
    }

}
