package it.csa.sinergia.core.services;

import it.csa.sinergia.core.utils.ConstantsDoc;
import it.csa.sinergia.utils.model.FileDTO;

import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface JcrEntityService {

    /**
     * {@value ConstantsDoc#METHOD_GET_LIST_ENTITY_ACTIONS}
     *
     * @param entityType {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @return Object
     */
    Object getEntityActions(String entityType);

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_ENTITY_ACTIONS}
     *
     * @param entityType {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param actionName {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param parameters {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Object
     */
    Object executeEntityActions(String entityType, String actionName, Object parameters);

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_USER_TAG}
     *
     * @return Object
     */
    Object getAllUserProfileTags();

    /**
     * {@value ConstantsDoc#METHOD_POST_USER_TAG}
     *
     * @param tag            {@value ConstantsDoc#FIELD_TAG}
     * @param collectionName
     * @return Boolean
     */
    Boolean saveUserProfileTag(String tag, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_USER_TAG}
     *
     * @param tagId {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return Boolean
     */
    Boolean deleteUserProfileTag(String tagId);

    /**
     * {@value ConstantsDoc#METHOD_GET_ENTITIES_WIDGET_CONFIG}
     *
     * @return Object
     */
    Object getWidgetsConfig();

    /**
     * {@value ConstantsDoc#METHOD_GET_ENTITIES_CONFIG}
     *
     * @param entityTypes {@value ConstantsDoc#FIELD_ENTITY_TYPE_LIST}
     * @return Object
     */
    Object getUserProfileEntitiesConfig(String entityTypes);

    /**
     * {@value ConstantsDoc#METHOD_POST_QUERY}
     *
     * @param collectionName
     * @param search         {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object findPagedItemsByFilters(String collectionName, Object search);

    /**
     * {@value ConstantsDoc#METHOD_GET_ASSET_VERSION_LIST}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object getItemsVersions(String itemId, String collectionName);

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
     * Sposta un item nella gerarchia a cartelle sotto un nuovo padre (o alla radice se assente).
     *
     * @param itemId         id dell'item da spostare
     * @param newParentId    id del nuovo padre, null/assente per spostare alla radice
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
     * {@value ConstantsDoc#METHOD_EXECUTE_MULTI_ITEM_ACTION}
     *
     * @param actionName     {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param jcrUUIDList    {@value ConstantsDoc#FIELD_ITEM_JCR_UUID_LIST}
     * @param collectionName
     * @return Object
     */
    Object runActionOnItems(String actionName, List<String> jcrUUIDList, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_UPLOAD_TEMPORARY_FILE}
     *
     * @param fileDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object uploadFile(Object fileDTO);

    /**
     * {@value ConstantsDoc#METHOD_ASSET_DOWNLOAD}
     *
     * @param itemId  {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param version {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @return Object
     */
    Object downloadFile(String itemId, String version);

    /**
     * {@value ConstantsDoc#METHOD_ASSET_MULTI_DOWNLOAD}
     *
     * @param itemJcrUUIDList {@value ConstantsDoc#FIELD_ASSET_JCR_UUID_LIST}
     * @return Object
     */
    Object downloadMultiFile(String itemJcrUUIDList);

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_TO_DO_CHART}
     *
     * @return Object
     */
    Object getUserProfileToDoChart();

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_TO_DO_OTHERS_CHART}
     *
     * @return Object
     */
    Object getUserProfileToDoOthersChart();

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return RestResponsePage
     */
    Object getItemById(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_NEW_ITEM}
     *
     * @param entityType    {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param containerId   {@value ConstantsDoc#FIELD_CONTAINER_JCR_UUID}
     * @param jcrUUIDOrigin {@value ConstantsDoc#FIELD_JCR_UUID_ORIGIN}
     * @param textOrigin    {@value ConstantsDoc#FIELD_TEXT_ORIGIN}
     * @return Object
     */
    Object getNewItemActionsPermissions(String entityType, String containerId, String jcrUUIDOrigin, String textOrigin, String parentId);

    /**
     * {@value ConstantsDoc#METHOD_GET_WORKFLOW_IMAGE}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return RestResponsePage
     */
    Object getWorkflowImageByItemId(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_REFERENCE_SEARCH_PAGED}
     *
     * @param entityType   {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param search       {@value ConstantsDoc#FIELD_FILTERS}
     * @param searchId     {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @param propertyName {@value ConstantsDoc#FIELD_PROPERTY_NAME}
     * @param filters      {@value ConstantsDoc#FIELD_CUSTOM_FILTERS}
     * @return Object
     */
    Object findItemsWeakReferenceByFilters(String entityType, Object search, String searchId, String propertyName, String filters);

    /**
     * {@value ConstantsDoc#METHOD_GET_AVAILABLE_VALUES}
     *
     * @param entityType       {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param propertyNameList {@value ConstantsDoc#FIELD_PROPERTY_NAME_LIST}
     * @param itemId           {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object findAvailableValuesByFilters(String entityType, String propertyNameList, String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_ITEM_ACTION}
     *
     * @param dataItem    {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param actionName  {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param containerId {@value ConstantsDoc#FIELD_CONTAINER_JCR_UUID}
     * @param processId
     * @return Object
     */
    Object runItemAction(Object dataItem, String actionName, String containerId, String processId);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_NOTE_AND_ATTACHMENT}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note           {@value ConstantsDoc#FIELD_ACTIVE_NOTES}
     * @param attachment     {@value ConstantsDoc#FIELD_ACTIVE_ATTACHMENTS}
     * @param collectionName
     * @return RestResponsePage
     */
    Object getAllItemNotesAttachs(String itemId, Boolean note, Boolean attachment, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_NOTE}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note           {@value ConstantsDoc#FIELD_NOTE}
     * @param collectionName
     * @return Boolean
     */
    Boolean createItemNote(String itemId, Object note, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ITEM_NOTE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param noteId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @param note   {@value ConstantsDoc#FIELD_NOTE}
     * @return Boolean
     */
    Boolean updateItemNote(String itemId, String noteId, Object note, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_NOTE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param noteId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return Boolean
     */
    Boolean deleteNoteItem(String itemId, String noteId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_ATTACHMENT}
     *
     * @param itemId  {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param fileDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Boolean
     */
    Boolean saveAttachmentItem(String itemId, String collectionName, FileDTO fileDTO);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_ATTACHMENT}
     *
     * @param itemId   {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param attachId {@value ConstantsDoc#FIELD_ATTACHMENT_JCR_UUID}
     * @return Boolean
     */
    Boolean deleteAttachmentItem(String itemId, String attachId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_TAG_LIST}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object getAllTagsByItemJcrUUID(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_TAG}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tag            {@value ConstantsDoc#FIELD_TAG}
     * @param collectionName
     * @return Boolean
     */
    Object createTagItem(String itemId, String tag, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_TAG}
     *
     * @param itemId     {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagId {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return Boolean
     */
    Object removeAssociationTagItem(String itemId, String tagId);

    /**
     * {@value ConstantsDoc#METHOD_ASSOCIATE_ITEM_TAG}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagId     {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @param collectionName
     * @return Boolean
     */
    Object associateTagItem(String itemId, String tagId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_HISTORY_SEARCH}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param search {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<Object> getAllItemHistoriesByItemJcrUUID(String itemId, String search);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetId        {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object deleteAssetItem(String itemId, String assetId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_MULTI_ASSET}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetIdList    {@value ConstantsDoc#FIELD_ASSET_JCR_UUID_LIST}
     * @param collectionName
     * @return Object
     */
    Object deleteMultiAssetsItem(String itemId, String assetIdList, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET_VERSION}
     *
     * @param version        {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetId        {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object deleteAssetVersion(String version, String assetId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_RESTORE_ASSET_VERSION}
     *
     * @param version        {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetId        {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param increaseType   {@value ConstantsDoc#FIELD_INCREASE_TYPE}
     * @param collectionName
     * @return Object
     */
    Object restoreAssetVersion(String version, String assetId, String increaseType, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_ASSET_VERSION}
     *
     * @param assetId        {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param file           {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @param increaseType   {@value ConstantsDoc#FIELD_INCREASE_TYPE}
     * @param collectionName
     * @return Object
     */
    Object updateAssetVersion(String assetId, Object file, String increaseType, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_ASSETS}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object getAllItemAssetsByItemId(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_RELATED_ITEMS}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object relatedItems(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_ADD_ITEM_FAVORITE}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object addFavorite(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_FAVORITE}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object removeFavorite(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_COLLABORATORS}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object getCollaborators(String itemId, String collectionName);

    /** Profili con cui l'item può essere condiviso. */
    Object getShareableProfiles(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_ADD_ITEM_COLLABORATORS}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param profileIdList  {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID_LIST}
     * @param permission     {@value ConstantsDoc#FIELD_COLLABORATOR_PERMISSION}
     * @param notify         {@value ConstantsDoc#FIELD_COLLABORATOR_NOTIFY}
     * @param text           {@value ConstantsDoc#FIELD_COLLABORATOR_TEXT}
     * @param collectionName
     * @return Object
     */
    Object addCollaborators(String itemId, String profileIdList, String permission, Boolean notify, String text, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_COLLABORATOR}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param structuredId   {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @param collectionName
     * @return Object
     */
    Object removeCollaborator(String itemId, String structuredId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_RULE}
     *
     * @param ruleDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Object
     */
    Object executeRule(Object ruleDTO);

    /**
     * {@value ConstantsDoc#DOC_GET_ENTITIES_CUSTOM_DEFINITION}
     *
     * @return Object
     */
    Object getEntitiesCustomDefinition();

    /**
     * {@value ConstantsDoc#DOC_GET_ENTITIES_PROFILES_CUSTOM_DEFINITION}
     *
     * @return Object
     */
    Object getEntitiesCustomDefinitionForProfile();

    Object getSearchableEntitiesForProfile();

    /** Entità destinazione proponibili nella ricerca per referenza (decise dall'engine per il profilo). */
    Object getReferenceSearchEntitiesForProfile();

    /**
     * {@value ConstantsDoc#METHOD_ASSET_LOCK}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object setPrincipalAsset(String itemId, String assetId, String collectionName);

    /** Lock. */
    Object lockAsset(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_ASSET_UNLOCK}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object unlockAsset(String itemId, String collectionName);

}
