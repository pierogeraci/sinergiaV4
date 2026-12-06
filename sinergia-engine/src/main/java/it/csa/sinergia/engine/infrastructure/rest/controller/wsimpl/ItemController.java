package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase;
import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.ItemHierarchyRepairResult;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.BreadcrumbEntryDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyContentTypeDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyCreationOptionDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyNodeDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyPageDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.InfoDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.RelatedItem;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.SearchDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;
import org.springframework.web.bind.annotation.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ITEM_NOT_FOUND_ERROR_CODE;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.*;

@Slf4j
@RestController
@RequestMapping("/ws-impl")
@Tag(name = "Item Controller", description = "Gestione degli Item e delle relative operazioni")
@RequiredArgsConstructor
public class ItemController {

    private final ItemUseCase itemUseCase;
    private final ItemHierarchyMoveUseCase itemHierarchyMoveUseCase;
    private final ItemDocumentMapper itemDocumentMapper;
    /** Non nel costruttore: i test costruiscono il controller a mano; assente = nessun riallineamento. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private it.csa.sinergia.engine.domain.service.ItemWorkflowReconciler workflowReconciler;

    @PostMapping("/item/search/paged")
    @Operation(summary = "Salva query paginata", description = "Salva una ricerca con paginazione")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Query salvata", content = @Content(schema = @Schema(implementation = LinkedHashMap.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Object search(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam(required = false) String collectionName,
            @RequestBody SearchCriteriaDTO criteria) throws CloneNotSupportedException {
        // If entityList is not provided in the body, fall back to collectionName query param
        if ((criteria.getEntityList() == null || criteria.getEntityList().isEmpty()) && collectionName != null && !collectionName.isBlank()) {
            criteria.setEntityList(new ArrayList<>(List.of(collectionName)));
        }
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        if (criteria.isCountOnly()) {
            if (criteria.getCountScope() == SearchCriteriaDTO.CountScope.SEARCH) {
                return itemUseCase.countSearchItemsByEntity(criteria, tenantId, currentUserInfo);
            }
            return itemUseCase.countRecentItemsByEntity(criteria, tenantId, currentUserInfo);
        }
        try {
            return itemUseCase.search(criteria, tenantId, currentUserInfo);
        } catch (IllegalArgumentException e) {
            if (criteria.getLookupContext() == null) throw e;
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }

    @GetMapping("/search/weakReference")
    @Operation(summary = "Esegui query weak reference", description = "Esegue una ricerca per riferimento debole su un'entità")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Ricerca eseguita con successo", content = @Content(schema = @Schema(implementation = SearchDTO.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<ItemDTO> searchWeakreferencePagedGet(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String entityType,
            @RequestParam String propertyName,
            @RequestParam String charactersToSearch,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String cursor,
            jakarta.servlet.http.HttpServletResponse response) {
        try {
            var page = itemUseCase.searchWeakreferencePage(entityType, propertyName, charactersToSearch, tenantId,
                    createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser),
                    it.csa.sinergia.engine.domain.utils.LookupFilters.parse(List.of()), limit, cursor);
            response.setHeader("X-Lookup-Last-Page", Boolean.toString(page.lastPage()));
            if (page.cursor() != null) response.setHeader("X-Lookup-Cursor", page.cursor());
            return page.items();
        } catch (IllegalArgumentException e) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }

    // Java callers retain the legacy list convenience API; HTTP callers can continue via headers.
    public List<ItemDTO> searchWeakreference(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String entityType,
            @RequestParam String propertyName,
            @RequestParam String charactersToSearch) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        try {
            return itemUseCase.searchWeakreference(entityType, propertyName, charactersToSearch, tenantId, currentUserInfo);
        } catch (IllegalArgumentException e) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }

    @PostMapping("/search/weakReference")
    public SearchDTO searchWeakreferenceForClient(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String entityType,
            @RequestParam String propertyName,
            @RequestParam(defaultValue = "") String charactersToSearch,
            @RequestBody(required = false) Map<String, Object> body) {
        it.csa.sinergia.engine.domain.model.search.LookupPage page;
        try {
            if (body != null && body.keySet().stream().anyMatch(key -> !java.util.Set.of("filters", "limit", "cursor").contains(key)))
                throw new IllegalArgumentException("Unknown lookup request field");
            Object filters = body == null || !body.containsKey("filters") ? List.of() : body.get("filters");
            var expression = it.csa.sinergia.engine.domain.utils.LookupFilters.parse(filters);
            int limit = it.csa.sinergia.engine.domain.utils.LookupPaging.limit(body == null ? null : body.get("limit"));
            Object cursor = body == null ? null : body.get("cursor");
            if (cursor != null && !(cursor instanceof String)) throw new IllegalArgumentException("Invalid lookup cursor");
            page = itemUseCase.searchWeakreferencePage(entityType, propertyName, charactersToSearch,
                    tenantId, createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser),
                    expression, limit, (String) cursor);
        } catch (IllegalArgumentException e) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
        List<Object> rows = new java.util.ArrayList<>();
        for (ItemDTO item : page.items()) {
            Map<String, Object> row = new java.util.LinkedHashMap<>(item.getData());
            row.put("jcrUUID", item.getData().get("itemId"));
            row.put("itemId", item.getData().get("itemId"));
            row.put("entityName", item.getEntityName());
            row.put("repr", Map.of("it", item.getTitle() == null ? "" : item.getTitle(),
                    "en", item.getTitle() == null ? "" : item.getTitle()));
            rows.add(row);
        }
        // searchId is the existing Client continuation slot; no server-side search session is needed.
        return new SearchDTO(rows, page.lastPage(), page.cursor());
    }

    @GetMapping("/entity/creatable/{entityType}")
    public boolean isEntityCreatable(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String entityType) {
        ItemDTO draft;
        try {
            draft = itemUseCase.getNewEntityCustom(entityType, null, null, null, null,
                    tenantId, createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser));
        } catch (ResourceNotFoundBusinessException e) {
            // Workflow, nodo Start o policy non risolvibili: l'entità non è creabile (fail-closed).
            log.warn("Entità '{}' non creabile: {}", entityType, e.getMessage());
            return false;
        }
        return draft.getActions() != null && draft.getActions().stream()
                .anyMatch(action -> "Salva".equalsIgnoreCase(String.valueOf(action.getActionType())));
    }

    @GetMapping("/item/related")
    @Operation(summary = "Item correlati", description = "Recupera gli item correlati all'item specificato")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Item correlati ottenuti", content = @Content(schema = @Schema(implementation = List.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<RelatedItem> getRelatedItems(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam String itemId,
            @RequestParam String collectionName) {
        return itemUseCase.getRelatedItems(itemId, tenantId, collectionName);
    }

    @GetMapping("/item/properties/available/values")
    @Operation(summary = "Valori disponibili proprietà", description = "Recupera i valori disponibili per una lista di proprietà")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Valori disponibili ottenuti", content = @Content(schema = @Schema(implementation = LinkedHashMap.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public LinkedHashMap<String, List<Object>> getPropertiesAvailableValues(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String entityType,
            @RequestParam String propertyNameList,
            @RequestParam(required = false) String itemId,
            @RequestParam String collectionName) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getPropertiesAvailableValues(entityType, propertyNameList.split(","), itemId, tenantId, collectionName, currentUserInfo);
    }

    @GetMapping("/entitiesForLog/{entityId}")
    @Operation(summary = "Recupera entità per log", description = "Restituisce l'entità per visualizzazione nel log")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Entità recuperata con successo", content = @Content(schema = @Schema)), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Object getEntityForLog(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @PathVariable("entityId") String entityId,
            @RequestParam String collectionName) {
        return itemUseCase.getEntityForLog(entityId, collectionName, tenantId);
    }

    @GetMapping("/entitiesCustom/{itemId}")
    @Operation(summary = "Recupera entità personalizzata per ID", description = "Recupera un'entità personalizzata tramite il suo ID e collection name")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Entità recuperata con successo", content = @Content(schema = @Schema(implementation = ItemDTO.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public ItemDTO getEntityCustomById(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String itemId,
            @RequestParam String collectionName) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        // Aprire un item lo riallinea a KIE (timer, segnali, rami paralleli avanzati senza passare dal Client).
        if (workflowReconciler != null && ObjectId.isValid(itemId)) {
            workflowReconciler.reconcileOnRead(new ObjectId(itemId), collectionName, tenantId);
        }
        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setEntityList(new ArrayList<>(List.of(collectionName)));
        criteria.setPageNumber(0);
        criteria.setPageSize(1);
        SearchFilter idFilter = new SearchFilter();
        idFilter.setFieldName("_id");
        idFilter.setOperationType(SearchOperationType.EQ);
        idFilter.setLogicalCondition(SearchLogicalCondition.AND);
        idFilter.setValue(new ObjectId(itemId));
        criteria.setFilters(new ArrayList<>(List.of(idFilter)));
        List<ItemDTO> items = itemUseCase.search(criteria, tenantId, currentUserInfo);
        if (items == null || items.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Item not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        return items.get(0);
    }

    @GetMapping("/entitiesCustomList/profile")
    @Operation(summary = "Recupera entità personalizzate", description = "Restituisce la lista delle entità personalizzate del profilo")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Entità recuperate con successo", content = @Content(schema = @Schema(implementation = LinkedHashMap.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<LinkedHashMap<String, Object>> getAllCustomEntitiesForProfile(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getAllCustomEntitiesForProfile(currentUserInfo, tenantId);
    }

    @GetMapping("/entities/searchable/profile")
    @Operation(summary = "Recupera entità ricercabili", description = "Restituisce le entità ricercabili autorizzate per il profilo")
    public List<LinkedHashMap<String, Object>> getAllSearchableEntitiesForProfile(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getAllSearchableEntitiesForProfile(currentUserInfo, tenantId);
    }

    @GetMapping("/entities/reference-search/profile")
    @Operation(summary = "Entità referenziabili nella ricerca",
            description = "Destinazioni correnti pubblicate e ricercabili autorizzate, collegate da entità ricercabili del profilo")
    public List<LinkedHashMap<String, Object>> getReferenceSearchEntitiesForProfile(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser) {
        return itemUseCase.getReferenceSearchEntitiesForProfile(
                createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser), tenantId);
    }

    @GetMapping("/entitiesCustom/new/{entityType}")
    @Operation(summary = "Crea nuova entità personalizzata", description = "Crea una nuova entità personalizzata del tipo specificato")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Entità personalizzata creata con successo", content = @Content(schema = @Schema(implementation = ItemDTO.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public ItemDTO getNewEntityCustom(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String entityType,
            @RequestParam(required = false) String containerId,
            @RequestParam(required = false) String itemIdOrigin,
            @RequestParam(required = false) String textOrigin,
            @RequestParam(required = false) String parentId) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getNewEntityCustom(entityType, containerId, itemIdOrigin, textOrigin, parentId, tenantId, currentUserInfo);
    }

    @DeleteMapping("/contained")
    @Operation(summary = "Elimina entità contenuta", description = "Elimina un'entità contenuta dato il containerId e l'itemId")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Entità eliminata con successo", content = @Content(schema = @Schema(implementation = Boolean.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Boolean deleteContainedEntity(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam String containerId,
            @RequestParam String itemId,
            @RequestParam String collectionName) {
        return itemUseCase.deleteContainedEntity(containerId, itemId, tenantId, collectionName);
    }

    @GetMapping("/item/hierarchy/children/{parentId}")
    @Operation(summary = "Figli diretti", description = "Restituisce i figli diretti di un item nella gerarchia a cartelle")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Figli diretti ottenuti", content = @Content(schema = @Schema(implementation = List.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<HierarchyNodeDTO> getChildren(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String parentId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "50") int pageSize) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getChildren(parentId, tenantId, currentUserInfo, pageNumber, pageSize);
    }

    @GetMapping("/item/hierarchy/roots/{entityName}")
    @Operation(summary = "Radici della gerarchia", description = "Restituisce gli item di primo livello (senza padre) di una entità cartella, punto di ingresso dell'albero")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Radici ottenute", content = @Content(schema = @Schema(implementation = List.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<HierarchyNodeDTO> getRoots(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String entityName,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "50") int pageSize) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getRoots(entityName, tenantId, currentUserInfo, pageNumber, pageSize);
    }

    @GetMapping("/item/hierarchy/childrenPage/{parentId}")
    @Operation(summary = "Pagina di figli diretti", description = "Figli diretti di un item, con l'indicazione esplicita di altre pagine (calcolata prima del filtro di visibilità)")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Pagina ottenuta", content = @Content(schema = @Schema(implementation = HierarchyPageDTO.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public HierarchyPageDTO getChildrenPage(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String parentId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "50") int pageSize) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getChildrenPage(parentId, tenantId, currentUserInfo, pageNumber, pageSize);
    }

    @PostMapping("/item/hierarchy/rootsPages")
    @Operation(summary = "Radici di più entità cartella", description = "Una pagina di radici per ogni entità cartella richiesta, in una sola chiamata, con l'indicazione esplicita di altre pagine")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Pagine ottenute", content = @Content(schema = @Schema(implementation = Map.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Map<String, HierarchyPageDTO> getRootsPages(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestBody List<String> entityNames,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "50") int pageSize) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getRootsPages(entityNames, tenantId, currentUserInfo, pageNumber, pageSize);
    }

    @GetMapping("/item/hierarchy/subtree/{nodeId}")
    @Operation(summary = "Sottoalbero", description = "Restituisce l'intero sottoalbero radicato in un item della gerarchia a cartelle")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Sottoalbero ottenuto", content = @Content(schema = @Schema(implementation = List.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<HierarchyNodeDTO> getSubtree(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String nodeId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "50") int pageSize) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getSubtree(nodeId, tenantId, currentUserInfo, pageNumber, pageSize);
    }

    @GetMapping("/item/hierarchy/creationOptions/{parentId}")
    @Operation(summary = "Opzioni di creazione", description = "Restituisce i tipi di entità che l'utente corrente può creare come figli diretti di un item nella gerarchia a cartelle")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Opzioni di creazione ottenute", content = @Content(schema = @Schema(implementation = List.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<HierarchyCreationOptionDTO> getHierarchyCreationOptions(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String parentId) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getHierarchyCreationOptions(parentId, tenantId, currentUserInfo);
    }

    @GetMapping("/item/hierarchy/contentTypes/{parentId}")
    @Operation(summary = "Tipi di contenuto presenti", description = "Restituisce i tipi di entità effettivamente presenti (con conteggio) fra i figli diretti di una cartella, per il pannello Filtri della vista a cartelle")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Tipi di contenuto ottenuti", content = @Content(schema = @Schema(implementation = List.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<HierarchyContentTypeDTO> getHierarchyContentTypes(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String parentId) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getHierarchyContentTypes(parentId, tenantId, currentUserInfo);
    }

    @PostMapping("/item/hierarchy/childCounts")
    @Operation(summary = "Conteggio figli di più cartelle", description = "Restituisce, per ogni cartella richiesta, i tipi di entità presenti fra i figli diretti visibili con il relativo conteggio, in una sola richiesta")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Conteggi ottenuti", content = @Content(schema = @Schema(implementation = Map.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Map<String, List<HierarchyContentTypeDTO>> getHierarchyChildCounts(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestBody List<String> parentIds) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getHierarchyChildCounts(parentIds, tenantId, currentUserInfo);
    }

    @GetMapping("/item/hierarchy/breadcrumb/{itemId}")
    @Operation(summary = "Breadcrumb", description = "Restituisce il percorso dalla radice all'item, con i titoli risolti in ordine")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Breadcrumb ottenuto", content = @Content(schema = @Schema(implementation = List.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<BreadcrumbEntryDTO> getBreadcrumb(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String itemId) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getBreadcrumb(itemId, tenantId, currentUserInfo);
    }

    @GetMapping("/item/hierarchy/linkedFolders/{itemId}")
    @Operation(summary = "Presente anche in", description = "Restituisce le cartelle collegate all'item (esclusa la principale) che il profilo corrente può vedere")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Cartelle collegate ottenute", content = @Content(schema = @Schema(implementation = List.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<HierarchyNodeDTO> getLinkedFolders(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String itemId) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemUseCase.getLinkedFolders(itemId, tenantId, currentUserInfo);
    }

    @PostMapping("/item/hierarchy/move/{itemId}")
    @Operation(summary = "Sposta un item", description = "Cambia il padre di un item nella gerarchia a cartelle e riallinea l'intero sottoalbero. Senza newParentId, sposta l'item alla radice.")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Item spostato", content = @Content(schema = @Schema(implementation = ItemDTO.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public ItemDTO moveItem(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String itemId,
            @RequestParam(required = false) String newParentId) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        Item moved = itemHierarchyMoveUseCase.moveItem(itemId, newParentId, tenantId, currentUserInfo);
        return moved.getItemDTO();
    }

    @PostMapping("/item/hierarchy/links/{itemId}")
    @Operation(summary = "Collega un item a una cartella", description = "Aggiunge una cartella collegata a un item non cartella, senza cambiare il padre principale. Idempotente.")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Item collegato", content = @Content(schema = @Schema(implementation = ItemDTO.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public ItemDTO linkItemToFolder(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String itemId,
            @RequestParam String folderId) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemHierarchyMoveUseCase.linkItemToFolder(itemId, folderId, tenantId, currentUserInfo).getItemDTO();
    }

    @DeleteMapping("/item/hierarchy/links/{itemId}")
    @Operation(summary = "Scollega un item da una cartella", description = "Rimuove una cartella collegata da un item. Idempotente.")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Item scollegato", content = @Content(schema = @Schema(implementation = ItemDTO.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public ItemDTO unlinkItemFromFolder(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String itemId,
            @RequestParam String folderId) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemHierarchyMoveUseCase.unlinkItemFromFolder(itemId, folderId, tenantId, currentUserInfo).getItemDTO();
    }

    @PostMapping("/item/hierarchy/repair")
    @Operation(summary = "Ripara le catene della gerarchia", description = "Ricalcola sinergiaAncestors di ogni item dalla catena sinergiaParentId; idempotente, da usare dopo un'operazione interrotta o dati corrotti manualmente")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Riparazione completata", content = @Content(schema = @Schema(implementation = ItemHierarchyRepairResult.class)))})
    public ItemHierarchyRepairResult repairHierarchy(@RequestHeader(X_TENANT_ID) String tenantId) {
        return itemHierarchyMoveUseCase.repairHierarchyChains(tenantId);
    }

    @DeleteMapping("/item/hierarchy/{itemId}")
    @Operation(summary = "Cancella un item della gerarchia", description = "Cancella logicamente un item; senza cascade=true viene respinta se l'item ha ancora figli, con cascade=true cancella l'intero sottoalbero")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Item cancellato", content = @Content(schema = @Schema(implementation = Integer.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public int deleteItemHierarchy(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String itemId,
            @RequestParam(defaultValue = "false") boolean cascade) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return itemHierarchyMoveUseCase.deleteItemHierarchy(itemId, cascade, tenantId, currentUserInfo);
    }

    @GetMapping("/auth/info")
    @Operation(summary = "Recupera le info del progfilo", description = "Recupera le info del progfilo specificato")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Info recuperate con successo", content = @Content(schema = @Schema(implementation = InfoDTO.class))), @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public InfoDTO getInfo(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_USERID) String currentUserId) {
        return itemUseCase.getInfo(currentUserId, tenantId);
    }

    //todo da centralizzare
    public static Map<String, Object> createCurrentUserInfo(String currentGroup, String currentRole, String currentProfile, String currentUser) {
        Map<String, Object> currentUserInfo = new HashMap<>();
        currentUserInfo.put(CURRENT_GROUP, currentGroup);
        currentUserInfo.put(CURRENT_ROLE, currentRole);
        currentUserInfo.put(CURRENT_PROFILE, currentProfile);
        currentUserInfo.put(CURRENT_USER, currentUser);
        return currentUserInfo;
    }

}
