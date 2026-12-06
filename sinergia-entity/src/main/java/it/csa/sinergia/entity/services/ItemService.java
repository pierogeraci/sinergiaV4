package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface ItemService {

    /**
     * {@value ConstantsDoc#DOC_GET_LIST_ENTITY_ACTIONS}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @return Object
     */
    Object getEntityActions(String entityType);

    /**
     * {@value ConstantsDoc#DOC_METHOD_EXECUTE_ENTITY_ACTIONS}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param actionName {@value ConstantsDoc#DOC_USED_ACTION_NAME}
     * @param parameters {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Object
     */
    Object executeEntityAction(String entityType, String actionName, Object parameters);

    /**
     * {@value ConstantsDoc#DOC_GET_ITEM_BY_JCR_UUID}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return ItemDTO
     */
    Object getItemById(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_GET_NEW_ITEM_BY_ENTITY_TYPE}
     *
     * @param entityType    {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param containerId   {@value ConstantsDoc#DOC_USED_CONTAINER_ID}
     * @param jcrUUIDOrigin {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param textOrigin    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ItemDTO
     */
    Object getNewItemByEntityType(String entityType, String containerId, String jcrUUIDOrigin, String textOrigin, String parentId);

    /**
     * {@value ConstantsDoc#DOC_SEARCH_ITEMS}
     *
     * @param collectionName
     * @param query          {@value ConstantsDoc#DOC_USED_RSQL}
     * @return Object
     */
    Object searchPagedItems(String collectionName, Object query);

    /**
     * Figli diretti di un item nella gerarchia a cartelle (Fase 3).
     *
     * @param parentId   id dell'item padre
     * @param pageNumber pagina richiesta
     * @param pageSize   dimensione pagina
     * @return Object lista di item figli
     */
    Object getHierarchyRoots(String entityName, int pageNumber, int pageSize);

    Object getHierarchyChildren(String parentId, int pageNumber, int pageSize);

    /**
     * Intero sottoalbero radicato in un item della gerarchia a cartelle (Fase 3).
     *
     * @param nodeId     id del nodo radice del sottoalbero
     * @param pageNumber pagina richiesta
     * @param pageSize   dimensione pagina
     * @return Object lista di item del sottoalbero
     */
    Object getHierarchySubtree(String nodeId, int pageNumber, int pageSize);

    /**
     * Percorso dalla radice all'item (breadcrumb), con i titoli risolti in ordine (Fase 3).
     *
     * @param itemId id dell'item di cui risolvere il breadcrumb
     * @return Object lista ordinata delle voci del breadcrumb
     */
    Object getHierarchyBreadcrumb(String itemId);

    /**
     * Sposta un item nella gerarchia a cartelle sotto un nuovo padre (o alla radice se assente).
     *
     * @param itemId       id dell'item da spostare
     * @param newParentId  id del nuovo padre, null/assente per spostare alla radice
     * @param collectionName nome della collection dell'item
     * @return Object l'item spostato
     */
    Object moveHierarchyItem(String itemId, String newParentId, String collectionName);

    /** Collega un item non cartella a un'altra cartella, senza cambiare il padre principale. */
    Object linkHierarchyItem(String itemId, String folderId);

    /** Rimuove il collegamento fra un item e una cartella. */
    Object unlinkHierarchyItem(String itemId, String folderId);

    /** Altre cartelle, visibili al profilo, in cui l'item è presente oltre a quella principale. */
    Object getHierarchyLinkedFolders(String itemId);

    /**
     * Tipi di entità che l'utente corrente può creare come figli diretti di un item nella
     * gerarchia a cartelle (contenuti byReference ammessi e effettivamente addable).
     *
     * @param parentId id dell'item padre
     * @return Object lista delle opzioni di creazione ammesse
     */
    Object getHierarchyCreationOptions(String parentId);

    Object getHierarchyContentTypes(String parentId);

    Object getHierarchyChildCounts(java.util.List<String> parentIds);

    /** Pagina di figli diretti con indicazione esplicita di altre pagine ({@code nodes}, {@code hasMore}). */
    Object getHierarchyChildrenPage(String parentId, int pageNumber, int pageSize);

    /** Una pagina di radici per ogni entità cartella richiesta, con indicazione di altre pagine. */
    Object getHierarchyRootsPages(java.util.List<String> entityNames, int pageNumber, int pageSize);

    /**
     * {@value ConstantsDoc#DOC_GET_ITEMS_VERSIONS}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return Object
     */
    Object getItemVersions(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_GET_WORKFLOW_IMAGE}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return byte[]
     */
    byte[] getWorkflowImage(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_GET_SEARCH_ITEMS_WEAKREFERENCE}
     *
     * @param entityType   {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param propertyName {@value ConstantsDoc#DOC_USED_PROPERTY_NAME}
     * @param characters   {@value ConstantsDoc#DOC_USED_CHARACTERS_TO_SEARCH}
     * @param searchId     {@value ConstantsDoc#DOC_USED_SEARCH_KEY}
     * @param filters      {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Object
     */
    Object searchItemsWeakreference(String entityType, String propertyName, String characters, String searchId, Object filters);

    /**
     * {@value ConstantsDoc#DOC_GET_VALUES_COMBOBOX}
     *
     * @param entityType       {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param propertyNameList {@value ConstantsDoc#DOC_USED_PROPERTY_NAME}
     * @param itemId           {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return List
     */
    Object getPropertiesAvailableValues(String entityType, String propertyNameList, String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_DOWNLOAD}
     *
     * @param itemId  {@value ConstantsDoc#DOC_FIELD_ID}
     * @param version {@value ConstantsDoc#DOC_USED_ASSET_VERSION}
     * @return Object
     */
    Object download(String itemId, String version);

    /**
     * {@value ConstantsDoc#DOC_GET_ALL_ASSETS}
     *
     * @param itemIdList {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return Object
     */
    Object downloadMultiFile(String itemIdList);

    /**
     * {@value ConstantsDoc#DOC_GET_RELATED_ITEM}
     *
     * @param itemId         {@value ConstantsDoc#DOC_FIELD_ID}
     * @param collectionName
     * @return Object
     */
    Object relatedItems(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_ADD_FAVORITE}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return Object
     */
    Boolean addFavorite(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_REMOVE_FAVORITE}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return Object
     */
    Boolean removeFavorite(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_GET_COLLABORATORS}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return List
     */
    List<Object> getCollaborators(String itemId, String collectionName);

    /** Profili attivi con cui l'item può essere condiviso (escluso il chiamante). */
    List<Object> getShareableProfiles(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_ADD_COLLABORATOR}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param profileJcrUUID {@value ConstantsDoc#DOC_USED_JCR_UUID_PROFILE}
     * @param permission     {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param collectionName
     * @return Boolean
     */
    LinkedHashMap<String, Object> addCollaborator(String itemId, String profileJcrUUID, String permission, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_REMOVE_COLLABORATOR}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param structuredId   {@value ConstantsDoc#DOC_USED_STRUCTURED_JCR_UUID}
     * @param collectionName
     * @return Boolean
     */
    Boolean removeCollaborator(String itemId, String structuredId, String collectionName);
}
