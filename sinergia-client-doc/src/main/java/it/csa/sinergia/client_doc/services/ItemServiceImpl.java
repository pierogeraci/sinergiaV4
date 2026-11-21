package it.csa.sinergia.client_doc.services;

import it.csa.sinergia.client_doc.utils.*;
import it.csa.sinergia.utils.model.FileDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@value ConstantsDoc#CLASS_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class ItemServiceImpl implements ItemService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public ItemServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public Object getEntityActions(String entityType) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_LIST_ENTITY_ACTION, requestHeaders, Object.class);
    }

    @Override
    public Object executeEntityActions(String entityType, String actionName, Object parameters) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.ACTION_NAME, actionName);
        return restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_ENTITY_ACTION, parameters, requestHeaders, Object.class);
    }

    @Override
    public Object getItemById(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ITEM_BY_ID, requestHeaders, Object.class);
    }

    @Override
    public Object getHierarchyRoots(String entityName, int pageNumber, int pageSize) {
        HttpHeaders requestHeaders = new HttpHeaders();
        java.util.Map<String, Object> queryParams = new java.util.LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_ROOTS.replace("{entityName}", entityName), requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyRootsAll(int pageNumber, int pageSize) {
        // Il core resta l'autorità su pubblicazione, visibilità nel Client e permessi: qui si
        // legge il suo catalogo senza il filtro "no cartelle" applicato alle liste del Documentale.
        List<String> folderEntities = folderEntityNames(restTemplate.getForObject(
                ConstantsUrl.Core.GET_ENTITIES, new HttpHeaders(), Object.class));
        List<Object> perEntity = new ArrayList<>();
        for (String entityName : folderEntities) {
            // Un errore su una entità interrompe tutto: un elenco parziale sembrerebbe completo.
            perEntity.add(getHierarchyRoots(entityName, pageNumber, pageSize));
        }
        return mergeRoots(perEntity);
    }

    /** Nomi delle entità cartella del catalogo, nell'ordine ricevuto. Forma inattesa = errore. */
    static List<String> folderEntityNames(Object catalog) {
        if (!(catalog instanceof List<?>)) {
            throw new IllegalStateException("Expected an authorized entity catalog");
        }
        List<String> names = new ArrayList<>();
        for (Object entity : (List<?>) catalog) {
            if (!(entity instanceof Map<?, ?>)) {
                throw new IllegalStateException("Invalid entity catalog entry");
            }
            Map<?, ?> entry = (Map<?, ?>) entity;
            Object folder = entry.get("sinergiaFolder");
            if (folder != null && !(folder instanceof Boolean)) {
                throw new IllegalStateException("Invalid entity folder flag");
            }
            if (!Boolean.TRUE.equals(folder)) {
                continue;
            }
            Object key = entry.get("key");
            if (!(key instanceof String) || ((String) key).isBlank()) {
                throw new IllegalStateException("Folder entity without a key");
            }
            if (!names.contains(key)) {
                names.add((String) key);
            }
        }
        return names;
    }

    /** Unisce le radici delle singole entità, solo cartelle, senza duplicati per id. */
    static List<Object> mergeRoots(List<Object> perEntity) {
        Map<String, Object> merged = new LinkedHashMap<>();
        for (Object roots : perEntity) {
            if (!(roots instanceof List<?>)) {
                throw new IllegalStateException("Invalid hierarchy roots response");
            }
            for (Object node : (List<?>) roots) {
                if (!(node instanceof Map<?, ?>)) {
                    throw new IllegalStateException("Invalid hierarchy node");
                }
                Map<?, ?> entry = (Map<?, ?>) node;
                Object id = entry.get("id");
                if (!(id instanceof String) || ((String) id).isBlank()) {
                    throw new IllegalStateException("Hierarchy node without an id");
                }
                if (Boolean.TRUE.equals(entry.get("sinergiaFolder"))) {
                    merged.putIfAbsent((String) id, node);
                }
            }
        }
        return new ArrayList<>(merged.values());
    }

    @Override
    public Object getHierarchyChildren(String parentId, int pageNumber, int pageSize) {
        HttpHeaders requestHeaders = new HttpHeaders();
        java.util.Map<String, Object> queryParams = new java.util.LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_CHILDREN.replace("{parentId}", parentId), requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchySubtree(String nodeId, int pageNumber, int pageSize) {
        HttpHeaders requestHeaders = new HttpHeaders();
        java.util.Map<String, Object> queryParams = new java.util.LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_SUBTREE.replace("{nodeId}", nodeId), requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyBreadcrumb(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_BREADCRUMB.replace("{itemId}", itemId), requestHeaders, null, java.util.Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyCreationOptions(String parentId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_CREATION_OPTIONS.replace("{parentId}", parentId), requestHeaders, null, java.util.Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyContentTypes(String parentId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_CONTENT_TYPES.replace("{parentId}", parentId), requestHeaders, null, java.util.Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getNewItemActionsPermissions(String entityType, String containerId, String jcrUUIDOrigin, String textOrigin, String parentId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        if (containerId != null) requestHeaders.set(ConstantsParameters.CONTAINER_JCRUUID, containerId);
        if (jcrUUIDOrigin != null) requestHeaders.set(ConstantsParameters.JCRUUID_ORIGIN, jcrUUIDOrigin);
        if (textOrigin != null) requestHeaders.set(ConstantsParameters.TEXT_ORIGIN, textOrigin);
        if (parentId != null) requestHeaders.set(ConstantsParameters.PARENT_ID, parentId);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_NEW_ITEM.replace("{entityType}", entityType), requestHeaders, Object.class);
    }

    @Override
    public Object getItemsVersions(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, itemId);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ASSET_VERSIONS, requestHeaders, Object.class);
    }

    @Override
    public Object runActionOnItem(String containerId, String actionName, Object dataItem, String processId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.CONTAINER_JCRUUID, containerId);
        requestHeaders.set(ConstantsParameters.ACTION_NAME, actionName);
        requestHeaders.set(ConstantsParameters.PROCESS_ID, processId);
        return restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_ITEM_ACTION, dataItem, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemTags(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ALL_ITEM_TAGS, requestHeaders, Object.class);
    }

    @Override
    public Object associateItemTag(String itemId, String tagId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.TAG_JCRUUID, tagId);
        if (collectionName != null) requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Core.ASSOCIATE_ITEM_TAG, null, requestHeaders, Object.class);
    }

    @Override
    public Object saveItemTag(String itemId, String tag, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.TAG, tag);
        if (collectionName != null) requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.CREATE_ITEM_TAG, null, requestHeaders, Object.class);
    }

    @Override
    public Object deleteItemTag(String itemId, String tagId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.TAG_JCRUUID, tagId);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_TAG, requestHeaders, Object.class);
    }

    @Override
    public Object getItemWorkflowImage(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_WORKFLOW_IMAGE, requestHeaders, byte[].class);
    }

    @Override
    public Object getAllItemHistories(String itemId, String search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        return restTemplate.getForObject(ConstantsUrl.Core.SEARCH_ITEM_HISTORY, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemNotesAttachs(String itemId, Boolean note, Boolean attachment, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE, String.valueOf(note));
        requestHeaders.set(ConstantsParameters.ATTACHMENT, String.valueOf(attachment));
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ITEM_NOTE_AND_ATTACHMENT, requestHeaders, Object.class);
    }

    @Override
    public Boolean createItemNote(String itemId, Object note, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.POST_ITEM_NOTE, note, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean updateItemNote(String itemId, String noteId, Object note, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE_ID, noteId);
        if (collectionName != null) {
            requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        }
        return restTemplate.putForObject(ConstantsUrl.Core.PUT_ITEM_NOTE, note, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean deleteItemNote(String itemId, String noteId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE_ID, noteId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_NOTE, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean saveItemAttach(String itemId, String collectionName, MultipartFile file) {
        if (Utils.validationFileSize(file) && Utils.validationFileType(file)) {
            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
            requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
            FileDTO fileDTO = Utils.fromMultipartToFileDTO(file);
            return restTemplate.postForObject(ConstantsUrl.Core.POST_ATTACHMENT, fileDTO, requestHeaders, Boolean.class);
        }
        return false;
    }


    @Override
    public Boolean deleteItemAttach(String itemId, String noteId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE_ID, noteId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ATTACHMENT, requestHeaders, Boolean.class);
    }

    @Override
    public Object findItemsReferenceByFilters(String entityType, Object filters, String searchId, String propertyName, String search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.SEARCH_ID, searchId);
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        requestHeaders.set(ConstantsParameters.PROPERTY_NAME, propertyName);
        return restTemplate.postForObject(ConstantsUrl.Core.REFERENCE_SEARCH_PAGED, filters, requestHeaders, Object.class);
    }

    @Override
    public Object findAvailableValuesByFilters(String entityType, String propertyNameList, String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.PROPERTY_NAME_LIST, propertyNameList);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_AVAILABLE_VALUES, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemAssets(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ALL_ITEM_ASSET, requestHeaders, Object.class);
    }

    @Override
    public Object uploadFile(MultipartFile file) {
        HttpHeaders requestHeaders = new HttpHeaders();
        FileDTO fileDTO = Utils.fromMultipartToFileDTO(file);
        return restTemplate.postForObject(ConstantsUrl.Core.UPLOAD_TEMPORARY_FILE, fileDTO, requestHeaders, Object.class);
    }

    @Override
    public Object setPrincipalAsset(String itemId, String assetId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.ASSET_ID, assetId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Core.PRINCIPAL_ASSET, null, requestHeaders, Object.class);
    }

    @Override
    public Object lockAsset(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Core.LOCK_ASSET, null, requestHeaders, Object.class);
    }

    @Override
    public Object unlockAsset(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Core.UNlOCK_ASSET, null, requestHeaders, Object.class);
    }

    @Override
    public FileDTO downloadFile(String itemId, String version) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.VERSION, version);

        return restTemplate.getForObject(ConstantsUrl.Core.DOWNLOAD_ASSET, requestHeaders, FileDTO.class);
    }

    @Override
    public FileDTO downloadMultiFile(String itemIdList) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID_LIST, itemIdList);

        return restTemplate.getForObject(ConstantsUrl.Core.DOWNLOAD_MULTI_ASSET, requestHeaders, FileDTO.class);
    }

    @Override
    public Boolean deleteItemAsset(String itemId, String assetId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.ASSET_ID, assetId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_ASSET, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean deleteItemAssetsMulti(String itemId, String assetIdList, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.ASSET_JCRUUID_LIST, assetIdList);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_ASSET_MULTI, requestHeaders, Boolean.class);
    }

    @Override
    public Object deleteItemAssetVersion(String version, String assetId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.VERSION, version);
        requestHeaders.set(ConstantsParameters.ASSET_ID, assetId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.ASSET_DELETE_VERSION, requestHeaders, Object.class);
    }

    @Override
    public Object restoreItemAssetVersion(String version, String assetId, String increaseType, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.VERSION, version);
        requestHeaders.set(ConstantsParameters.ASSET_ID, assetId);
        requestHeaders.set(ConstantsParameters.INCREASE_TYPE, increaseType);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Core.ASSET_RESTORE_VERSION, null, requestHeaders, Object.class);
    }

    @Override
    public Object updateItemAssetVersion(String assetId, String increaseType, MultipartFile file, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ASSET_ID, assetId);
        requestHeaders.set(ConstantsParameters.INCREASE_TYPE, increaseType);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        FileDTO fileDTO = Utils.fromMultipartToFileDTO(file);
        return restTemplate.postForObject(ConstantsUrl.Core.ASSET_UPDATE_VERSION, fileDTO, requestHeaders, Object.class);
    }

    @Override
    public Object relatedItems(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ITEM_RELATED, requestHeaders, Object.class);
    }

    @Override
    public Object addFavorite(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.ITEM_ADD_FAVORITE, null, requestHeaders, Object.class);
    }

    @Override
    public Object removeFavorite(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.ITEM_REMOVE_FAVORITE, requestHeaders, Object.class);
    }

    @Override
    public Object getCollaborators(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_COLLABORATORS, requestHeaders, Object.class);
    }

    @Override
    public Object getShareableProfiles(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_COLLABORATOR_PROFILES, requestHeaders, Object.class);
    }

    @Override
    public Object addCollaborator(String itemId, String profileIdList, String permission, Boolean notify, String text, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.PROFILE_JCRUUID_LIST, profileIdList);
        requestHeaders.set(ConstantsParameters.PERMISSION, permission);
        requestHeaders.set(ConstantsParameters.NOTIFY, String.valueOf(notify));
        requestHeaders.set(ConstantsParameters.TEXT, text);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.ADD_COLLABORATORS, null, requestHeaders, Object.class);
    }

    @Override
    public Object removeCollaborator(String itemId, String structuredId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.STRUCTURED_JCRUUID, structuredId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_COLLABORATORS, requestHeaders, Object.class);
    }

    @Override
    public Object executeRule(Object ruleDTO) {
        return restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_RULE, ruleDTO, new HttpHeaders(), Object.class);
    }

}
