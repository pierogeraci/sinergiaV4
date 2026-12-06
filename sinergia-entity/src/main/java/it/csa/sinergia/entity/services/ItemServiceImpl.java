package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsMultilingual;
import it.csa.sinergia.entity.utils.ConstantsParameters;
import it.csa.sinergia.entity.utils.ConstantsUrl;
import it.csa.sinergia.entity.utils.RestTemplateB2B;
import it.csa.sinergia.utils.utils.Multilingual;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@SuppressWarnings("unchecked")
@Slf4j
@Service
public class ItemServiceImpl implements ItemService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param mylog        {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     * @param queryService {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public ItemServiceImpl(LogService mylog, RestTemplateB2B restTemplate, QueryService queryService) {
        this.mylog = mylog;
        this.restTemplate = restTemplate;
        this.queryService = queryService;
    }

    private final LogService mylog;

    private final RestTemplateB2B restTemplate;

    private final QueryService queryService;

    @Override
    public Object getEntityActions(String entityType) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("entityType", entityType);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_LIST_ENTITY_ACTION, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object executeEntityAction(String entityType, String actionName, Object parameters) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("entityType", entityType);
        queryParams.put("actionName", actionName);
        return restTemplate.postForObject(ConstantsUrl.Framework.EXECUTE_ENTITY_ACTION, parameters, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getItemById(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("collectionName", collectionName);
        Object item = restTemplate.getForObject(ConstantsUrl.Framework.GET_ITEM_BY_JCRUUID.replace("{itemId}", itemId), new HttpHeaders(), null, queryParams, Object.class);
        LinkedHashMap<String, Object> itemForLog;
        try {
            itemForLog = queryService.getItemByIdForLog(itemId, collectionName);
        } catch (Exception e) {
            log.debug("getItemByIdForLog non disponibile per {}: {}", itemId, e.getMessage());
            itemForLog = null;
        }
        if (itemForLog == null) {
            itemForLog = buildFallbackItemForLog(itemId, collectionName);
        }
        // Il titolo mostrato nella Storia deve essere quello dell'item appena letto: quando il
        // recupero dei dati per il log fallisce (o l'item è stato scritto senza titolo persistito)
        // la rappresentazione effettiva dell'item è comunque disponibile qui.
        applyTitleFromItem(itemForLog, item);
        try {
            mylog.saveLogUser(ConstantsMultilingual.MSG_LOG_GET_ITEM_DETAILS, ConstantsMultilingual.MSG_LOG_GET_ITEM_DETAILS, itemForLog);
        } catch (Exception e) {
            log.warn("saveLogUser fallito per item {}: {}", itemId, e.getMessage());
        }
        return item;
    }

    @Override
    public Object getNewItemByEntityType(String entityType, String containerId, String jcrUUIDOrigin, String textOrigin, String parentId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("containerId", containerId);
        queryParams.put("jcrUUIDOrigin", jcrUUIDOrigin);
        queryParams.put("textOrigin", textOrigin);
        queryParams.put("parentId", parentId);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_NEW_ITEM.replace("{entityType}", entityType), new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object searchPagedItems(String collectionName, Object query) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("collectionName", collectionName);
        return restTemplate.postForObject(ConstantsUrl.Framework.POST_QUERY, query, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyRoots(String entityName, int pageNumber, int pageSize) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_HIERARCHY_ROOTS.replace("{entityName}", entityName), new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyChildren(String parentId, int pageNumber, int pageSize) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_HIERARCHY_CHILDREN.replace("{parentId}", parentId), new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchySubtree(String nodeId, int pageNumber, int pageSize) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_HIERARCHY_SUBTREE.replace("{nodeId}", nodeId), new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyBreadcrumb(String itemId) {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_HIERARCHY_BREADCRUMB.replace("{itemId}", itemId), new HttpHeaders(), null, Collections.emptyMap(), Object.class);
    }

    @Override
    public Object linkHierarchyItem(String itemId, String folderId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("folderId", folderId);
        return restTemplate.postForObject(ConstantsUrl.Framework.HIERARCHY_ITEM_LINKS.replace("{itemId}", itemId), null, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object unlinkHierarchyItem(String itemId, String folderId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("folderId", folderId);
        return restTemplate.deleteForObject(ConstantsUrl.Framework.HIERARCHY_ITEM_LINKS.replace("{itemId}", itemId), new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyLinkedFolders(String itemId) {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_HIERARCHY_LINKED_FOLDERS.replace("{itemId}", itemId), new HttpHeaders(), null, Collections.emptyMap(), Object.class);
    }

    @Override
    public Object moveHierarchyItem(String itemId, String newParentId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("collectionName", collectionName);
        if (newParentId != null && !newParentId.isBlank()) {
            queryParams.put("newParentId", newParentId);
        }
        return restTemplate.postForObject(ConstantsUrl.Framework.MOVE_HIERARCHY_ITEM.replace("{itemId}", itemId), null, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyCreationOptions(String parentId) {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_HIERARCHY_CREATION_OPTIONS.replace("{parentId}", parentId), new HttpHeaders(), null, Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyContentTypes(String parentId) {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_HIERARCHY_CONTENT_TYPES.replace("{parentId}", parentId), new HttpHeaders(), null, Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyChildCounts(List<String> parentIds) {
        return restTemplate.postForObject(ConstantsUrl.Framework.GET_HIERARCHY_CHILD_COUNTS, parentIds, new HttpHeaders(), null, Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyChildrenPage(String parentId, int pageNumber, int pageSize) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_HIERARCHY_CHILDREN_PAGE.replace("{parentId}", parentId), new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyRootsPages(List<String> entityNames, int pageNumber, int pageSize) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.postForObject(ConstantsUrl.Framework.GET_HIERARCHY_ROOTS_PAGES, entityNames, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getItemVersions(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ASSET_VERSION, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public byte[] getWorkflowImage(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.setContentType(MediaType.IMAGE_PNG);
        requestHeaders.setAccept(Collections.singletonList(MediaType.IMAGE_PNG));
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("collectionName", collectionName);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_WORKFLOW_IMAGE.replace("{itemId}", itemId), requestHeaders, null, queryParams, byte[].class);
    }

    @Override
    public Object searchItemsWeakreference(String entityType, String propertyName, String search, String searchId, Object filters) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("searchKey", searchId);
        queryParams.put("entityType", entityType);
        queryParams.put("propertyName", propertyName);
        queryParams.put("charactersToSearch", search);
        return restTemplate.postForObject(ConstantsUrl.Framework.SEARCH_WEAKREFERENCE, filters, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getPropertiesAvailableValues(String entityType, String propertyNameList, String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("propertyNameList", propertyNameList);
        queryParams.put("entityType", entityType);
        queryParams.put("collectionName", collectionName);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_AVAILABLE_VALUES, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object download(String itemId, String version) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("entityId", itemId);
        queryParams.put("version", version);

        return restTemplate.getForObject(ConstantsUrl.Framework.DOWNLOAD, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object downloadMultiFile(String itemIdList) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("entityId", itemIdList);

        return restTemplate.getForObject(ConstantsUrl.Framework.DOWNLOAD_MULTI, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object relatedItems(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_RELATED_ITEMS, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Boolean addFavorite(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.postForObject(ConstantsUrl.Framework.ITEM_ADD_FAVORITE, null, new HttpHeaders(), null, queryParams, Boolean.class);
    }

    @Override
    public Boolean removeFavorite(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Framework.ITEM_REMOVE_FAVORITE, new HttpHeaders(), null, queryParams, Boolean.class);
    }

    @Override
    public List<Object> getCollaborators(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_COLLABORATOR, new HttpHeaders(), null, queryParams, List.class);
    }

    @Override
    public List<Object> getShareableProfiles(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_COLLABORATOR_PROFILES, new HttpHeaders(), null, queryParams, List.class);
    }

    @Override
    public LinkedHashMap<String, Object> addCollaborator(String itemId, String profileJcrUUID, String permission, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("profileId", profileJcrUUID);
        queryParams.put("permission", permission);
        queryParams.put("collectionName", collectionName);
        LinkedHashMap<String, Object> response = (LinkedHashMap<String, Object>) restTemplate.postForObject(ConstantsUrl.Framework.POST_COLLABORATOR, null, new HttpHeaders(), null, queryParams, Object.class);
        if (response == null) {
            response = new LinkedHashMap<>();
        }
        LinkedHashMap<String, Object> itemForLog;
        try {
            itemForLog = queryService.getItemByIdForLog(itemId, collectionName);
        } catch (Exception e) {
            log.debug("getItemByIdForLog non disponibile per {}: {}", itemId, e.getMessage());
            itemForLog = buildFallbackItemForLog(itemId, collectionName);
        }
        try {
            LinkedHashMap<String, Object> profileToShare = (LinkedHashMap<String, Object>) response.get("data");
            Multilingual descriptionMultilingual = ConstantsMultilingual.MSG_LOG_ADD_COLLABORATOR.build(new Multilingual(profileToShare));
            mylog.saveLogUser(descriptionMultilingual, descriptionMultilingual, itemForLog);
        } catch (Exception ex) {
            log.error("error logging add collaborator", ex);
        }
        response.put("item", itemForLog);
        return response;
    }

    @Override
    public Boolean removeCollaborator(String itemId, String structuredId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("structureJcrUUID", structuredId);
        queryParams.put("collectionName", collectionName);
        LinkedHashMap<String, Object> response = (LinkedHashMap<String, Object>) restTemplate.deleteForObject(ConstantsUrl.Framework.DELETE_COLLABORATOR, new HttpHeaders(), null, queryParams, Object.class);
        if (response == null) {
            response = new LinkedHashMap<>();
        }
        LinkedHashMap<String, Object> itemForLog2;
        try {
            itemForLog2 = queryService.getItemByIdForLog(itemId, collectionName);
        } catch (Exception e) {
            log.debug("getItemByIdForLog non disponibile per {}: {}", itemId, e.getMessage());
            itemForLog2 = buildFallbackItemForLog(itemId, collectionName);
        }
        try {
            LinkedHashMap<String, Object> profileToShare = (LinkedHashMap<String, Object>) response.get("data");
            Multilingual descriptionMultilingual = ConstantsMultilingual.MSG_LOG_REMOVE_COLLABORATOR.build(new Multilingual(profileToShare));
            mylog.saveLogUser(descriptionMultilingual, descriptionMultilingual, itemForLog2);
        } catch (Exception ex) {
            log.error("error logging remove collaborator", ex);
        }
        return (Boolean) response.get("response");
    }

    /**
     * Costruisce una mappa minimale per il log quando getItemByIdForLog non è disponibile.
     *
     * <p>Il titolo resta non valorizzato: viene riempito da {@link #applyTitleFromItem} con quello
     * dell'item effettivamente letto, che è l'unica fonte disponibile su questo percorso.</p>
     */
    private LinkedHashMap<String, Object> buildFallbackItemForLog(String itemId, String collectionName) {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        map.put(ConstantsParameters.ITEM_ID, itemId);
        map.put(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME, collectionName);
        map.put(ConstantsParameters.PROPERTY_TITLE, null);
        map.put(ConstantsParameters.PROPERTY_STATE, new LinkedHashMap<>());
        return map;
    }

    /**
     * Valorizza il titolo dei dati di log con quello dell'item restituito al client, quando i dati
     * di log non ne portano uno.
     *
     * <p>Il titolo mostrato nella Storia deve essere lo stesso che l'utente ha davanti: prendere
     * quello dell'item letto evita che un recupero secondario mancato lasci la voce senza titolo.
     * Se nemmeno l'item ha un titolo, il valore resta nullo: non va sostituito da un ripiego
     * inventato.</p>
     */
    private void applyTitleFromItem(LinkedHashMap<String, Object> itemForLog, Object item) {
        if (itemForLog == null) {
            return;
        }
        Object currentTitle = itemForLog.get(ConstantsParameters.PROPERTY_TITLE);
        if (currentTitle instanceof String && !((String) currentTitle).trim().isEmpty()) {
            return;
        }
        String titleFromItem = extractTitle(item);
        if (titleFromItem != null) {
            itemForLog.put(ConstantsParameters.PROPERTY_TITLE, titleFromItem);
        }
    }

    /**
     * Legge {@code data.title} dalla rappresentazione dell'item restituita dal framework.
     *
     * @return il titolo, oppure {@code null} se la risposta non ne contiene uno valorizzato.
     */
    private String extractTitle(Object item) {
        if (!(item instanceof Map)) {
            return null;
        }
        Object data = ((Map<?, ?>) item).get(ConstantsParameters.PROPERTY_DATA);
        if (!(data instanceof Map)) {
            return null;
        }
        Object title = ((Map<?, ?>) data).get(ConstantsParameters.PROPERTY_TITLE);
        return (title instanceof String && !((String) title).trim().isEmpty()) ? (String) title : null;
    }

}
