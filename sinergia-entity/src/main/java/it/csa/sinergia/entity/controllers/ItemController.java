package it.csa.sinergia.entity.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.entity.aop.annotations.TrackTime;
import it.csa.sinergia.entity.services.ItemService;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/jcr/entities/items")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_ITEM)
public class ItemController {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param service {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public ItemController(ItemService service) {
        this.service = service;
    }

    private final ItemService service;

    /**
     * {@value ConstantsDoc#DOC_GET_LIST_ENTITY_ACTIONS}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entity/actions/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_LIST_ENTITY_ACTIONS)
    public ResponseEntity<Object> getEntityActions(@Parameter(description = ConstantsDoc.DOC_USED_ENTITY_TYPE, required = true) @RequestHeader() String entityType) {
        return new ResponseEntity<>(service.getEntityActions(entityType), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_METHOD_EXECUTE_ENTITY_ACTIONS}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param actionName {@value ConstantsDoc#DOC_USED_ACTION_NAME}
     * @param parameters {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/entity/actions/execute/")
    @Operation(description = ConstantsSwagger.SWAGGER_METHOD_EXECUTE_ENTITY_ACTIONS)
    public ResponseEntity<Object> executeEntityAction(@Parameter(description = ConstantsDoc.DOC_USED_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                      @Parameter(description = ConstantsDoc.DOC_USED_ACTION_NAME, required = true) @RequestHeader() String actionName,
                                                      @Parameter(description = ConstantsDoc.DOC_USED_OBJECT, required = true) @RequestBody() String parameters) {
        return new ResponseEntity<>(service.executeEntityAction(entityType, actionName, parameters), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_ITEM_BY_JCR_UUID}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ITEM_BY_JCR_UUID)
    public ResponseEntity<Object> getItemByItemId(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getItemById(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SEARCH_ITEMS}
     *
     * @param search {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/search/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_ITEMS)
    public ResponseEntity<Object> searchPaged(@Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName,
                                              @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestBody() Object search) {
        return new ResponseEntity<>(service.searchPagedItems(collectionName, search), HttpStatus.OK);
    }

    /**
     * Figli diretti di un item nella gerarchia a cartelle (Fase 3).
     *
     * @param parentId id dell'item padre
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/children/{parentId}")
    @Operation(description = "Restituisce i figli diretti di un item nella gerarchia a cartelle")
    public ResponseEntity<Object> getHierarchyChildren(@PathVariable String parentId,
                                                       @RequestParam(defaultValue = "0") int pageNumber,
                                                       @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(service.getHierarchyChildren(parentId, pageNumber, pageSize), HttpStatus.OK);
    }

    /**
     * Item di primo livello (senza padre) di una entità cartella: punto di ingresso dell'albero.
     *
     * @param entityName nome dell'entità cartella (es. Archivio)
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/roots/{entityName}")
    @Operation(description = "Restituisce gli item di primo livello (senza padre) di una entità cartella")
    public ResponseEntity<Object> getHierarchyRoots(@PathVariable String entityName,
                                                     @RequestParam(defaultValue = "0") int pageNumber,
                                                     @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(service.getHierarchyRoots(entityName, pageNumber, pageSize), HttpStatus.OK);
    }

    /**
     * Sottoalbero radicato in un item della gerarchia a cartelle (Fase 3).
     *
     * @param nodeId id del nodo radice
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/subtree/{nodeId}")
    @Operation(description = "Restituisce l'intero sottoalbero radicato in un item della gerarchia a cartelle")
    public ResponseEntity<Object> getHierarchySubtree(@PathVariable String nodeId,
                                                      @RequestParam(defaultValue = "0") int pageNumber,
                                                      @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(service.getHierarchySubtree(nodeId, pageNumber, pageSize), HttpStatus.OK);
    }

    /**
     * Breadcrumb dalla radice all'item, con i titoli risolti in ordine (Fase 3).
     *
     * @param itemId id dell'item
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/breadcrumb/{itemId}")
    @Operation(description = "Restituisce il percorso dalla radice all'item, con i titoli risolti in ordine")
    public ResponseEntity<Object> getHierarchyBreadcrumb(@PathVariable String itemId) {
        return new ResponseEntity<>(service.getHierarchyBreadcrumb(itemId), HttpStatus.OK);
    }

    /**
     * Tipi di entità che l'utente corrente può creare come figli diretti di un item nella
     * gerarchia a cartelle.
     *
     * @param parentId id dell'item padre
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/creationOptions/{parentId}")
    @Operation(description = "Restituisce i tipi di entità che l'utente corrente può creare come figli diretti di un item nella gerarchia a cartelle")
    public ResponseEntity<Object> getHierarchyCreationOptions(@PathVariable String parentId) {
        return new ResponseEntity<>(service.getHierarchyCreationOptions(parentId), HttpStatus.OK);
    }

    /**
     * Tipi di entità effettivamente presenti fra i figli diretti di una cartella, con conteggio.
     * Usato SOLO dal pannello Filtri della vista a cartelle del client.
     *
     * @param parentId id dell'item padre
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/contentTypes/{parentId}")
    @Operation(description = "Restituisce i tipi di entità effettivamente presenti (con conteggio) fra i figli diretti di una cartella")
    public ResponseEntity<Object> getHierarchyContentTypes(@PathVariable String parentId) {
        return new ResponseEntity<>(service.getHierarchyContentTypes(parentId), HttpStatus.OK);
    }

    /**
     * Tipi di contenuto con conteggio fra i figli diretti di più cartelle, in una sola richiesta.
     *
     * @param parentIds id delle cartelle
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/hierarchy/childCounts")
    @Operation(description = "Restituisce, per ogni cartella richiesta, i tipi di entità presenti fra i figli diretti con il relativo conteggio")
    public ResponseEntity<Object> getHierarchyChildCounts(@RequestBody List<String> parentIds) {
        return new ResponseEntity<>(service.getHierarchyChildCounts(parentIds), HttpStatus.OK);
    }

    /**
     * Pagina di figli diretti con indicazione esplicita di altre pagine.
     *
     * @param parentId id dell'item padre
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/childrenPage/{parentId}")
    @Operation(description = "Restituisce una pagina di figli diretti con l'indicazione esplicita di altre pagine")
    public ResponseEntity<Object> getHierarchyChildrenPage(@PathVariable String parentId,
                                                           @RequestParam(defaultValue = "0") int pageNumber,
                                                           @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(service.getHierarchyChildrenPage(parentId, pageNumber, pageSize), HttpStatus.OK);
    }

    /**
     * Una pagina di radici per ogni entità cartella richiesta, in una sola chiamata.
     *
     * @param entityNames nomi delle entità cartella
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/hierarchy/rootsPages")
    @Operation(description = "Restituisce una pagina di radici per ogni entità cartella richiesta, con l'indicazione esplicita di altre pagine")
    public ResponseEntity<Object> getHierarchyRootsPages(@RequestBody List<String> entityNames,
                                                         @RequestParam(defaultValue = "0") int pageNumber,
                                                         @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(service.getHierarchyRootsPages(entityNames, pageNumber, pageSize), HttpStatus.OK);
    }

    /**
     * Sposta un item nella gerarchia a cartelle sotto un nuovo padre (o alla radice se assente).
     *
     * @param itemId id dell'item da spostare
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/hierarchy/move/{itemId}")
    @Operation(description = "Sposta un item nella gerarchia a cartelle sotto un nuovo padre, o alla radice se newParentId è assente")
    public ResponseEntity<Object> moveHierarchyItem(@PathVariable String itemId,
                                                    @RequestParam(required = false) String newParentId,
                                                    @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.moveHierarchyItem(itemId, newParentId, collectionName), HttpStatus.OK);
    }

    /** Collega un item non cartella a un'altra cartella, senza cambiare il padre principale. */
    @TrackTime
    @PostMapping(value = "/hierarchy/links/{itemId}")
    @Operation(description = "Collega un item non cartella a un'altra cartella, senza cambiare il padre principale")
    public ResponseEntity<Object> linkHierarchyItem(@PathVariable String itemId, @RequestParam String folderId) {
        return new ResponseEntity<>(service.linkHierarchyItem(itemId, folderId), HttpStatus.OK);
    }

    /** Rimuove il collegamento fra un item e una cartella. */
    @TrackTime
    @DeleteMapping(value = "/hierarchy/links/{itemId}")
    @Operation(description = "Rimuove il collegamento fra un item e una cartella")
    public ResponseEntity<Object> unlinkHierarchyItem(@PathVariable String itemId, @RequestParam String folderId) {
        return new ResponseEntity<>(service.unlinkHierarchyItem(itemId, folderId), HttpStatus.OK);
    }

    /** Altre cartelle, visibili al profilo, in cui l'item è presente oltre a quella principale. */
    @TrackTime
    @GetMapping(value = "/hierarchy/linkedFolders/{itemId}")
    @Operation(description = "Restituisce le altre cartelle, visibili al profilo, in cui l'item è presente oltre a quella principale")
    public ResponseEntity<Object> getHierarchyLinkedFolders(@PathVariable String itemId) {
        return new ResponseEntity<>(service.getHierarchyLinkedFolders(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_ITEMS_VERSIONS}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/items/versions/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ITEMS_VERSIONS)
    public ResponseEntity<Object> getItemVersions(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getItemVersions(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_WORKFLOW_IMAGE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/workflow/image/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_WORKFLOW_IMAGE)
    public ResponseEntity<byte[]> getWorkflowImage(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                   @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        return new ResponseEntity<>(service.getWorkflowImage(itemId, collectionName), headers, HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_SEARCH_ITEMS_WEAKREFERENCE}
     *
     * @param entityType   {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param search       {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param propertyName {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param searchId     {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param filters      {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/search/weakreference/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_ITEMS_WEAKREFERENCE)
    public ResponseEntity<Object> searchItemsWeakReference(@Parameter(description = ConstantsDoc.DOC_USED_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                           @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search,
                                                           @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_KEY) @RequestHeader(required = false) String searchId,
                                                           @Parameter(description = ConstantsDoc.DOC_USED_PROPERTY_NAME) @RequestHeader() String propertyName,
                                                           @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestBody() Object filters) {
        return new ResponseEntity<>(service.searchItemsWeakreference(entityType, propertyName, search, searchId, filters), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_SEARCH_ITEMS_WEAKREFERENCE}
     *
     * @param entityType       {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param propertyNameList {@value ConstantsDoc#DOC_USED_PROPERTY_NAME}
     * @param itemId           {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/properties/available/values/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_COMBO_AVAILABLE_VALUES)
    public ResponseEntity<Object> getValuesCombobox(@Parameter(description = ConstantsDoc.DOC_USED_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                    @Parameter(description = ConstantsDoc.DOC_USED_PROPERTY_NAME, required = true) @RequestHeader() String propertyNameList,
                                                    @Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM) @RequestHeader(required = false) String itemId,
                                                    @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getPropertiesAvailableValues(entityType, propertyNameList, itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_NEW_ITEM_BY_ENTITY_TYPE}
     *
     * @param entityType    {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param containerId   {@value ConstantsDoc#DOC_USED_CONTAINER_ID}
     * @param jcrUUIDOrigin {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param textOrigin    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/new/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_NEW_ITEM_ACTION)
    public ResponseEntity<Object> getNewItemActions(@Parameter(description = ConstantsDoc.DOC_USED_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                    @Parameter(description = ConstantsDoc.DOC_USED_CONTAINER_ID, required = false) @RequestHeader(required = false) String containerId,
                                                    @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String jcrUUIDOrigin,
                                                    @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String textOrigin,
                                                    @Parameter(description = "Id dell'item padre nella gerarchia a cartelle") @RequestHeader(required = false) String parentId) {
        return new ResponseEntity<>(service.getNewItemByEntityType(entityType, containerId, jcrUUIDOrigin, textOrigin, parentId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DOWNLOAD}
     *
     * @param itemId  {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param version {@value ConstantsDoc#DOC_USED_ASSET_VERSION}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/files/download/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_DOWNLOAD_FILE)
    public ResponseEntity<Object> downloadFile(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String itemId,
                                               @Parameter(description = ConstantsDoc.DOC_USED_ASSET_VERSION, required = true) @RequestHeader() String version) {
        return new ResponseEntity<>(service.download(itemId, version), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param itemIdList {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/files/download/multi/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ALL_ASSETS)
    public ResponseEntity<Object> downloadMultiFile(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemIdList) {
        return new ResponseEntity<>(service.downloadMultiFile(itemIdList), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DOWNLOAD}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/relatedItems/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_RELATED_ITEM)
    public ResponseEntity<Object> relatedItems(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                               @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.relatedItems(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_ADD_FAVORITE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/favorite/")
    @Operation(description = ConstantsSwagger.SWAGGER_ADD_FAVORITE)
    public ResponseEntity<Object> addFavorite(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                              @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.addFavorite(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_REMOVE_FAVORITE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/favorite/")
    @Operation(description = ConstantsSwagger.SWAGGER_REMOVE_FAVORITE)
    public ResponseEntity<Object> removeFavorite(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                 @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.removeFavorite(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_COLLABORATORS}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return List
     */
    @TrackTime
    @GetMapping(value = "/collaborators/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_COLLABORATORS)
    public ResponseEntity<List<Object>> getCollaborators(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                         @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getCollaborators(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * Profili con cui l'item può essere condiviso.
     */
    @TrackTime
    @GetMapping(value = "/collaborators/profiles/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_COLLABORATORS)
    public ResponseEntity<List<Object>> getShareableProfiles(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                             @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getShareableProfiles(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_ADD_COLLABORATOR}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param profileJcrUUID {@value ConstantsDoc#DOC_USED_JCR_UUID_PROFILE}
     * @param permission     {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/collaborators/")
    @Operation(description = ConstantsSwagger.SWAGGER_ADD_COLLABORATOR)
    public ResponseEntity<LinkedHashMap<String, Object>> addCollaborator(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                                         @Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_PROFILE, required = true) @RequestHeader() String profileJcrUUID,
                                                                         @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader() String permission,
                                                                         @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.addCollaborator(itemId, profileJcrUUID, permission, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_REMOVE_COLLABORATOR}
     *
     * @param itemId       {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param structuredId {@value ConstantsDoc#DOC_USED_STRUCTURED_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/collaborators/")
    @Operation(description = ConstantsSwagger.SWAGGER_REMOVE_COLLABORATOR)
    public ResponseEntity<Boolean> removeCollaborator(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                      @Parameter(description = ConstantsDoc.DOC_USED_STRUCTURED_JCR_UUID, required = true) @RequestHeader() String structuredId,
                                                      @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.removeCollaborator(itemId, structuredId, collectionName), HttpStatus.OK);
    }
}
