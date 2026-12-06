package it.csa.sinergia.client_doc.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.client_doc.aop.annotations.TrackTime;
import it.csa.sinergia.client_doc.services.ItemService;
import it.csa.sinergia.client_doc.utils.ConstantsDoc;
import it.csa.sinergia.client_doc.utils.ConstantsParameters;
import it.csa.sinergia.client_doc.utils.Utils;
import it.csa.sinergia.utils.exceptions.BadRequestException;
import it.csa.sinergia.utils.exceptions.NotFoundException;
import it.csa.sinergia.utils.model.FileDTO;
import it.csa.sinergia.utils.utils.Multilingual;
import it.csa.sinergia.utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/clients/users/profiles/items")
@Tag(name = ConstantsDoc.CLASS_ITEM)
public class ItemManagerController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *r
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public ItemManagerController(ItemService service) {
        this.service = service;
    }

    private final ItemService service;

    /**
     * {@value ConstantsDoc#METHOD_GET_LIST_ENTITY_ACTIONS}
     *
     * @param entityType {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/entity/actions/")
    @Operation(description = ConstantsDoc.METHOD_GET_LIST_ENTITY_ACTIONS)
    public ResponseEntity<Object> getEntityActions(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType) {
        return new ResponseEntity<>(new ResultResponse(null, service.getEntityActions(entityType)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_ENTITY_ACTIONS}
     *
     * @param entityType {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param actionName {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param parameters {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/entity/actions/execute/")
    @Operation(description = ConstantsDoc.METHOD_EXECUTE_ENTITY_ACTIONS)
    public ResponseEntity<Object> executeEntityAction(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                      @Parameter(description = ConstantsDoc.FIELD_ACTION_NAME, required = true) @RequestHeader() String actionName,
                                                      @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody Object parameters) {
        return new ResponseEntity<>(new ResultResponse(null, service.executeEntityActions(entityType, actionName, parameters)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM)
    public ResponseEntity<ResultResponse> getItemById(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                      @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.getItemById(itemId, collectionName)), HttpStatus.OK);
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
    public ResponseEntity<ResultResponse> getHierarchyRoots(HttpServletRequest request, @PathVariable String entityName,
                                                             @RequestParam(defaultValue = "0") int pageNumber,
                                                             @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(new ResultResponse(null, service.getHierarchyRoots(entityName, pageNumber, pageSize)), HttpStatus.OK);
    }

    /**
     * Cartelle di primo livello di tutte le entità cartella visibili nel Client del profilo.
     *
     * @param pageSize dimensione di ogni pagina letta dal core (1-200)
     * @return ResponseEntity con roots, truncated e truncatedEntities
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/rootsAll")
    @Operation(description = "Restituisce le cartelle di primo livello di tutte le entità cartella visibili nel Client")
    public ResponseEntity<ResultResponse> getHierarchyRootsAll(HttpServletRequest request,
                                                                @RequestParam(defaultValue = "50") int pageSize) {
        if (pageSize < 1 || pageSize > 200) {
            throw new BadRequestException(null, null, null, "pageSize must be between 1 and 200");
        }
        return new ResponseEntity<>(new ResultResponse(null, service.getHierarchyRootsAll(pageSize)), HttpStatus.OK);
    }

    /**
     * Entità cartella visibili nel Client del profilo, per creare una cartella di primo livello.
     *
     * @return ResponseEntity con la lista di {key, labelMultilingual}
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/rootEntities")
    @Operation(description = "Restituisce le entità cartella visibili nel Client, anche senza istanze")
    public ResponseEntity<ResultResponse> getHierarchyRootEntities(HttpServletRequest request) {
        return new ResponseEntity<>(new ResultResponse(null, service.getHierarchyRootEntities()), HttpStatus.OK);
    }

    /**
     * Figli diretti di una cartella con i conteggi dei figli diretti per ogni sottocartella.
     *
     * @param parentId id della cartella
     * @param pageSize dimensione di ogni pagina letta dal core (1-200)
     * @return ResponseEntity con children e truncated
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/childrenWithCounts/{parentId}")
    @Operation(description = "Restituisce i figli diretti di una cartella con i conteggi (totale, sottocartelle, elementi) delle sottocartelle")
    public ResponseEntity<ResultResponse> getHierarchyChildrenWithCounts(HttpServletRequest request, @PathVariable String parentId,
                                                                          @RequestParam(defaultValue = "50") int pageSize) {
        if (!parentId.matches("[0-9a-fA-F]{24}")) {
            throw new BadRequestException(null, null, null, "parentId is not a valid id");
        }
        if (pageSize < 1 || pageSize > 200) {
            throw new BadRequestException(null, null, null, "pageSize must be between 1 and 200");
        }
        return new ResponseEntity<>(new ResultResponse(null, service.getHierarchyChildrenWithCounts(parentId, pageSize)), HttpStatus.OK);
    }

    /**
     * Cerca le cartelle per titolo e ne restituisce il percorso dalla radice.
     *
     * @param q testo da cercare (2-100 caratteri)
     * @return ResponseEntity con results e truncated
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/searchFolders")
    @Operation(description = "Cerca per titolo le cartelle raggiungibili nell'albero e restituisce il percorso di ciascuna")
    public ResponseEntity<ResultResponse> searchHierarchyFolders(HttpServletRequest request, @RequestParam(required = false) String q) {
        String query = q == null ? "" : q.trim();
        if (query.length() < 2 || query.length() > 100) {
            throw new BadRequestException(null, null, null, "q must be between 2 and 100 characters");
        }
        return new ResponseEntity<>(new ResultResponse(null, service.searchHierarchyFolders(query)), HttpStatus.OK);
    }

    /**
     * Sposta un item sotto una cartella o, senza newParentId, alla radice.
     *
     * @param itemId         id dell'item
     * @param newParentId      id della nuova cartella; assente = radice
     * @param expectedParentId cartella in cui l'utente vede l'item (vuoto = radice); se presente e
     *                         l'item nel frattempo è stato spostato, lo spostamento è rifiutato
     * @param collectionName   collection dell'item
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/hierarchy/move/{itemId}")
    @Operation(description = "Sposta un item sotto una cartella, o alla radice se newParentId è assente; lo toglie dalla cartella precedente")
    public ResponseEntity<ResultResponse> moveHierarchyItem(HttpServletRequest request, @PathVariable String itemId,
                                                             @RequestParam(required = false) String newParentId,
                                                             @RequestParam(required = false) String expectedParentId,
                                                             @RequestHeader() String collectionName) {
        String parent = newParentId == null || newParentId.isBlank() ? null : newParentId;
        return new ResponseEntity<>(new ResultResponse(null,
                service.moveHierarchyItem(itemId, parent, expectedParentId, collectionName)), HttpStatus.OK);
    }

    /**
     * Collega un item non cartella a un'altra cartella, senza toglierlo da quella principale.
     *
     * @param itemId   id dell'item
     * @param folderId id della cartella in cui farlo comparire
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/hierarchy/links/{itemId}")
    @Operation(description = "Collega un item non cartella a un'altra cartella: resta nella cartella principale e compare anche in questa")
    public ResponseEntity<ResultResponse> linkHierarchyItem(HttpServletRequest request, @PathVariable String itemId,
                                                             @RequestParam String folderId) {
        return new ResponseEntity<>(new ResultResponse(null, service.linkHierarchyItem(itemId, folderId)), HttpStatus.OK);
    }

    /**
     * Rimuove il collegamento fra un item e una cartella.
     *
     * @param itemId   id dell'item
     * @param folderId id della cartella collegata
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/hierarchy/links/{itemId}")
    @Operation(description = "Rimuove il collegamento fra un item e una cartella; la cartella principale non cambia")
    public ResponseEntity<ResultResponse> unlinkHierarchyItem(HttpServletRequest request, @PathVariable String itemId,
                                                               @RequestParam String folderId) {
        return new ResponseEntity<>(new ResultResponse(null, service.unlinkHierarchyItem(itemId, folderId)), HttpStatus.OK);
    }

    /**
     * Altre cartelle in cui l'item è presente oltre a quella principale.
     *
     * @param itemId id dell'item
     * @return ResponseEntity con l'elenco delle cartelle visibili al profilo
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/linkedFolders/{itemId}")
    @Operation(description = "Restituisce le altre cartelle, visibili al profilo, in cui l'item è presente oltre a quella principale")
    public ResponseEntity<ResultResponse> getHierarchyLinkedFolders(HttpServletRequest request, @PathVariable String itemId) {
        return new ResponseEntity<>(new ResultResponse(null, service.getHierarchyLinkedFolders(itemId)), HttpStatus.OK);
    }

    /**
     * «Togli dalla cartella»: collocazione principale = l'item va alla radice; collegamento = si
     * rimuove solo il collegamento.
     *
     * @param itemId         id dell'item
     * @param folderId       cartella da cui toglierlo
     * @param expected       PRIMARY o LINK: ciò che l'utente ha confermato; se la situazione è cambiata, conflitto
     * @param collectionName collection dell'item
     * @return ResponseEntity con removed = PRIMARY oppure LINK
     */
    @TrackTime
    @PostMapping(value = "/hierarchy/remove/{itemId}")
    @Operation(description = "Toglie un item da una cartella senza cancellarlo: alla radice se la cartella è la principale, altrimenti rimuove il collegamento")
    public ResponseEntity<ResultResponse> removeFromHierarchyFolder(HttpServletRequest request, @PathVariable String itemId,
                                                                     @RequestParam String folderId,
                                                                     @RequestParam(required = false) String expected,
                                                                     @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null,
                service.removeFromHierarchyFolder(itemId, folderId, collectionName, expected)), HttpStatus.OK);
    }

    /**
     * Istanze esistenti inseribili in una cartella.
     *
     * @param parentId id della cartella
     * @param q        testo, numero, data o riferimento ricercabile (2-100 caratteri), oppure id esatto
     * @return ResponseEntity con results e truncated
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/insertCandidates/{parentId}")
    @Operation(description = "Cerca le istanze esistenti dei tipi ammessi e aggiungibili nella cartella, escluse quelle già presenti (collocazione principale o collegamento)")
    public ResponseEntity<ResultResponse> searchHierarchyInsertCandidates(HttpServletRequest request, @PathVariable String parentId,
                                                                           @RequestParam(required = false) String q) {
        String query = q == null ? "" : q.trim();
        if (query.length() < 2 || query.length() > 100) {
            throw new BadRequestException(null, null, null, "q must be between 2 and 100 characters");
        }
        return new ResponseEntity<>(new ResultResponse(null, service.searchHierarchyInsertCandidates(parentId, query)), HttpStatus.OK);
    }

    /**
     * Cancella una cartella vuota.
     *
     * @param itemId         id della cartella
     * @param collectionName collection della cartella
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/hierarchy/folder/{itemId}")
    @Operation(description = "Cancella una cartella vuota eseguendo la sua azione Elimina, se consentita al profilo")
    public ResponseEntity<ResultResponse> deleteEmptyHierarchyFolder(HttpServletRequest request, @PathVariable String itemId,
                                                                      @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteEmptyHierarchyFolder(itemId, collectionName)), HttpStatus.OK);
    }

    /**
     * Figli diretti di un item nella gerarchia a cartelle.
     *
     * @param parentId id dell'item padre
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/children/{parentId}")
    @Operation(description = "Restituisce i figli diretti di un item nella gerarchia a cartelle")
    public ResponseEntity<ResultResponse> getHierarchyChildren(HttpServletRequest request, @PathVariable String parentId,
                                                                @RequestParam(defaultValue = "0") int pageNumber,
                                                                @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(new ResultResponse(null, service.getHierarchyChildren(parentId, pageNumber, pageSize)), HttpStatus.OK);
    }

    /**
     * Intero sottoalbero radicato in un item della gerarchia a cartelle.
     *
     * @param nodeId id del nodo radice
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/subtree/{nodeId}")
    @Operation(description = "Restituisce l'intero sottoalbero radicato in un item della gerarchia a cartelle")
    public ResponseEntity<ResultResponse> getHierarchySubtree(HttpServletRequest request, @PathVariable String nodeId,
                                                               @RequestParam(defaultValue = "0") int pageNumber,
                                                               @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(new ResultResponse(null, service.getHierarchySubtree(nodeId, pageNumber, pageSize)), HttpStatus.OK);
    }

    /**
     * Breadcrumb dalla radice all'item, con i titoli risolti in ordine.
     *
     * @param itemId id dell'item
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/hierarchy/breadcrumb/{itemId}")
    @Operation(description = "Restituisce il percorso dalla radice all'item, con i titoli risolti in ordine")
    public ResponseEntity<ResultResponse> getHierarchyBreadcrumb(HttpServletRequest request, @PathVariable String itemId) {
        return new ResponseEntity<>(new ResultResponse(null, service.getHierarchyBreadcrumb(itemId)), HttpStatus.OK);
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
    public ResponseEntity<ResultResponse> getHierarchyCreationOptions(HttpServletRequest request, @PathVariable String parentId) {
        return new ResponseEntity<>(new ResultResponse(null, service.getHierarchyCreationOptions(parentId)), HttpStatus.OK);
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
    public ResponseEntity<ResultResponse> getHierarchyContentTypes(HttpServletRequest request, @PathVariable String parentId) {
        return new ResponseEntity<>(new ResultResponse(null, service.getHierarchyContentTypes(parentId)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_NEW_ITEM}
     *
     * @param entityType    {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param containerId   {@value ConstantsDoc#FIELD_CONTAINER_ID}
     * @param jcrUUIDOrigin {@value ConstantsDoc#FIELD_JCR_UUID_ORIGIN}
     * @param textOrigin    {@value ConstantsDoc#FIELD_TEXT_ORIGIN}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{entityType}/new/")
    @Operation(description = ConstantsDoc.METHOD_GET_NEW_ITEM)
    public ResponseEntity<ResultResponse> getNewItemActionsPermissions(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @PathVariable() String entityType,
                                                                       @Parameter(description = ConstantsDoc.FIELD_CONTAINER_ID, required = false) @RequestHeader(required = false) String containerId,
                                                                       @Parameter(description = ConstantsDoc.FIELD_JCR_UUID_ORIGIN) @RequestHeader(required = false) String jcrUUIDOrigin,
                                                                       @Parameter(description = ConstantsDoc.FIELD_TEXT_ORIGIN) @RequestHeader(required = false) String textOrigin,
                                                                       @Parameter(description = "Id dell'item padre nella gerarchia a cartelle") @RequestHeader(required = false) String parentId) {
        return new ResponseEntity<>(new ResultResponse(null, service.getNewItemActionsPermissions(entityType, containerId, jcrUUIDOrigin, textOrigin, parentId)), HttpStatus.OK);

    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ASSET_VERSION_LIST}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/versions/")
    @Operation(description = ConstantsDoc.METHOD_GET_ASSET_VERSION_LIST)
    public ResponseEntity<Object> getItemVersions(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.getItemsVersions(itemId, collectionName)), HttpStatus.OK);

    }

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_ITEM_ACTION}
     *
     * @param containerId {@value ConstantsDoc#FIELD_CONTAINER_ID}
     * @param actionName  {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param dataItem    {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/actions/")
    @Operation(description = ConstantsDoc.METHOD_EXECUTE_ITEM_ACTION)
    public ResponseEntity<ResultResponse> runActionOnItem(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_CONTAINER_ID) @RequestHeader(required = false) String containerId,
                                                          @Parameter(description = ConstantsDoc.FIELD_ACTION_NAME, required = true) @RequestHeader() String actionName,
                                                          @Parameter(description = ConstantsDoc.PROCESS_ID, required = false) @RequestHeader(required = false, defaultValue = "") String processId,
                                                          @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody Object dataItem) {
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_RESULT_ACTION_OK, service.runActionOnItem(containerId, actionName, dataItem, processId)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_TAG_LIST}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/tags/all/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_TAG_LIST)
    public ResponseEntity<ResultResponse> getAllItemTags(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_JCRUUID) String itemId) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllItemTags(itemId)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSOCIATE_ITEM_TAG}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagId  {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/tags/")
    @Operation(description = ConstantsDoc.METHOD_ASSOCIATE_ITEM_TAG)
    public ResponseEntity<ResultResponse> associateItemTag(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_JCRUUID) String itemId,
                                                           @Parameter(description = ConstantsDoc.FIELD_TAG_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.TAG_JCRUUID) String tagId,
                                                           @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = false) @RequestHeader(value = ConstantsParameters.COLLECTION_NAME, required = false) String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.associateItemTag(itemId, tagId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_TAG}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tag    {@value ConstantsDoc#FIELD_TAG}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/tags/")
    @Operation(description = ConstantsDoc.METHOD_POST_ITEM_TAG)
    public ResponseEntity<ResultResponse> saveItemTag(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_JCRUUID) String itemId,
                                                      @Parameter(description = ConstantsDoc.FIELD_TAG, required = true) @RequestHeader(ConstantsParameters.TAG) String tag,
                                                      @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = false) @RequestHeader(value = ConstantsParameters.COLLECTION_NAME, required = false) String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.saveItemTag(itemId, tag, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_TAG}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagId  {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/tags/")
    @Operation(description = ConstantsDoc.METHOD_REMOVE_ASSOCIATION_ITEM_TAG)
    public ResponseEntity<ResultResponse> deleteItemTag(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_JCRUUID) String itemId,
                                                        @Parameter(description = ConstantsDoc.FIELD_TAG_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.TAG_JCRUUID) String tagId) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemTag(itemId, tagId)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_WORKFLOW_IMAGE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/workflow/")
    @Operation(description = ConstantsDoc.METHOD_GET_WORKFLOW_IMAGE)
    public ResponseEntity<ResultResponse> getItemWorkflowImage(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                               @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.getItemWorkflowImage(itemId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_HISTORY_SEARCH}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/histories/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_HISTORY_SEARCH)
    public ResponseEntity<ResultResponse> getAllItemHistories(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                              @Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllItemHistories(itemId, search)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_NOTE_AND_ATTACHMENT}
     *
     * @param itemId     {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note       {@value ConstantsDoc#FIELD_ACTIVE_NOTES}
     * @param attachment {@value ConstantsDoc#FIELD_ACTIVE_ATTACHMENTS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/notesAttachs/all/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_NOTE_AND_ATTACHMENT)
    public ResponseEntity<ResultResponse> getAllItemNotesAttachs(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_JCRUUID) String itemId,
                                                                 @Parameter(description = ConstantsDoc.FIELD_ACTIVE_NOTES, required = true) @RequestHeader(ConstantsParameters.NOTE) Boolean note,
                                                                 @Parameter(description = ConstantsDoc.FIELD_ACTIVE_ATTACHMENTS, required = true) @RequestHeader(ConstantsParameters.ATTACHMENT) Boolean attachment,
                                                                 @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader(ConstantsParameters.COLLECTION_NAME) String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllItemNotesAttachs(itemId, note, attachment, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_NOTE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note   {@value ConstantsDoc#FIELD_NOTE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/notes/")
    @Operation(description = ConstantsDoc.METHOD_POST_ITEM_NOTE)
    public ResponseEntity<ResultResponse> createItemNote(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_JCRUUID) String itemId,
                                                         @Parameter(description = ConstantsDoc.FIELD_NOTE, required = true) @RequestBody Object note,
                                                         @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader(ConstantsParameters.COLLECTION_NAME) String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.createItemNote(itemId, note, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ITEM_NOTE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @param note   {@value ConstantsDoc#FIELD_NOTE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/notes/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ITEM_NOTE)
    public ResponseEntity<ResultResponse> updateItemNote(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_JCRUUID) String itemId,
                                                         // TODO rinominare itemId in noteJcrUUID
                                                         @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.NOTE_ID) String noteId,
                                                         @Parameter(description = ConstantsDoc.FIELD_NOTE, required = true) @RequestBody Object note,
                                                         @Parameter(description = ConstantsDoc.COLLECTION_NAME) @RequestHeader(value = ConstantsParameters.COLLECTION_NAME, required = false) String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.updateItemNote(itemId, noteId, note, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_NOTE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/notes/")
    @Operation(description = ConstantsDoc.METHOD_REMOVE_ASSOCIATION_ITEM_NOTE)
    public ResponseEntity<ResultResponse> deleteItemNote(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_JCRUUID) String itemId,
                                                         // TODO rinominare itemId in noteJcrUUID
                                                         @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.NOTE_ID) String noteId,
                                                         @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader(ConstantsParameters.COLLECTION_NAME) String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemNote(itemId, noteId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_ATTACHMENT}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param file   {@value ConstantsDoc#FIELD_FILE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/attachs/")
    @Operation(description = ConstantsDoc.METHOD_POST_ITEM_ATTACHMENT)
    public ResponseEntity<ResultResponse> saveItemAttach(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_JCRUUID) String itemId,
                                                         @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader(ConstantsParameters.COLLECTION_NAME) String collectionName,
                                                         @Parameter(description = ConstantsDoc.FIELD_FILE, required = true) @RequestPart("file") MultipartFile file) {
        return new ResponseEntity<>(new ResultResponse(null, service.saveItemAttach(itemId, collectionName, file)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_ATTACHMENT}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param itemId {@value ConstantsDoc#FIELD_ATTACHMENT_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/attachs/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ITEM_ATTACHMENT)
    public ResponseEntity<ResultResponse> deleteItemAttach(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_JCRUUID) String itemId,
                                                           // TODO rinominare itemId in attachmentJcrUUID
                                                           @Parameter(description = ConstantsDoc.FIELD_ATTACHMENT_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.NOTE_ID) String attachId,
                                                           @RequestHeader(ConstantsParameters.COLLECTION_NAME) String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemAttach(itemId, attachId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_REFERENCE_SEARCH_PAGED}
     *
     * @param entityType   {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param search       {@value ConstantsDoc#FIELD_FILTERS}
     * @param searchId     {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @param propertyName {@value ConstantsDoc#FIELD_PROPERTY_NAME}
     * @param filters      {@value ConstantsDoc#FIELD_CUSTOM_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/reference/search/")
    @Operation(description = ConstantsDoc.METHOD_GET_REFERENCE_SEARCH_PAGED)
    public ResponseEntity<ResultResponse> findItemsReferenceByFilters(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                                      @Parameter(description = ConstantsDoc.FIELD_SEARCH_ID) @RequestHeader(required = false) String searchId,
                                                                      @Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestHeader(required = false) String search,
                                                                      @Parameter(description = ConstantsDoc.FIELD_PROPERTY_NAME) @RequestHeader() String propertyName,
                                                                      @Parameter(description = ConstantsDoc.FIELD_CUSTOM_FILTERS, required = true) @RequestBody() Object filters) {
        return new ResponseEntity<>(new ResultResponse(null, service.findItemsReferenceByFilters(entityType, filters, searchId, propertyName, search)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_AVAILABLE_VALUES}
     *
     * @param entityType       {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param propertyNameList {@value ConstantsDoc#FIELD_PROPERTY_NAME_LIST}
     * @param itemId           {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/properties/available/values/")
    @Operation(description = ConstantsDoc.METHOD_GET_AVAILABLE_VALUES)
    public ResponseEntity<ResultResponse> findAvailableValuesByFilters(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID) @RequestHeader(required = false) String itemId,
                                                                       @Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                                       @Parameter(description = ConstantsDoc.FIELD_PROPERTY_NAME_LIST, required = true) @RequestHeader() String propertyNameList,
                                                                       @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.findAvailableValuesByFilters(entityType, propertyNameList, itemId, collectionName)), HttpStatus.OK);
    }

    /** Imposta il documento principale dell'item. */
    @TrackTime
    @PutMapping(value = "/assets/principal/")
    @Operation(description = "Set the main document of the item")
    public ResponseEntity<ResultResponse> setPrincipalAsset(HttpServletRequest request, @RequestHeader() String itemId,
                                                            @RequestHeader() String assetId,
                                                            @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.setPrincipalAsset(itemId, assetId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_LOCK}
     *
     * @param assetId {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/assets/lock/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_LOCK)
    public ResponseEntity<ResultResponse> lockAsset(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetId,
                                                    @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.lockAsset(assetId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_UNLOCK}
     *
     * @param assetId {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/assets/unlock/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_UNLOCK)
    public ResponseEntity<ResultResponse> unlockAsset(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetId,
                                                      @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.unlockAsset(assetId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_DOWNLOAD}
     *
     * @param itemId  {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param version {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/files/download/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_DOWNLOAD)
    public ResponseEntity<byte[]> downloadFile(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String itemId,
                                               @Parameter(description = ConstantsDoc.FIELD_ASSET_VERSION) @RequestHeader(required = false) String version) {

        FileDTO fileDTO = service.downloadFile(itemId, version);
        if (fileDTO != null) {
            try {
                HttpHeaders responseHeaders = new HttpHeaders();
                responseHeaders.set("charset", "utf-8");
                responseHeaders.setContentType(MediaType.APPLICATION_OCTET_STREAM);
                responseHeaders.setContentLength(fileDTO.getFileContent().length);
                responseHeaders.set("Content-disposition", "attachment; filename=" + fileDTO.getName() + "." + fileDTO.getExtension());
                return new ResponseEntity<>(fileDTO.getFileContent(), responseHeaders, HttpStatus.OK);
            } catch (Exception e) {
                throw new NotFoundException();
            }
        }
        throw new NotFoundException();

    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_PREVIEW}
     * <p>
     * Same retrieval path (and therefore same permissions) used by the download endpoint,
     * but the content is served inline with its real media type so the client can render
     * images and PDFs instead of the reduced thumbnail.
     *
     * @param itemId  {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param version {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/files/preview/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_PREVIEW)
    public ResponseEntity<byte[]> previewFile(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String itemId,
                                              @Parameter(description = ConstantsDoc.FIELD_ASSET_VERSION) @RequestHeader(required = false) String version) {

        FileDTO fileDTO = service.downloadFile(itemId, version);
        if (fileDTO == null || fileDTO.getFileContent() == null) {
            throw new NotFoundException();
        }

        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.setContentType(Utils.resolveInlineMediaType(fileDTO.getExtension()));
        responseHeaders.setContentLength(fileDTO.getFileContent().length);
        responseHeaders.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + Utils.buildFileName(fileDTO.getName(), fileDTO.getExtension()) + "\"");
        // The preview must never be cached by intermediaries: content depends on the caller permissions.
        responseHeaders.setCacheControl("private, no-store");
        return new ResponseEntity<>(fileDTO.getFileContent(), responseHeaders, HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_MULTI_DOWNLOAD}
     *
     * @param itemIdList {@value ConstantsDoc#FIELD_ASSET_JCR_UUID_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/files/download/multi/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_MULTI_DOWNLOAD)
    public ResponseEntity<byte[]> downloadMultiFile(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID_LIST, required = true) @RequestHeader() String itemIdList) {

        FileDTO fileDTO = service.downloadMultiFile(itemIdList);
        if (fileDTO != null) {
            try {
                HttpHeaders responseHeaders = new HttpHeaders();
                responseHeaders.set("charset", "utf-8");
                responseHeaders.setContentType(MediaType.APPLICATION_OCTET_STREAM);
                responseHeaders.setContentLength(fileDTO.getFileContent().length);
                responseHeaders.set("Content-disposition", "attachment; filename=" + fileDTO.getName() + "." + fileDTO.getExtension());
                return new ResponseEntity<>(fileDTO.getFileContent(), responseHeaders, HttpStatus.OK);
            } catch (Exception e) {
                throw new NotFoundException();
            }
        }
        throw new NotFoundException();
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET}
     *
     * @param itemId  {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetId {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/assets/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ASSET)
    public ResponseEntity<ResultResponse> deleteItemAsset(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                          @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetId,
                                                          @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemAsset(itemId, assetId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_MULTI_ASSET}
     *
     * @param itemId      {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetIdList {@value ConstantsDoc#FIELD_ASSET_JCR_UUID_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/assets/multi/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_MULTI_ASSET)
    public ResponseEntity<ResultResponse> deleteItemAssetsMulti(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                                @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID_LIST, required = true) @RequestHeader() String assetIdList,
                                                                @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemAssetsMulti(itemId, assetIdList, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET_VERSION}
     *
     * @param version {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetId {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/assets/version/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ASSET_VERSION)
    public ResponseEntity<ResultResponse> deleteItemAssetVersion(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ASSET_VERSION, required = true) @RequestHeader() String version,
                                                                 @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetId,
                                                                 @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemAssetVersion(version, assetId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_RESTORE_ASSET_VERSION}
     *
     * @param version      {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetId      {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param increaseType {@value ConstantsDoc#FIELD_INCREASE_TYPE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/assets/restore/version/")
    @Operation(description = ConstantsDoc.METHOD_RESTORE_ASSET_VERSION)
    public ResponseEntity<ResultResponse> restoreItemAssetVersion(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ASSET_VERSION, required = true) @RequestHeader() String version,
                                                                  @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetId,
                                                                  @Parameter(description = ConstantsDoc.FIELD_INCREASE_TYPE, required = true) @RequestHeader() String increaseType,
                                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.restoreItemAssetVersion(version, assetId, increaseType, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_ASSET_VERSION}
     *
     * @param assetId      {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param increaseType {@value ConstantsDoc#FIELD_INCREASE_TYPE}
     * @param file         {@value ConstantsDoc#FIELD_FILE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/assets/update/version/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_ASSET_VERSION)
    public ResponseEntity<ResultResponse> updateItemAssetVersion(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetId,
                                                                 @Parameter(description = ConstantsDoc.FIELD_INCREASE_TYPE, required = true) @RequestHeader() String increaseType,
                                                                 @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName,
                                                                 @Parameter(description = ConstantsDoc.FIELD_FILE, required = true) @RequestBody MultipartFile file) {
        return new ResponseEntity<>(new ResultResponse(null, service.updateItemAssetVersion(assetId, increaseType, file, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_ITEM_ASSET}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/assets/all/")
    @Operation(description = ConstantsDoc.METHOD_GET_ALL_ITEM_ASSET)
    public ResponseEntity<ResultResponse> getAllItemAssets(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                           @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllItemAssets(itemId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_RELATED_ITEMS}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/relatedItems/")
    @Operation(description = ConstantsDoc.METHOD_GET_RELATED_ITEMS)
    public ResponseEntity<ResultResponse> relatedItems(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                       @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.relatedItems(itemId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADD_ITEM_FAVORITE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/favorites/")
    @Operation(description = ConstantsDoc.METHOD_ADD_ITEM_FAVORITE)
    public ResponseEntity<ResultResponse> saveItemUserProfileFavorite(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                                      @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.addFavorite(itemId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_FAVORITE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/favorites/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ITEM_FAVORITE)
    public ResponseEntity<ResultResponse> deleteItemUserProfileFavorite(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                                        @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.removeFavorite(itemId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_COLLABORATORS}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/collaborators/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_COLLABORATORS)
    public ResponseEntity<ResultResponse> getItemCollaborators(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                               @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.getCollaborators(itemId, collectionName)), HttpStatus.OK);
    }

    /**
     * Profili con cui l'item può essere condiviso.
     */
    @TrackTime
    @GetMapping(value = "/collaborators/profiles/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_COLLABORATORS)
    public ResponseEntity<ResultResponse> getItemShareableProfiles(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                                   @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.getShareableProfiles(itemId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADD_ITEM_COLLABORATORS}
     *
     * @param itemId        {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param profileIdList {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID_LIST}
     * @param permission    {@value ConstantsDoc#FIELD_COLLABORATOR_PERMISSION}
     * @param notify        {@value ConstantsDoc#FIELD_COLLABORATOR_NOTIFY}
     * @param text          {@value ConstantsDoc#FIELD_COLLABORATOR_TEXT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/collaborators/")
    @Operation(description = ConstantsDoc.METHOD_ADD_ITEM_COLLABORATORS)
    public ResponseEntity<ResultResponse> addItemCollaborators(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                               @Parameter(description = ConstantsDoc.FIELD_PROFILE_JCR_UUID_LIST, required = true) @RequestHeader() String profileIdList,
                                                               @Parameter(description = ConstantsDoc.FIELD_COLLABORATOR_PERMISSION, required = true) @RequestHeader() String permission,
                                                               @Parameter(description = ConstantsDoc.FIELD_COLLABORATOR_NOTIFY, required = true) @RequestHeader() Boolean notify,
                                                               @Parameter(description = ConstantsDoc.FIELD_COLLABORATOR_TEXT) @RequestHeader(required = false) String text,
                                                               @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.addCollaborator(itemId, profileIdList, permission, notify, text, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_COLLABORATOR}
     *
     * @param itemId       {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param structuredId {@value ConstantsDoc#FIELD_STRUCTURED_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/collaborators/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ITEM_COLLABORATOR)
    public ResponseEntity<ResultResponse> removeItemCollaborators(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                                  @Parameter(description = ConstantsDoc.FIELD_STRUCTURED_JCR_UUID, required = true) @RequestHeader() String structuredId,
                                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(new ResultResponse(null, service.removeCollaborator(itemId, structuredId, collectionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_RULE}
     *
     * @param ruleDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/rules/")
    @Operation(description = ConstantsDoc.METHOD_EXECUTE_RULE)
    public ResponseEntity<ResultResponse> executeRule(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody() Object ruleDTO) {
        return new ResponseEntity<>(new ResultResponse(null, service.executeRule(ruleDTO)), HttpStatus.OK);

    }

    /**
     * {@value ConstantsDoc#METHOD_UPLOAD_TEMPORARY_FILE}
     *
     * @param file {@value ConstantsDoc#FIELD_FILE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/assets/upload/")
    @Operation(description = ConstantsDoc.METHOD_UPLOAD_TEMPORARY_FILE)
    public ResponseEntity<ResultResponse> uploadFile(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_FILE, required = true) @RequestParam("file") MultipartFile file) {
        return new ResponseEntity<>(new ResultResponse(null, service.uploadFile(file)), HttpStatus.OK);
    }

}
