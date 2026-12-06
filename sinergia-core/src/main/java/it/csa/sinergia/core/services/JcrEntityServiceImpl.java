package it.csa.sinergia.core.services;

import it.csa.sinergia.core.model.dto.UserProfileNotificationDTO;
import it.csa.sinergia.core.utils.*;
import it.csa.sinergia.utils.exceptions.BadRequestException;
import it.csa.sinergia.utils.exceptions.NotFoundException;
import it.csa.sinergia.utils.model.AuthInfoDTO;
import it.csa.sinergia.utils.model.FileDTO;
import it.csa.sinergia.utils.utils.Multilingual;
import it.csa.sinergia.utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;

/**
 * {@value ConstantsDoc#CLASS_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class JcrEntityServiceImpl implements JcrEntityService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate  {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     * @param userService   {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param emailService  {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param configService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public JcrEntityServiceImpl(RestTemplateB2B restTemplate, UserService userService, EmailService emailService, ConfigService configService) {
        this.restTemplate = restTemplate;
        this.userService = userService;
        this.emailService = emailService;
        this.configService = configService;
    }

    private final RestTemplateB2B restTemplate;

    private final UserService userService;

    private final EmailService emailService;

    private final ConfigService configService;

    @Override
    public Object getEntityActions(String entityType) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_LIST_ENTITY_ACTION, requestHeaders, Object.class);
    }

    @Override
    public Object executeEntityActions(String entityType, String actionName, Object parameters) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.ACTION_NAME, actionName);
        return restTemplate.postForObject(ConstantsUrl.Entity.EXECUTE_ENTITY_ACTION, parameters, requestHeaders, Object.class);
    }

    @Override
    public Object getAllUserProfileTags() {
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_TAG_ALL, new HttpHeaders(), Object.class);
    }

    @Override
    public Boolean saveUserProfileTag(String tag, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.TAG, tag);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        restTemplate.postForObject(ConstantsUrl.Entity.POST_TAG, null, requestHeaders, Object.class);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteUserProfileTag(String tagId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.TAG_JCRUUID, tagId);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.DELETE_TAG, requestHeaders, Boolean.class);
    }

    @Override
    public Object getWidgetsConfig() {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ORDER_BY, "id");
        requestHeaders.set(ConstantsParameters.TYPE, ConstantsParameters.SEARCH_TYPE_ASC);
        requestHeaders.set(ConstantsParameters.SEARCH, "idOwner==" + RequestContext.getContext().getFrameworkServerConfig().getIdOrganization() + ";(sinergiaType==".concat(ConstantsParameters.ZOON_TYPE_WIDGET_ENTITY).concat(",sinergiaType==").concat(ConstantsParameters.ZOON_TYPE_SYSTEM_ENTITY).concat(")"));
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_ENTITY_SEARCH, requestHeaders, Object.class);
    }

    @Override
    public Object getUserProfileEntitiesConfig(String entityTypes) {
        List<Object> entitiesConfig = new ArrayList<>();

        for (String entityName : entityTypes.split(",")) {
            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityName);

            // Recupero delle personanizzazioni sulla visibilità delle colonne per Entity
            Object propertyVisibleList = restTemplate.getForObject(ConstantsUrl.UserManager.GET_ENTITY_VISIBLE_COLUMN, requestHeaders, Object.class);
            requestHeaders = new HttpHeaders();
            requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityName);
            var entity = restTemplate.putForObject(ConstantsUrl.Entity.GET_PUT_ENTITIES_CONFIG, propertyVisibleList, requestHeaders, Object.class);
            if (entity != null) {
                if (!(entity instanceof Map)) {
                    throw new IllegalStateException("Invalid entity configuration for " + entityName);
                }
                Map<String, Object> enrichedConfig = new LinkedHashMap<>();
                ((Map<?, ?>) entity).forEach((key, value) -> enrichedConfig.put(String.valueOf(key), value));
                HttpHeaders assetHeaders = new HttpHeaders();
                assetHeaders.set("entityName", entityName);
                Boolean hasAssetContent = restTemplate.getForObject(
                        ConstantsUrl.Engine.HAS_EMBEDDED_ZOONDOC_CONTENT, assetHeaders, Boolean.class);
                if (hasAssetContent == null) {
                    throw new IllegalStateException("Missing asset-content classification for " + entityName);
                }
                enrichedConfig.put("hasEmbeddedSinergiaDocContent", hasAssetContent);
                entitiesConfig.add(enrichedConfig);
            } else {
                throw new NotFoundException();
            }
        }
        return entitiesConfig;
    }

    @Override
    public Object findPagedItemsByFilters(String collectionName, Object search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Entity.POST_QUERY, search, requestHeaders, Object.class);
    }

    @Override
    public Object getHierarchyRoots(String entityName, int pageNumber, int pageSize) {
        HttpHeaders requestHeaders = new HttpHeaders();
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_HIERARCHY_ROOTS.replace("{entityName}", entityName), requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyChildren(String parentId, int pageNumber, int pageSize) {
        HttpHeaders requestHeaders = new HttpHeaders();
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_HIERARCHY_CHILDREN.replace("{parentId}", parentId), requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchySubtree(String nodeId, int pageNumber, int pageSize) {
        HttpHeaders requestHeaders = new HttpHeaders();
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_HIERARCHY_SUBTREE.replace("{nodeId}", nodeId), requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyBreadcrumb(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_HIERARCHY_BREADCRUMB.replace("{itemId}", itemId), requestHeaders, null, Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyCreationOptions(String parentId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_HIERARCHY_CREATION_OPTIONS.replace("{parentId}", parentId), requestHeaders, null, Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyContentTypes(String parentId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_HIERARCHY_CONTENT_TYPES.replace("{parentId}", parentId), requestHeaders, null, Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyChildCounts(java.util.List<String> parentIds) {
        return restTemplate.postForObject(ConstantsUrl.Entity.GET_HIERARCHY_CHILD_COUNTS, parentIds, new HttpHeaders(), null, Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyChildrenPage(String parentId, int pageNumber, int pageSize) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_HIERARCHY_CHILDREN_PAGE.replace("{parentId}", parentId), new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyRootsPages(java.util.List<String> entityNames, int pageNumber, int pageSize) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.postForObject(ConstantsUrl.Entity.GET_HIERARCHY_ROOTS_PAGES, entityNames, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object linkHierarchyItem(String itemId, String folderId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("folderId", folderId);
        return restTemplate.postForObject(ConstantsUrl.Entity.HIERARCHY_ITEM_LINKS.replace("{itemId}", itemId), null, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object unlinkHierarchyItem(String itemId, String folderId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("folderId", folderId);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.HIERARCHY_ITEM_LINKS.replace("{itemId}", itemId), new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyLinkedFolders(String itemId) {
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_HIERARCHY_LINKED_FOLDERS.replace("{itemId}", itemId), new HttpHeaders(), null, Collections.emptyMap(), Object.class);
    }

    @Override
    public Object moveHierarchyItem(String itemId, String newParentId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        Map<String, Object> queryParams = new LinkedHashMap<>();
        if (newParentId != null && !newParentId.isBlank()) {
            queryParams.put("newParentId", newParentId);
        }
        return restTemplate.postForObject(ConstantsUrl.Entity.MOVE_HIERARCHY_ITEM.replace("{itemId}", itemId), null, requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object getItemsVersions(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_ASSET_VERSIONS, requestHeaders, Object.class);
    }

    @Override
    public Object getUserProfileToDoChart() {
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_CHART_TODO, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getUserProfileToDoOthersChart() {
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_CHART_TODO_OTHERS, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getItemById(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_ITEM_BY_ID, requestHeaders, Object.class);
    }

    @Override
    public Object getNewItemActionsPermissions(String entityType, String containerId, String jcrUUIDOrigin, String textOrigin, String parentId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        if (containerId != null) requestHeaders.set(ConstantsParameters.CONTAINER_JCRUUID, containerId);
        if (jcrUUIDOrigin != null) requestHeaders.set(ConstantsParameters.JCRUUID_ORIGIN, jcrUUIDOrigin);
        if (textOrigin != null) requestHeaders.set(ConstantsParameters.TEXT_ORIGIN, textOrigin);
        if (parentId != null) requestHeaders.set(ConstantsParameters.PARENT_ID, parentId);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_NEW_ITEM, requestHeaders, Object.class);
    }

    @Override
    public Object getWorkflowImageByItemId(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_WORKFLOW_IMAGE, requestHeaders, byte[].class);
    }

    @Override
    public Object findItemsWeakReferenceByFilters(String entityType, Object filters, String searchId, String propertyName, String search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.SEARCH_ID, searchId);
        requestHeaders.set(ConstantsParameters.PROPERTY_NAME, propertyName);
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        return restTemplate.postForObject(ConstantsUrl.Entity.GET_WEAKREFERENCE_SEARCH, filters, requestHeaders, Object.class);
    }

    @Override
    public Object findAvailableValuesByFilters(String entityType, String propertyNameList, String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.PROPERTY_NAME_LIST, propertyNameList);
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_PROPERTIES_AVAILABLE_VALUES, requestHeaders, Object.class);
    }

    @Override
    public Object runActionOnItems(String actionName, List<String> jcrUUIDList, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ACTION_NAME, actionName);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Entity.EXECUTE_ACTION_MULTI, jcrUUIDList, requestHeaders, Object.class);
    }

    @Override
    public Object uploadFile(Object fileDTO) {
        return restTemplate.postForObject(ConstantsUrl.Entity.UPLOAD_TEMPORARY_FILE, fileDTO, new HttpHeaders(), Object.class);
    }

    @Override
    public Object downloadFile(String itemId, String version) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.VERSION, version);

        return restTemplate.getForObject(ConstantsUrl.Entity.DOWNLOAD_ASSET, requestHeaders, Object.class);
    }

    @Override
    public Object downloadMultiFile(String itemJcrUUIDList) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID_LIST, itemJcrUUIDList);

        return restTemplate.getForObject(ConstantsUrl.Entity.DOWNLOAD_ASSET_MULTI, requestHeaders, Object.class);
    }

    @Override
    public Object runItemAction(Object dataItem, String actionName, String containerId, String processId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ACTION_NAME, actionName);
        requestHeaders.set(ConstantsParameters.CONTAINER_JCRUUID, containerId);
        requestHeaders.set(ConstantsParameters.PROCESS_ID, processId);
        return restTemplate.postForObject(ConstantsUrl.Entity.EXECUTE_ACTION, dataItem, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemNotesAttachs(String itemId, Boolean note, Boolean attachment, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE, String.valueOf(note));
        requestHeaders.set(ConstantsParameters.ATTACHMENT, String.valueOf(attachment));
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_ITEMS_NOTES_ATTACHMENTS, requestHeaders, Object.class);
    }

    @Override
    public Boolean createItemNote(String itemId, Object note, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Entity.POST_ITEM_NOTE, note, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean updateItemNote(String itemId, String noteId, Object note, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE_ID, noteId);
        if (collectionName != null) {
            requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        }
        return restTemplate.putForObject(ConstantsUrl.Entity.PUT_ITEM_NOTE, note, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean deleteNoteItem(String itemId, String noteId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE_ID, noteId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.DELETE_ITEM_NOTE, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean saveAttachmentItem(String itemId, String collectionName, FileDTO fileDTO) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Entity.POST_ITEM_ATTACHMENT, fileDTO, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean deleteAttachmentItem(String itemId, String noteId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE_ID, noteId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.DELETE_ITEM_ATTACHMENT, requestHeaders, Boolean.class);
    }

    @Override
    public Object getAllTagsByItemJcrUUID(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_ITEM_TAG_ALL, requestHeaders, Object.class);
    }

    @Override
    public Object createTagItem(String itemId, String tag, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.TAG, tag);
        if (collectionName != null) requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Entity.POST_ITEM_TAG, null, requestHeaders, Object.class);
    }

    @Override
    public Object associateTagItem(String itemId, String tagId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.TAG_JCRUUID, tagId);
        if (collectionName != null) requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Entity.ASSOCIATE_ITEM_TAG, null, requestHeaders, Boolean.class);
    }

    @Override
    public Object removeAssociationTagItem(String itemId, String tagId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.TAG_JCRUUID, tagId);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.REMOVE_ITEM_TAG, requestHeaders, Boolean.class);
    }

    @Override
    public List<Object> getAllItemHistoriesByItemJcrUUID(String itemId, String search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        return (List<Object>) restTemplate.getForObject(ConstantsUrl.LogManager.GET_ITEM_HISTORY.replace("{idDataAssociated}", itemId), requestHeaders, List.class);
    }

    @Override
    public Object deleteAssetItem(String itemId, String assetId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.ITEM_ID, assetId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.DELETE_ITEM_ASSET, requestHeaders, Object.class);
    }

    @Override
    public Object deleteMultiAssetsItem(String itemId, String assetIdList, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID_LIST, assetIdList);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.DELETE_ITEM_ASSET_MULTI, requestHeaders, Object.class);
    }

    @Override
    public Object deleteAssetVersion(String version, String assetId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ASSET_JCRUUID, assetId);
        requestHeaders.set(ConstantsParameters.VERSION, version);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.DELETE_ASSET_VERSION, requestHeaders, Object.class);
    }

    @Override
    public Object restoreAssetVersion(String version, String assetId, String increaseType, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ASSET_JCRUUID, assetId);
        requestHeaders.set(ConstantsParameters.VERSION, version);
        requestHeaders.set(ConstantsParameters.INCREASE_TYPE, increaseType);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Entity.RESTORE_ASSET_VERSION, null, requestHeaders, Object.class);
    }

    @Override
    public Object updateAssetVersion(String assetId, Object file, String increaseType, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ASSET_JCRUUID, assetId);
        requestHeaders.set(ConstantsParameters.INCREASE_TYPE, increaseType);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Entity.UPDATE_ASSET_VERSION, file, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemAssetsByItemId(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_ITEM_ASSETS, requestHeaders, Object.class);
    }

    @Override
    public Object relatedItems(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_RELATED_ITEMS, requestHeaders, Object.class);
    }

    @Override
    public Object addFavorite(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Entity.ITEM_ADD_FAVORITE, null, requestHeaders, Object.class);
    }

    @Override
    public Object removeFavorite(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.ITEM_REMOVE_FAVORITE, requestHeaders, Object.class);
    }

    @Override
    public Object getCollaborators(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_COLLABORATORS, requestHeaders, Object.class);
    }

    @Override
    public Object getShareableProfiles(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_COLLABORATOR_PROFILES, requestHeaders, Object.class);
    }

    @Override
    public Object addCollaborators(String itemId, String profileIdList, String permission, Boolean notify, String text, String collectionName) {
        boolean result = true;

        AuthInfoDTO authInfo = RequestContext.getContext().getAuthInfo();
        String language = configService.getUserConfig().getApplicationLanguage();
        Long idOrganization = RequestContext.getContext().getFrameworkServerConfig().getIdOrganization();

        for (String profileJcrUUID : profileIdList.split(",")) {
            try {
                HttpHeaders requestHeaders = new HttpHeaders();
                requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
                requestHeaders.set(ConstantsParameters.PERMISSION, permission);
                requestHeaders.set(ConstantsParameters.PROFILE_JCRUUID, profileJcrUUID);
                requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
                LinkedHashMap<String, Object> response = (LinkedHashMap<String, Object>) restTemplate.postForObject(ConstantsUrl.Entity.ADD_COLLABORATORS, null, requestHeaders, Object.class);

                result = result && (Boolean) response.get("response");
                LinkedHashMap<String, Object> item = new LinkedHashMap<>();
                if (response.get("response") != null && (Boolean) response.get("response") && response.get("item") != null) {
                    item = (LinkedHashMap<String, Object>) response.get("item");
                    UserProfileNotificationDTO userProfileNotificationDTO = new UserProfileNotificationDTO();
                    userProfileNotificationDTO.setUserJcrUUIDNotificationSender(authInfo.getJcrUUIDUser());
                    userProfileNotificationDTO.setUserProfileJcrUUID(profileJcrUUID);
                    userProfileNotificationDTO.setItemJcrUUID(itemId);
                    userProfileNotificationDTO.setItemTitle((String) item.get("title"));
                    userProfileNotificationDTO.setEntityJcrName((String) item.get("entityJcrName"));
                    userProfileNotificationDTO.setMessage(!StringUtils.isEmpty(text) ? text : language.equals(Multilingual.IT) ? ConstantsMultilingual.MSG_NOTIFY_ADD_COLLABORATOR.getIt() : ConstantsMultilingual.MSG_NOTIFY_ADD_COLLABORATOR.getEn());
                    result = userService.saveUserProfileNotification(userProfileNotificationDTO) && result;
                }

                if (notify) {
                    // TODO invio email
//                    userService.getUserProfileCurrentlyUsed(token, userInfoDTO);
                    // Valorizzo i dati del template
                    Map<String, Object> mailData = new HashMap<>();
                    LinkedHashMap<String, Object> profileToShare = (LinkedHashMap<String, Object>) response.get("data");
                    mailData.put("username", profileToShare.get(language));
                    mailData.put("item", item.get("title"));
                    emailService.sendMailUser(idOrganization, (String) response.get("email"), language, ConstantsParameters.TEMPLATE_COLLABORATE_ITEM_PROFILE, mailData);
                }
            } catch (Exception ex) {
                log.error("error inserting collaborator: " + profileJcrUUID + " and item: " + itemId, ex);
                result = Boolean.FALSE;
            }
        }

        if (!result) {
            throw new BadRequestException(ConstantsResponse.PARTIAL_COLLABORATOR_EXCEPTION.getCode(), null, ConstantsResponse.PARTIAL_COLLABORATOR_EXCEPTION.getMessageMultilingual(), null);
        }

        return Boolean.TRUE;
    }

    @Override
    public Object removeCollaborator(String itemId, String structuredId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.STRUCTURED_JCRUUID, structuredId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.REMOVE_COLLABORATORS, requestHeaders, Object.class);
    }

    @Override
    public Object executeRule(Object ruleDTO) {
        return restTemplate.postForObject(ConstantsUrl.Entity.EXECUTE_RULE, ruleDTO, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getEntitiesCustomDefinition() {
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_ENTITY_CUSTOM, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getEntitiesCustomDefinitionForProfile() {
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_ENTITY_PROFILE_CUSTOM, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getSearchableEntitiesForProfile() {
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_SEARCHABLE_ENTITIES_FOR_PROFILE, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getReferenceSearchEntitiesForProfile() {
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_REFERENCE_SEARCH_ENTITIES_FOR_PROFILE, new HttpHeaders(), Object.class);
    }

    @Override
    public Object setPrincipalAsset(String itemId, String assetId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set("assetId", assetId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Entity.ASSET_PRINCIPAL, null, requestHeaders, Object.class);
    }

    @Override
    public Object lockAsset(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Entity.ASSET_LOCK, null, requestHeaders, Object.class);
    }

    @Override
    public Object unlockAsset(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Entity.ASSET_UNLOCK, null, requestHeaders, Object.class);
    }

}
