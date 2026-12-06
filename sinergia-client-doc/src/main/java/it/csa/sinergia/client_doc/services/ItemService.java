package it.csa.sinergia.client_doc.services;

import it.csa.sinergia.client_doc.utils.ConstantsDoc;
import it.csa.sinergia.utils.model.FileDTO;
import org.springframework.web.multipart.MultipartFile;

/**
 * {@value ConstantsDoc#CLASS_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface ItemService {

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
     * {@value ConstantsDoc#METHOD_GET_ITEM}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object getItemById(String itemId, String collectionName);

    /**
     * Item di primo livello (senza padre) di una entità cartella: punto di ingresso dell'albero.
     *
     * @param entityName nome dell'entità cartella (es. Archivio)
     * @param pageNumber pagina richiesta
     * @param pageSize   dimensione pagina
     * @return Object
     */
    Object getHierarchyRoots(String entityName, int pageNumber, int pageSize);

    /**
     * Cartelle di primo livello di tutte le entità cartella presenti nel catalogo del Client
     * del profilo corrente (pubblicate, autorizzate e visibili nel Client), lette a pagine fino a
     * un limite configurato.
     *
     * @param pageSize dimensione di ogni pagina letta per ciascuna entità cartella
     * @return Object oggetto con {@code roots} (nodi con childCount), {@code truncated} e
     * {@code truncatedEntities} (entità per cui il limite di pagine è stato raggiunto)
     */
    Object getHierarchyRootsAll(int pageSize);

    /**
     * Entità cartella visibili nel Client del profilo, anche se non hanno ancora istanze: servono a
     * offrire la creazione di una cartella di primo livello quando l'albero è vuoto.
     *
     * @return lista di oggetti con {@code key} e {@code labelMultilingual}
     */
    Object getHierarchyRootEntities();

    /**
     * Figli diretti di un item nella gerarchia a cartelle.
     *
     * @param parentId   id dell'item padre
     * @param pageNumber pagina richiesta
     * @param pageSize   dimensione pagina
     * @return Object
     */
    Object getHierarchyChildren(String parentId, int pageNumber, int pageSize);

    /**
     * Intero sottoalbero radicato in un item della gerarchia a cartelle.
     *
     * @param nodeId     id del nodo radice
     * @param pageNumber pagina richiesta
     * @param pageSize   dimensione pagina
     * @return Object
     */
    Object getHierarchySubtree(String nodeId, int pageNumber, int pageSize);

    /**
     * Percorso dalla radice all'item (breadcrumb), con i titoli risolti in ordine.
     *
     * @param itemId id dell'item di cui risolvere il breadcrumb
     * @return Object
     */
    Object getHierarchyBreadcrumb(String itemId);

    /**
     * Tipi di entità che l'utente corrente può creare come figli diretti di un item nella
     * gerarchia a cartelle (contenuti byReference ammessi e effettivamente addable).
     *
     * @param parentId id dell'item padre
     * @return Object
     */
    Object getHierarchyCreationOptions(String parentId);

    Object getHierarchyContentTypes(String parentId);

    /**
     * Figli diretti di una cartella, letti a pagine fino a un limite, con i conteggi dei figli
     * diretti (totale, sottocartelle, elementi) per ogni figlio che è una cartella.
     *
     * @param parentId id della cartella
     * @param pageSize dimensione di ogni pagina letta dal core
     * @return Object con {@code children}, {@code truncated}
     */
    Object getHierarchyChildrenWithCounts(String parentId, int pageSize);

    /**
     * Cerca per titolo le cartelle raggiungibili nell'albero e ne restituisce il percorso.
     *
     * @param query testo cercato nel titolo (già validato)
     * @return Object con {@code results} e {@code truncated}
     */
    Object searchHierarchyFolders(String query);

    /**
     * Sposta un item sotto una cartella, o alla radice se {@code newParentId} è assente.
     * Un item ha un solo padre: lo spostamento lo toglie dalla cartella precedente.
     *
     * @param itemId         id dell'item da spostare
     * @param newParentId      id della nuova cartella, null per la radice
     * @param expectedParentId cartella in cui l'utente ha visto l'item: null = nessun controllo,
     *                         stringa vuota = radice; se l'item nel frattempo è altrove, conflitto
     * @param collectionName   collection dell'item
     * @return Object risposta del core
     */
    Object moveHierarchyItem(String itemId, String newParentId, String expectedParentId, String collectionName);

    /**
     * Collega un item non cartella a un'altra cartella: l'item resta nella sua cartella
     * principale e compare anche in questa. Tipo ammesso, permessi e limite sono verificati dal motore.
     *
     * @param itemId   id dell'item
     * @param folderId id della cartella in cui farlo comparire
     * @return Object risposta del core
     */
    Object linkHierarchyItem(String itemId, String folderId);

    /**
     * Rimuove il collegamento fra un item e una cartella; la cartella principale non cambia.
     *
     * @param itemId   id dell'item
     * @param folderId id della cartella collegata
     * @return Object risposta del core
     */
    Object unlinkHierarchyItem(String itemId, String folderId);

    /**
     * Altre cartelle, visibili al profilo, in cui l'item è presente oltre a quella principale.
     *
     * @param itemId id dell'item
     * @return Object elenco di cartelle (id, entityName, title)
     */
    Object getHierarchyLinkedFolders(String itemId);

    /**
     * «Togli dalla cartella»: se la cartella è quella principale l'item va alla radice (i suoi
     * collegamenti restano), altrimenti si rimuove solo il collegamento. L'item non viene cancellato.
     *
     * @param itemId         id dell'item
     * @param folderId       cartella da cui toglierlo
     * @param collectionName collection dell'item
     * @param expected       ciò che l'utente ha confermato ({@code PRIMARY} o {@code LINK}); null = nessun controllo.
     *                       Se non coincide con la situazione attuale l'operazione è rifiutata (conflitto)
     * @return Object con {@code removed}: {@code PRIMARY} oppure {@code LINK}
     */
    Object removeFromHierarchyFolder(String itemId, String folderId, String collectionName, String expected);

    /**
     * Istanze esistenti che si possono inserire nella cartella: tipi non cartella ammessi e
     * aggiungibili dal profilo, cercati per titolo o per id esatto, escluse quelle già presenti
     * nella cartella come collocazione principale o come collegamento.
     *
     * @param parentId id della cartella di destinazione
     * @param query    testo del titolo o id dell'istanza
     * @return Object con results e truncated
     */
    Object searchHierarchyInsertCandidates(String parentId, String query);

    /**
     * Cancella una cartella vuota eseguendo la sua azione Elimina, se l'utente la può eseguire.
     *
     * @param itemId         id della cartella
     * @param collectionName collection della cartella
     * @return Object risposta dell'azione
     */
    Object deleteEmptyHierarchyFolder(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_NEW_ITEM}
     *
     * @param entityType       {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param containerId {@value ConstantsDoc#FIELD_CONTAINER_ID}
     * @param jcrUUIDOrigin    {@value ConstantsDoc#FIELD_JCR_UUID_ORIGIN}
     * @param textOrigin       {@value ConstantsDoc#FIELD_TEXT_ORIGIN}
     * @return Object
     */
    Object getNewItemActionsPermissions(String entityType, String containerId, String jcrUUIDOrigin, String textOrigin, String parentId);

    /**
     * {@value ConstantsDoc#METHOD_GET_ASSET_VERSION_LIST}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object getItemsVersions(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_ITEM_ACTION}
     *
     * @param containerId {@value ConstantsDoc#FIELD_CONTAINER_ID}
     * @param actionName       {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param dataItem         {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @param processId
     * @return Object
     */
    Object runActionOnItem(String containerId, String actionName, Object dataItem, String processId);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_TAG_LIST}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object getAllItemTags(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_ASSOCIATE_ITEM_TAG}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagId     {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @param collectionName
     * @return Boolean
     */
    Object associateItemTag(String itemId, String tagId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_TAG}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tag            {@value ConstantsDoc#FIELD_TAG}
     * @param collectionName
     * @return Boolean
     */
    Object saveItemTag(String itemId, String tag, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_TAG}
     *
     * @param itemId     {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagId {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return Boolean
     */
    Object deleteItemTag(String itemId, String tagId);

    /**
     * {@value ConstantsDoc#METHOD_GET_WORKFLOW_IMAGE}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object getItemWorkflowImage(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_HISTORY_SEARCH}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object getAllItemHistories(String itemId, String search);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_NOTE_AND_ATTACHMENT}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note           {@value ConstantsDoc#FIELD_ACTIVE_NOTES}
     * @param attachment     {@value ConstantsDoc#FIELD_ACTIVE_ATTACHMENTS}
     * @param collectionName
     * @return Object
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
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @param note   {@value ConstantsDoc#FIELD_NOTE}
     * @return Boolean
     */
    Boolean updateItemNote(String itemId, String noteId, Object note, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_NOTE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return Boolean
     */
    Boolean deleteItemNote(String itemId, String noteId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_ATTACHMENT}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param file   {@value ConstantsDoc#FIELD_FILE}
     * @return Integer
     */
    Boolean saveItemAttach(String itemId, String collectionName, MultipartFile file);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_ATTACHMENT}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param itemId {@value ConstantsDoc#FIELD_ATTACHMENT_JCR_UUID}
     * @return Boolean
     */
    Boolean deleteItemAttach(String itemId, String attachId, String collectionName);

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
    Object findItemsReferenceByFilters(String entityType, Object search, String searchId, String propertyName, String filters);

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
     * {@value ConstantsDoc#METHOD_GET_ALL_ITEM_ASSET}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object getAllItemAssets(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_UPLOAD_TEMPORARY_FILE}
     *
     * @param file {@value ConstantsDoc#FIELD_FILE}
     * @return Object
     */
    Object uploadFile(MultipartFile file);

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

    /**
     * {@value ConstantsDoc#METHOD_ASSET_DOWNLOAD}
     *
     * @param itemId  {@value ConstantsDoc#METHOD_ASSET_DOWNLOAD}
     * @param version {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @return FileDTO
     */
    FileDTO downloadFile(String itemId, String version);

    /**
     * {@value ConstantsDoc#METHOD_ASSET_MULTI_DOWNLOAD}
     *
     * @param itemIdList {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return FileDTO
     */
    FileDTO downloadMultiFile(String itemIdList);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetId        {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param collectionName
     * @return Boolean
     */
    Boolean deleteItemAsset(String itemId, String assetId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_MULTI_ASSET}
     *
     * @param itemId           {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetIdList {@value ConstantsDoc#FIELD_ASSET_JCR_UUID_LIST}
     * @param collectionName
     * @return Boolean
     */
    Boolean deleteItemAssetsMulti(String itemId, String assetIdList, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET_VERSION}
     *
     * @param version        {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetId        {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param collectionName
     * @return Object
     */
    Object deleteItemAssetVersion(String version, String assetId, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_RESTORE_ASSET_VERSION}
     *
     * @param version        {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetId        {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param increaseType   {@value ConstantsDoc#FIELD_INCREASE_TYPE}
     * @param collectionName
     * @return Object
     */
    Object restoreItemAssetVersion(String version, String assetId, String increaseType, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_ASSET_VERSION}
     *
     * @param assetId        {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param increaseType   {@value ConstantsDoc#FIELD_INCREASE_TYPE}
     * @param file           {@value ConstantsDoc#FIELD_FILE}
     * @param collectionName
     * @return Object
     */
    Object updateItemAssetVersion(String assetId, String increaseType, MultipartFile file, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_RELATED_ITEMS}
     *
     * @param itemId         {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param collectionName
     * @return object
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
     * @param itemId             {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param profileIdList {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID_LIST}
     * @param permission         {@value ConstantsDoc#FIELD_COLLABORATOR_PERMISSION}
     * @param notify             {@value ConstantsDoc#FIELD_COLLABORATOR_NOTIFY}
     * @param text               {@value ConstantsDoc#FIELD_COLLABORATOR_TEXT}
     * @param collectionName
     * @return Object
     */
    Object addCollaborator(String itemId, String profileIdList, String permission, Boolean notify, String text, String collectionName);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_COLLABORATOR}
     *
     * @param itemId            {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param structuredId {@value ConstantsDoc#FIELD_STRUCTURED_JCR_UUID}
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

}
