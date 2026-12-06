package it.csa.sinergia.engine.domain.service;

import io.micrometer.common.util.StringUtils;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.ItemTitleResolver;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.GroupedItemVisibilityCount;
import it.csa.sinergia.engine.domain.model.search.ItemVisibilityCount;
import it.csa.sinergia.engine.domain.model.search.LookupPage;
import it.csa.sinergia.engine.domain.model.search.SearchSortOrder;
import it.csa.sinergia.engine.domain.model.search.LookupFilterExpression;
import it.csa.sinergia.engine.domain.model.search.SearchSortDirection;
import it.csa.sinergia.engine.domain.utils.LookupPaging;
import it.csa.sinergia.engine.domain.utils.StartNodePolicyResolver;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.domain.model.search.SearchType;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;

import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyOption.RULE;
import static it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyOption.STRING;
import static it.csa.sinergia.engine.domain.model.SinergiaEntity.SinergiaEntityStatus.PUBLISHED;
import static it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyType.WEAKREFERENCE;
import static it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyWidget.AUTOCOMPLETE;
import static it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyWidget.COMBOBOX;
import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND;
import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND_MANDATORY;
import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.OR_GROUPED;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.CONTAINS;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.EQ;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.IN;
import static it.csa.sinergia.engine.domain.model.search.SearchType.ZOON_GENERAL_SEARCH;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import it.csa.sinergia.engine.domain.utils.ItemCollaborators;
import it.csa.sinergia.engine.domain.utils.PolicyReferences;
import static it.csa.sinergia.engine.domain.utils.ConstResponse.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

@RequiredArgsConstructor
@Slf4j
public class ItemService implements ItemUseCase {

    private static final class SearchMatchContext {
        private final Set<ObjectId> tagMatchedItemIds = new HashSet<>();
        private final Set<ObjectId> assetMatchedItemIds = new HashSet<>();
        private final Map<String, List<SearchMatchFieldLabels.Field>> searchableFieldsByEntity = new HashMap<>();
        private List<String> queryTerms = List.of();
        /** Istanze con un tag il cui nome contiene il termine: una sola lettura per termine. */
        private final Map<String, Set<ObjectId>> tagIdsByTerm = new HashMap<>();
        /** Vincolo della ricerca per referenza, risolto una sola volta per richiesta. */
        private ReferenceConstraint reference;
    }

    /** Destinazione scelta, suoi antenati correnti e identificativi delle istanze visibili. */
    private record ReferenceConstraint(String destination, Set<String> ancestors, List<String> targetIds) { }

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final RuleUseCase ruleUseCase;
    private final SinergiaSDKUseCase sinergiaSDKUseCase;
    private final ItemDocumentMapper itemDocumentMapper;
    private final ProfileManagementInterface profileManagementInterface;
    private final RoleManagementInterface roleManagementInterface;
    private final SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase;
    private final GroupManagementInterface groupManagementInterface;
    private final UserManagementInterface userManagementInterface;
    private final SinergiaPolicyUseCase zoonPolicyUseCase;
    private final SinergiaPropertyUseCase zoonPropertyUseCase;

    /**
     * Esito grezzo della paginazione di una ricerca, prima del post-filtro ACE: vero se almeno
     * una collection ha restituito una pagina piena, quindi può avere altre pagine. Una pagina
     * filtrata vuota o corta non dice nulla sulle successive; questa informazione sì.
     */
    private static final class RawPageInfo {
        private boolean anyFullPage;
    }

    @Override
    public List<ItemDTO> search(SearchCriteriaDTO searchCriteriaDTO, String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException {
        return search(searchCriteriaDTO, tenantId, currentUserInfo, null);
    }

    private List<ItemDTO> search(SearchCriteriaDTO searchCriteriaDTO, String tenantId, Map<String, Object> currentUserInfo,
                                 RawPageInfo rawPageInfo) throws CloneNotSupportedException {
        return search(searchCriteriaDTO, tenantId, currentUserInfo, rawPageInfo, false);
    }

    private List<ItemDTO> search(SearchCriteriaDTO searchCriteriaDTO, String tenantId, Map<String, Object> currentUserInfo,
                                 RawPageInfo rawPageInfo, boolean strictBreadcrumbAccess) throws CloneNotSupportedException {
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        if (searchCriteriaDTO.getLookupContext() != null) {
            return searchAdvancedLookup(searchCriteriaDTO, tenantId, currentUserInfo);
        }

        SearchCriteria criteria = new SearchCriteria(searchCriteriaDTO);
        List<SearchFilter> filters = criteria.getFilters();
        List<String> entityList = searchCriteriaDTO.getEntityList();

        // Gerarchia a cartelle: il filtro virtuale sinergiaParentSearch restringe la ricerca al
        // contenuto diretto di una cartella. Il contenuto è cross-entità, quindi la lista di
        // entità richiesta dal chiamante viene sostituita con quelle candidate della gerarchia.
        ObjectId parentSearchId = extractParentSearchFilter(filters);
        if (parentSearchId != null) {
            // Il contenuto di una cartella è: item che l'hanno come padre principale OPPURE
            // item collegati (sinergiaLinkedFolderIds). Il gruppo va fra le restrizioni
            // obbligatorie (in $and con tutto il resto) e non fra i filtri AND/OR: il mapper
            // unisce il blocco AND con quello OR del chiamante, quindi un filtro normale sarebbe
            // aggirabile e la cartella mostrerebbe anche item che non le appartengono.
            List<LookupFilterExpression> restrictions = new ArrayList<>(criteria.getLookupRestrictions());
            restrictions.add(folderMembershipExpression(parentSearchId));
            criteria.setLookupRestrictions(List.copyOf(restrictions));
            entityList = narrowHierarchyCandidates(tenantId, resolveHierarchyCandidateEntities(tenantId),
                    folderMembershipDocument(parentSearchId));
        }
        applyFolderScopeFilter(criteria, tenantId, currentUserInfo);

        List<ItemDocument> searchResults = new ArrayList<>();
        SearchMatchContext matchContext = new SearchMatchContext();
        SearchType searchType = searchCriteriaDTO.getSearchType();
        if (searchType == null) {
            searchType = SearchType.NORMAL;
        }
        filters.addAll(searchTypeFilters(searchType, currentUserInfo, tenantId));
        matchContext.reference = resolveReferenceSearchFilter(filters, tenantId, currentUserInfo);
        searchResultsForEntityList(tenantId, entityList, searchResults, criteria, matchContext, rawPageInfo);

        List<ItemDTO> response = new ArrayList<>();


        // Cache: entity name → latest SinergiaEntity; populated lazily to avoid redundant DB lookups.
        // Used to override stored action labels in ItemDocuments with the up-to-date definition.
        Map<String, SinergiaEntity> latestEntityCache = new HashMap<>();

        for (ItemDocument item : searchResults) {

            TaskSummaryDocument taskSummary = item.getTaskSummary();
            if (taskSummary == null) {
                // No workflow state → item is accessible without policy filtering
                ItemDTO dto = mapToItemDTOWithJcrUUID(item, currentUserInfo);
                if (strictBreadcrumbAccess) {
                    SinergiaEntity entity = getLatestEntity(dto.getEntityName(), tenantId, latestEntityCache);
                    List<SinergiaPolicy> policies = entity == null
                            ? List.of() : getCurrentPoliciesForItem(item, entity, tenantId);
                    boolean allowed = !policies.isEmpty()
                            && !zoonPolicyUseCase.getAceListFromPolicyList(policies, currentUserInfo, tenantId).isEmpty();
                    if (!allowed && ItemCollaborators.accessOf(item.getData(), currentProfileId(currentUserInfo)) == null)
                        continue;
                }
                overrideActionsFromLatestEntity(dto, item, tenantId, currentUserInfo, latestEntityCache);
                fillTitleFallback(dto, tenantId, latestEntityCache);
                refreshPermissionsFromLatestEntity(dto, item, tenantId, currentUserInfo, latestEntityCache);
                response.add(dto);
                continue;
            }

            Object entityName = item.getData() != null
                    ? item.getData().get(PROPERTY_ENTITY_NAME)
                    : null;
            SinergiaEntity latestEntity = getLatestEntity(entityName, tenantId, latestEntityCache);
            List<SinergiaPolicy> currentPolicies = latestEntity != null
                    ? getCurrentPoliciesForItem(item, latestEntity, tenantId)
                    : List.of();
            boolean policyGrantsAccess = !currentPolicies.isEmpty()
                    && !zoonPolicyUseCase.getAceListFromPolicyList(
                            currentPolicies, currentUserInfo, tenantId).isEmpty();
            // La condivisione ("Condividi con altri") rende visibile il singolo item al profilo
            // anche quando la policy del nodo corrente non lo prevede.
            if (!policyGrantsAccess && ItemCollaborators.accessOf(item.getData(), currentProfileId(currentUserInfo)) == null) {
                continue;
            }

            ItemDTO dto = mapToItemDTOWithJcrUUID(item, currentUserInfo);
            exposeWorkflowAssignees(dto, item, currentPolicies, tenantId);
            overrideActionsFromLatestEntity(dto, item, tenantId, currentUserInfo, latestEntityCache);
            fillTitleFallback(dto, tenantId, latestEntityCache);
            refreshPermissionsFromLatestEntity(dto, item, tenantId, currentUserInfo, latestEntityCache);
            response.add(dto);
        }

        // Calculate provenance only for the returned, authorized rows. Reuse the property
        // definitions loaded while building the Mongo filters; no per-item database reads.
        List<Pattern> searchPatterns = matchContext.queryTerms.stream()
                .map(term -> Pattern.compile(Pattern.quote(term), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE))
                .toList();
        Set<String> idTerms = matchContext.queryTerms.stream().filter(ObjectId::isValid)
                .map(term -> term.toLowerCase(java.util.Locale.ROOT)).collect(Collectors.toSet());
        Map<String, Map<String, Object>> originalDataById = new HashMap<>();
        for (ItemDocument item : searchResults) {
            if (item.getId() != null) {
                originalDataById.put(item.getId().toHexString(), item.getData());
            }
        }
        Set<String> tagMatchedIds = matchContext.tagMatchedItemIds.stream()
                .map(ObjectId::toHexString).collect(Collectors.toSet());
        for (ItemDTO dto : response) {
            String id = (String) dto.getData().get(PROPERTY_ITEM_ID);
            List<Multilingual> labels = new ArrayList<>(SearchMatchFieldLabels.matchingFields(
                    originalDataById.get(id),
                    dto.getPermissions() != null ? dto.getPermissions().getVisible() : null,
                    matchContext.searchableFieldsByEntity.get(dto.getEntityName()),
                    searchPatterns));
            if (id != null && idTerms.contains(id)) {
                labels.add(new Multilingual("Identificativo", "Identifier"));
            }
            if (tagMatchedIds.contains(id)) {
                labels.add(new Multilingual("Tag"));
            }
            if (id != null && ObjectId.isValid(id)
                    && matchContext.assetMatchedItemIds.contains(new ObjectId(id))) {
                labels.add(new Multilingual("Asset"));
            }
            // Never persist this query-specific value on the item.
            dto.getData().put(PROPERTY_MATCHING_SEARCH, labels);
        }
        return response;
    }

    private List<SearchFilter> searchTypeFilters(SearchType searchType, Map<String, Object> currentUserInfo,
                                                String tenantId) {
        return switch (searchType) {
            case NORMAL -> List.of();
            case MY_ITEMS -> {
                String profileId = currentUserInfo != null
                        ? (String) currentUserInfo.get(CURRENT_PROFILE) : null;
                if (StringUtils.isBlank(profileId)) {
                    throw new IllegalArgumentException("A current profile is required for this search scope");
                }
                yield List.of(SearchFilter.searchFilterMyItems(profileId));
            }
            case FAVORITES -> {
                String profileId = currentUserInfo != null
                        ? (String) currentUserInfo.get(CURRENT_PROFILE) : null;
                if (StringUtils.isBlank(profileId)) {
                    throw new IllegalArgumentException("A current profile is required for this search scope");
                }
                yield List.of(SearchFilter.searchFilterFavorites(profileId));
            }
            case OTHER_ITEMS -> {
                String groupId = currentUserInfo != null
                        ? (String) currentUserInfo.get(CURRENT_GROUP) : null;
                if (StringUtils.isBlank(groupId)) {
                    throw new IllegalArgumentException("A current group is required for this search scope");
                }
                GroupModel group = groupManagementInterface.getGroupById(groupId, tenantId);
                if (group == null) {
                    throw new IllegalArgumentException("The current group is unavailable for this search scope");
                }
                List<String> teamProfileIds = new ArrayList<>();
                if (group.getChildrenRoles() != null) {
                    for (RoleModel roleModel : group.getChildrenRoles()) {
                        String roleId = roleModel.getId();
                        List<SinergiaProfileModel> profiles =
                                profileManagementInterface.getProfileByRoleId(roleId, tenantId);
                        for (SinergiaProfileModel profile : profiles) {
                            teamProfileIds.add(String.valueOf(profile.getId()));
                        }
                    }
                }
                yield List.of(SearchFilter.searchFilterOtherItems(teamProfileIds));
            }
            default -> throw new ResourceNotFoundBusinessException(
                    "SearchType not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        };
    }

    /**
     * Sostituisce le azioni memorizzate nell'ItemDTO (provenienti dall'ItemDocument) con quelle
     * calcolate a partire dalla definizione corrente (ultima versione) dell'entità.
     * Questo è necessario perché i label delle azioni vengono salvati nell'ItemDocument al
     * momento della creazione e non vengono aggiornati automaticamente quando l'entità cambia.
     */
    @Override
    public Map<String, Long> countRecentItemsByEntity(SearchCriteriaDTO request, String tenantId,
                                                      Map<String, Object> currentUserInfo) {
        if (request == null || StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException("Invalid recent-item count request");
        }
        if (request.getLookupContext() != null ||
                (request.getSearchType() != null && request.getSearchType() != SearchType.NORMAL)) {
            throw new IllegalArgumentException("Unsupported recent-item count scope");
        }

        String username = currentUserInfo != null ? (String) currentUserInfo.get(CURRENT_USER) : null;
        List<SearchFilter> filters = request.getFilters() != null ? request.getFilters() : List.of();
        boolean hasCurrentUserFilter = filters.stream().anyMatch(filter ->
                "modificationUser".equals(filter.getFieldName())
                        && filter.getOperationType() == EQ
                        && filter.getLogicalCondition() == AND_MANDATORY
                        && username != null
                        && username.equals(String.valueOf(filter.getValue())));
        boolean hasRecentDateFilter = filters.stream().anyMatch(filter ->
                "modificationDate".equals(filter.getFieldName())
                        && filter.getOperationType() == it.csa.sinergia.engine.domain.model.search.SearchOperationType.GTE
                        && filter.getLogicalCondition() == AND_MANDATORY
                        && filter.getValue() != null);
        if (username == null || filters.size() != 2 || !hasCurrentUserFilter || !hasRecentDateFilter) {
            throw new IllegalArgumentException("Recent-item counts require the authenticated user's date scope");
        }

        List<String> entityNames = requireVisibleCountEntities(request, tenantId, currentUserInfo);
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String entityName : entityNames) {
            counts.put(entityName, countVisibleItems(new SearchCriteria(request), entityName, tenantId, currentUserInfo));
        }
        return counts;
    }

    @Override
    public Map<String, Long> countSearchItemsByEntity(SearchCriteriaDTO request, String tenantId,
                                                      Map<String, Object> currentUserInfo) throws CloneNotSupportedException {
        if (request == null || StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException("Invalid search count request");
        }
        if (request.getLookupContext() != null) {
            throw new IllegalArgumentException("Unsupported search count scope");
        }
        List<SearchFilter> filters = request.getFilters() != null ? request.getFilters() : List.of();
        if (filters.stream().anyMatch(filter -> VIRTUAL_FIELD_PARENT_SEARCH.equals(filter.getFieldName()))) {
            throw new IllegalArgumentException("Folder-scoped counts are not supported by search counts");
        }
        List<String> entityNames = requireVisibleCountEntities(request, tenantId, currentUserInfo);

        SearchType searchType = request.getSearchType() != null ? request.getSearchType() : SearchType.NORMAL;
        List<SearchFilter> scopeFilters = searchTypeFilters(searchType, currentUserInfo, tenantId);
        Map<String, Long> counts = new LinkedHashMap<>();
        SearchCriteria criteria = new SearchCriteria(request).clone();
        criteria.getFilters().addAll(scopeFilters);
        // Same translation as search(): totals and rows must apply the identical folder scope.
        applyFolderScopeFilter(criteria, tenantId, currentUserInfo);
        SearchMatchContext countContext = new SearchMatchContext();
        countContext.reference = resolveReferenceSearchFilter(criteria.getFilters(), tenantId, currentUserInfo);
        // Expand once per request, not once per 500 candidates. No provenance probes or DTOs.
        forEachEntitySearch(tenantId, entityNames, criteria, countContext,
                (entityName, expanded, assetFilters) -> counts.put(entityName,
                        countVisibleItems(expanded, entityName, tenantId, currentUserInfo)));
        return counts;
    }

    private List<String> requireVisibleCountEntities(SearchCriteriaDTO request, String tenantId,
                                                     Map<String, Object> currentUserInfo) {
        List<String> entityNames = request.getEntityList() != null
                ? request.getEntityList().stream().filter(StringUtils::isNotBlank).distinct().toList()
                : List.of();
        if (entityNames.isEmpty()) {
            throw new IllegalArgumentException("At least one entity is required for item counts");
        }
        Set<String> visibleEntityNames = getAllCustomEntitiesForProfile(currentUserInfo, tenantId).stream()
                .map(entity -> entity.get("key"))
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .collect(Collectors.toSet());
        if (!visibleEntityNames.containsAll(entityNames)) {
            throw new IllegalArgumentException("Item count requested for an unavailable entity");
        }
        return entityNames;
    }

    /**
     * Counts the documents matching {@code criteria} in the entity collection that the caller can
     * see, applying the same policy/ACE rule as search() without loading full item documents.
     */
    private long countVisibleItems(SearchCriteria criteria, String entityName, String tenantId,
                                   Map<String, Object> currentUserInfo) {
        SinergiaEntity entity = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
        if (entity == null) {
            throw new IllegalArgumentException("Entity definition not found for item count");
        }
        Map<String, SinergiaEntity> entityCache = new HashMap<>();
        entityCache.put(entityName, entity);
        Map<List<SinergiaPolicy>, Boolean> policyAccessCache = new HashMap<>();
        long visibleCount = 0;
        List<ItemVisibilityCount> deniedGroups = new ArrayList<>();
        for (ItemVisibilityCount group : mongoDbOutputPort.countItemVisibilityGroups(
                criteria, tenantId, entityName + INSTANCES)) {
            if (policyGrantsGroup(group, tenantId, currentUserInfo, entityCache, policyAccessCache)) {
                visibleCount += group.count();
            } else {
                deniedGroups.add(group);
            }
        }
        if (!deniedGroups.isEmpty()) {
            visibleCount += countSharedInDeniedGroups(criteria, entityName, tenantId, currentUserInfo, deniedGroups);
        }
        return visibleCount;
    }

    /**
     * Same decision as search() for every document of one visibility signature: workflow-free
     * documents are visible; otherwise the current policies of the document's entity must grant
     * an ACE. An unknown entity grants nothing (only sharing can still make such items visible).
     */
    private boolean policyGrantsGroup(ItemVisibilityCount group, String tenantId, Map<String, Object> currentUserInfo,
                                      Map<String, SinergiaEntity> entityCache,
                                      Map<List<SinergiaPolicy>, Boolean> policyAccessCache) {
        if (group.workflowFree()) {
            return true;
        }
        // Match search(): resolve the entity from the document, not from the collection.
        SinergiaEntity currentEntity = getLatestEntity(group.entityName(), tenantId, entityCache);
        if (currentEntity == null) {
            return false;
        }
        ItemDocument representative = new ItemDocument();
        TaskSummaryDocument task = new TaskSummaryDocument();
        SinergiaNodeDocument node = new SinergiaNodeDocument();
        node.setPolicyId(group.policyId());
        node.setPolicyName(group.policyName());
        node.setPolicyKey(group.policyKey());
        task.setZoonWorkflowNode(node);
        representative.setTaskSummary(task);
        List<SinergiaPolicy> policies = getCurrentPoliciesForItem(representative, currentEntity, tenantId);
        return !policies.isEmpty() && policyAccessCache.computeIfAbsent(policies, ignored ->
                !zoonPolicyUseCase.getAceListFromPolicyList(policies, currentUserInfo, tenantId).isEmpty());
    }

    /**
     * True when {@code group} has the same visibility signature as one of the denied groups.
     * Workflow-free groups are always visible (already counted): their policy fields are null
     * like those of a workflow node without policy, so the flag must be compared too.
     */
    private static boolean inDeniedGroups(ItemVisibilityCount group, List<ItemVisibilityCount> deniedGroups) {
        return !group.workflowFree() && deniedGroups.stream().anyMatch(d -> !d.workflowFree()
                && Objects.equals(d.entityName(), group.entityName())
                && Objects.equals(d.policyId(), group.policyId())
                && Objects.equals(d.policyName(), group.policyName())
                && Objects.equals(d.policyKey(), group.policyKey()));
    }

    /**
     * Gli item condivisi con il profilo sono visibili anche dove la policy li nega (come in
     * search()): si ricontano i soli gruppi negati restringendo ai documenti condivisi.
     */
    private long countSharedInDeniedGroups(SearchCriteria criteria, String entityName, String tenantId,
                                           Map<String, Object> currentUserInfo,
                                           List<ItemVisibilityCount> deniedGroups) {
        String profileId = currentProfileId(currentUserInfo);
        if (profileId == null) {
            return 0;
        }
        {
            SearchCriteria shared = sharedWithProfile(criteria, profileId);
            long count = 0;
            for (ItemVisibilityCount group : mongoDbOutputPort.countItemVisibilityGroups(
                    shared, tenantId, entityName + INSTANCES)) {
                if (inDeniedGroups(group, deniedGroups)) {
                    count += group.count();
                }
            }
            return count;
        }
    }

    private SearchCriteria sharedWithProfile(SearchCriteria criteria, String profileId) {
        SearchCriteria shared = criteria.clone();
        shared.getFilters().add(hierarchyFieldFilter(
                DATA + ItemCollaborators.PROPERTY_COLLABORATORS + "." + ItemCollaborators.FIELD_PROFILE_ID,
                EQ, profileId, AND_MANDATORY));
        return shared;
    }

    private void overrideActionsFromLatestEntity(ItemDTO dto, ItemDocument item, String tenantId,
            Map<String, Object> currentUserInfo, Map<String, SinergiaEntity> latestEntityCache) {
        String entityName = dto.getEntityName();
        if (entityName == null || entityName.isBlank()) {
            log.warn("overrideActionsFromLatestEntity: entityName nullo/vuoto nel DTO, skip");
            return;
        }
        try {
            SinergiaEntity latestEntity = latestEntityCache.computeIfAbsent(entityName, name -> {
                try {
                    return sinergiaEntityUseCase.findByNameLastVersion(name, tenantId);
                } catch (Exception e) {
                    return null;
                }
            });
            if (latestEntity == null || latestEntity.getPolicies() == null) {
                log.warn("overrideActionsFromLatestEntity: latest entity null o senza policy per '{}'", entityName);
                return;
            }
            // Stesso scope usato dall'esecuzione (ActionService autorizza sulla policy del nodo di
            // workflow corrente): usare tutte le policy dell'entità mostrerebbe azioni appartenenti
            // ad altri stati del workflow, che poi verrebbero rifiutate al momento del click.
            List<SinergiaPolicy> currentPolicies = getCurrentPoliciesForItem(item, latestEntity, tenantId);
            // I job incorporati nelle ACE sono fotografie storiche: vanno riallineati alla
            // definizione corrente dell'entità, altrimenti un'azione aggiunta a un job dopo il
            // salvataggio della policy non raggiunge mai il client.
            List<SinergiaJob> policyJobs = zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(
                    zoonPolicyUseCase.getJobListFromPolicyList(currentPolicies, currentUserInfo, tenantId),
                    latestEntity);
            List<SinergiaAction> freshActions = zoonPolicyUseCase.getActionListFromJobList(policyJobs);
            if (freshActions == null) {
                freshActions = List.of();
            }
            // Le copie embedded nelle ACE possono essere stantie (id/label di versioni
            // precedenti): la lista entity.actions è la fonte autoritativa e funge da
            // allow-list. Azioni non più presenti nell'entità vengono scartate; se
            // nessuna ACE matcha l'utente, la lista risultante è vuota (niente azioni
            // revocate mantenute dallo snapshot dell'item).
            Map<String, SinergiaAction> authoritativeByName = new HashMap<>();
            if (latestEntity.getActions() != null) {
                latestEntity.getActions().forEach(a -> {
                    if (a.getName() != null) authoritativeByName.put(a.getName(), a);
                });
            }
            List<SinergiaAction> resolvedActions = freshActions.stream()
                    .map(a -> a.getName() != null ? authoritativeByName.get(a.getName()) : null)
                    .filter(Objects::nonNull)
                    .toList();
            if (ItemCollaborators.MODIFY.equals(
                    ItemCollaborators.accessOf(item.getData(), currentProfileId(currentUserInfo)))) {
                // Condivisione in modifica: si aggiunge il solo salvataggio, mai le transizioni.
                List<SinergiaAction> withSave = new ArrayList<>(resolvedActions);
                authoritativeByName.values().stream()
                        .filter(a -> a.getType() == SinergiaAction.ZoonActionType.SALVA)
                        .filter(a -> withSave.stream().noneMatch(r -> a.getName().equals(r.getName())))
                        .forEach(withSave::add);
                resolvedActions = withSave;
            }
            dto.setActions(getActionsItemDTO(resolvedActions));
            log.debug("overrideActionsFromLatestEntity: entity '{}' (id {}), {} azioni: {}",
                    entityName, latestEntity.getId(), resolvedActions.size(),
                    resolvedActions.stream().map(a -> a.getName() + "=" + a.getLabel()).toList());
        } catch (Exception e) {
            // Non bloccare il risultato se il ricalcolo fallisce: l'item viene restituito
            // con le azioni memorizzate (potenzialmente obsolete) piuttosto che con un errore.
            log.warn("overrideActionsFromLatestEntity fallito per entity '{}': {}", entityName, e.toString(), e);
        }
    }

    /**
     * Converte un ItemDocument in ItemDTO popolando jcrUUID con il MongoDB ObjectId hex
     * se non già presente. Necessario per le entità engine-native (es. Documento) dove
     * jcrUUID non è persistito in MongoDB ma è usato dal Client UI per la navigazione al form di modifica.
     */
    /**
     * Riempie {@code data.title} in lettura quando il documento non lo ha valorizzato.
     *
     * <p>Il salvataggio persiste il titolo, ma restano i documenti scritti prima e quelli che
     * il backfill non ha ancora raggiunto: senza questo ripiego la colonna "Titolo" dei
     * risultati di ricerca resterebbe vuota per quelle righe. Usa la stessa risoluzione del
     * salvataggio (prima proprietà stringa ricercabile non vuota, es. "titolo"), così il
     * titolo mostrato non cambia quando il documento viene poi riscritto.</p>
     */
    private void fillTitleFallback(ItemDTO dto, String tenantId, Map<String, SinergiaEntity> latestEntityCache) {
        Map<String, Object> data = dto.getData();
        if (data == null) {
            return;
        }
        String entityName = dto.getEntityName();
        if (entityName == null || entityName.isBlank()) {
            return;
        }
        SinergiaEntity latestEntity = latestEntityCache.computeIfAbsent(entityName, name -> {
            try {
                return sinergiaEntityUseCase.findByNameLastVersion(name, tenantId);
            } catch (Exception e) {
                return null;
            }
        });
        String title = ItemTitleResolver.resolve(data, latestEntity);
        if (title != null) {
            data.put(PROPERTY_TITLE, title);
        }
    }

    private ItemDTO mapToItemDTOWithJcrUUID(ItemDocument document, Map<String, Object> currentUserInfo) {
        Item mapped = itemDocumentMapper.outputObj2DomainObj(document);
        ItemDTO dto = mapped.getItemDTO();
        if (dto != null && dto.getData() != null && document.getId() != null) {
            String idHex = document.getId().toHexString();
            // itemId/jcrUUID sono alias di identità, non campi di business: vanno sempre
            // riallineati all'id Mongo autoritativo. Valori stale persistiti in data
            // causavano salvataggi su record sbagliati o duplicati al click su Salva.
            dto.getData().put(PROPERTY_ITEM_ID, idHex);
            dto.getData().put("jcrUUID", idHex);
        }
        collapseFavoriteForCurrentProfile(dto, currentUserInfo);
        collapseCollaboratorsForCurrentProfile(dto, currentUserInfo);
        return dto;
    }

    /**
     * La lista delle condivisioni resta sul server (la gestiscono gli endpoint dedicati): al
     * client arrivano solo i flag storici hasCollaborator/isCollaborator.
     */
    private void collapseCollaboratorsForCurrentProfile(ItemDTO dto, Map<String, Object> currentUserInfo) {
        if (dto == null || dto.getData() == null) {
            return;
        }
        Map<String, Object> data = dto.getData();
        boolean shared = !ItemCollaborators.read(data).isEmpty();
        boolean collaborator = ItemCollaborators.accessOf(data, currentProfileId(currentUserInfo)) != null;
        data.remove(ItemCollaborators.PROPERTY_COLLABORATORS);
        data.put(PROPERTY_HAS_COLLABORATOR, shared ? "1" : "0");
        data.put(PROPERTY_IS_COLLABORATOR, collaborator ? "1" : "0");
    }

    private static String currentProfileId(Map<String, Object> currentUserInfo) {
        Object profile = currentUserInfo != null ? currentUserInfo.get(CURRENT_PROFILE) : null;
        return profile != null ? profile.toString() : null;
    }

    /**
     * Espone in lettura chi ha in carico l'attività corrente (actualOwner di KIE, che qui è
     * l'id del profilo) e chi altro può prenderla (i principal delle ACE della policy del
     * nodo corrente). Le chiavi sono solo di visualizzazione: i salvataggi le scartano.
     */
    private void exposeWorkflowAssignees(ItemDTO dto, ItemDocument item, List<SinergiaPolicy> currentPolicies,
                                         String tenantId) {
        if (dto == null || dto.getData() == null || item.getTaskSummary() == null
                || TaskSummaryDocument.isEndCard(item.getTaskSummary())) {
            return;
        }
        String owner = item.getTaskSummary().getActualOwner();
        if (owner != null && !owner.isBlank()) {
            String label = owner;
            if (ObjectId.isValid(owner)) {
                try {
                    SinergiaProfileModel profile = profileManagementInterface.getProfileById(owner, tenantId);
                    if (profile != null) {
                        String fullName = profile.getUserFullName();
                        String profileLabel = profile.getLabel();
                        label = fullName != null && !fullName.isBlank()
                                ? (profileLabel != null && !profileLabel.isBlank() && !profileLabel.equals(fullName)
                                        ? fullName + " (" + profileLabel + ")" : fullName)
                                : (profileLabel != null ? profileLabel : owner);
                    }
                } catch (Exception e) {
                    log.debug("Assegnatario {} non risolvibile: {}", owner, e.toString());
                }
            }
            dto.getData().put(ItemCollaborators.VIEW_WORKFLOW_ASSIGNEE, label);
        }
        List<String> principals = new ArrayList<>();
        for (SinergiaPolicy policy : currentPolicies) {
            if (policy.getAces() == null) {
                continue;
            }
            for (SinergiaAce ace : policy.getAces()) {
                String name;
                if (ace.getPrincipalType() == SinergiaPrincipalType.EVERYONE || ace.getPrincipal() == null) {
                    name = SinergiaPrincipalType.EVERYONE.getLabel();
                } else {
                    Reference principal = ace.getPrincipal();
                    name = principal.getLabelIT() != null && !principal.getLabelIT().isBlank()
                            ? principal.getLabelIT() : principal.getName();
                }
                if (name != null && !name.isBlank() && !principals.contains(name)) {
                    principals.add(name);
                }
            }
        }
        if (!principals.isEmpty()) {
            dto.getData().put(ItemCollaborators.VIEW_WORKFLOW_POTENTIAL_OWNERS, String.join(", ", principals));
        }
    }

    /**
     * Permessi aggiuntivi di chi ha ricevuto l'item in condivisione: tutti i campi visibili,
     * scrivibili solo con il permesso "modify". Si sommano a quelli della policy.
     */
    private void applyCollaboratorPermissions(ItemPermissionsDTO permissions, ItemDocument item,
                                              SinergiaEntity entity, Map<String, Object> currentUserInfo,
                                              java.util.Set<String> systemNames) {
        String access = ItemCollaborators.accessOf(item.getData(), currentProfileId(currentUserInfo));
        if (access == null || entity.getProperties() == null) {
            return;
        }
        for (SinergiaProperty property : entity.getProperties()) {
            if (property == null || property.getPropertyName() == null) {
                continue;
            }
            if (!permissions.getVisible().contains(property.getPropertyName())) {
                permissions.addVisible(property.getPropertyName());
            }
            if (ItemCollaborators.MODIFY.equals(access) && !systemNames.contains(property.getPropertyName())
                    && !permissions.getWritable().contains(property.getPropertyName())) {
                permissions.getWritable().add(property.getPropertyName());
            }
        }
    }

    /**
     * Il preferito è persistito come lista dei profili che hanno marcato l'item, perché lo stesso
     * documento è condiviso fra tutti gli utenti. Il client invece legge un flag scalare
     * ("0" / "1"): qui la lista viene ridotta al punto di vista del profilo chiamante, così la
     * stella resta personale senza cambiare il contratto verso l'interfaccia.
     */
    private void collapseFavoriteForCurrentProfile(ItemDTO dto, Map<String, Object> currentUserInfo) {
        if (dto == null || dto.getData() == null) {
            return;
        }
        String currentProfile = currentUserInfo != null
                ? (String) currentUserInfo.get(CURRENT_PROFILE)
                : null;
        dto.getData().put(PROPERTY_FAVORITE,
                isFavoriteOfProfile(dto.getData().get(PROPERTY_FAVORITE), currentProfile) ? "1" : "0");
    }

    private boolean isFavoriteOfProfile(Object storedFavorite, String profileId) {
        if (profileId == null || !(storedFavorite instanceof List<?> favorites)) {
            // Documenti legacy: data.favorite è ancora la stringa "0" e non ha mai
            // rappresentato un preferito di nessuno.
            return false;
        }
        return favorites.stream()
                .filter(Map.class::isInstance)
                .map(Map.class::cast)
                .anyMatch(weakRef -> profileId.equals(weakRef.get(PROPERTY_ITEM_ID)));
    }

    /**
     * Entità applicative candidate per le letture della gerarchia a cartelle (Fase 3): stesso
     * criterio (non di sistema) usato da {@code ItemHierarchyIndexStartupRunner} per creare gli
     * indici su {@code sinergiaParentId}/{@code sinergiaAncestors}. Nodo aperto del piano risolto per
     * fan-out (niente collection indice denormalizzata): con poche entità candidate evita una
     * seconda fonte di verità da mantenere allineata.
     */
    private List<String> resolveHierarchyCandidateEntities(String tenantId) {
        List<EntityHierarchyInfo> entities = sinergiaEntityUseCase.findHierarchyEntityInfo(tenantId);
        if (entities == null) {
            return List.of();
        }
        return entities.stream()
                .filter(e -> !e.systemEntity())
                .map(EntityHierarchyInfo::entityName)
                .distinct()
                .toList();
    }

    /**
     * Restringe le entità candidate a quelle la cui collection contiene almeno un documento
     * corrente che soddisfa {@code filter}, con una sola richiesta a Mongo invece di una ricerca
     * per collection. Il filtro deve essere un sovrainsieme di quello della ricerca che segue:
     * le collection escluse non avrebbero restituito nulla in nessuna pagina, quindi righe,
     * paginazione per collection e visibilità ACE restano identiche.
     *
     * <p>Se la scoperta fallisce si ricade sulla ricerca estesa a tutte le candidate: più lenta,
     * mai incompleta.</p>
     */
    private List<String> narrowHierarchyCandidates(String tenantId, List<String> candidates, org.bson.Document filter) {
        if (candidates == null || candidates.size() <= 1) {
            return candidates;
        }
        try {
            List<String> collections = candidates.stream().map(name -> name + INSTANCES).toList();
            Set<String> withMatches = new HashSet<>(
                    mongoDbOutputPort.findCollectionsWithMatch(filter, collections, tenantId));
            return candidates.stream().filter(name -> withMatches.contains(name + INSTANCES)).toList();
        } catch (RuntimeException e) {
            log.warn("Ricerca mirata della gerarchia non disponibile, uso tutte le {} entità candidate: {}",
                    candidates.size(), e.getMessage());
            return candidates;
        }
    }

    /**
     * Estrae (e rimuove) il filtro virtuale {@code sinergiaParentSearch} dai filtri della ricerca,
     * restituendo l'id del nodo padre di cui elencare il contenuto diretto.
     *
     * <p>Fail-closed: un valore assente o non risolvibile come {@code ObjectId} fa fallire la
     * ricerca. Ricadere su "nessun filtro" mostrerebbe l'intero elenco al posto del contenuto
     * di una cartella, cioè esattamente il contrario di quanto chiesto.</p>
     *
     * @param filters filtri della ricerca, modificati in place
     * @return l'id del padre, oppure {@code null} se il filtro virtuale non è presente
     */
    private ObjectId extractParentSearchFilter(List<SearchFilter> filters) {
        if (filters == null) {
            return null;
        }
        SearchFilter parentFilter = null;
        for (SearchFilter sf : filters) {
            if (VIRTUAL_FIELD_PARENT_SEARCH.equals(sf.getFieldName())) {
                parentFilter = sf;
            }
        }
        if (parentFilter == null) {
            return null;
        }
        filters.removeIf(sf -> VIRTUAL_FIELD_PARENT_SEARCH.equals(sf.getFieldName()));

        Object value = parentFilter.getValue();
        String parentId = value != null ? String.valueOf(value) : null;
        if (parentId == null || !ObjectId.isValid(parentId)) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + parentId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        return new ObjectId(parentId);
    }

    /**
     * Traduce (e rimuove) il filtro virtuale {@code sinergiaFolderScope} in un vincolo obbligatorio
     * sui campi indicizzati della gerarchia. Con {@code includeSubfolders} basta un solo
     * {@code IN} su {@code sinergiaAncestors}, che contiene anche il padre diretto: copre figli
     * diretti e discendenti a ogni livello senza ricorsione. Senza, {@code IN} su
     * {@code sinergiaParentId}. Non tocca l'elenco entità, quindi vale per ogni scheda di entità
     * e, essendo chiamato anche dai conteggi, mantiene totali e righe coerenti.
     *
     * <p>Fail-closed: valore non valido, modalità non booleana, nessuna cartella,
     * più filtri di ambito, oppure una cartella inesistente o non visibile al chiamante (stessa
     * risposta "non trovato" in entrambi i casi, per non rivelarne l'esistenza) fanno fallire la
     * ricerca invece di ricadere su "nessun filtro", che mostrerebbe tutto.</p>
     */
    private void applyFolderScopeFilter(SearchCriteria criteria, String tenantId,
                                        Map<String, Object> currentUserInfo) throws CloneNotSupportedException {
        List<SearchFilter> filters = criteria.getFilters();
        if (filters == null) {
            return;
        }
        List<SearchFilter> scopeFilters = filters.stream()
                .filter(sf -> VIRTUAL_FIELD_FOLDER_SCOPE.equals(sf.getFieldName())).toList();
        if (scopeFilters.isEmpty()) {
            return;
        }
        filters.removeIf(sf -> VIRTUAL_FIELD_FOLDER_SCOPE.equals(sf.getFieldName()));
        if (scopeFilters.size() != 1 || !(scopeFilters.get(0).getValue() instanceof Map<?, ?> scope)) {
            throw new IllegalArgumentException("Invalid folder scope filter");
        }
        if (!(scope.get("includeSubfolders") instanceof Boolean includeSubfolders)
                || !(scope.get("folderIds") instanceof Collection<?> rawIds)
                || rawIds.isEmpty()) {
            throw new IllegalArgumentException("Invalid folder scope filter");
        }
        Set<ObjectId> folderIds = new LinkedHashSet<>();
        for (Object rawId : rawIds) {
            if (!(rawId instanceof String id) || !ObjectId.isValid(id)) {
                throw new IllegalArgumentException("Invalid folder scope filter");
            }
            folderIds.add(new ObjectId(id));
        }

        // Una sola lettura per entità cartella, con ACE: ogni id richiesto deve tornare come
        // cartella visibile, altrimenti l'intero ambito è rifiutato.
        Map<String, Boolean> folderFlags = buildEntityFolderFlagMap(tenantId);
        List<String> folderEntities = narrowHierarchyCandidates(tenantId, resolveHierarchyCandidateEntities(tenantId).stream()
                .filter(name -> Boolean.TRUE.equals(folderFlags.get(name))).toList(),
                new org.bson.Document("_id", new org.bson.Document("$in", new ArrayList<>(folderIds))));
        Set<String> visibleIds = new HashSet<>();
        if (!folderEntities.isEmpty()) {
            SearchCriteriaDTO visibility = new SearchCriteriaDTO();
            visibility.setEntityList(new ArrayList<>(folderEntities));
            visibility.setPageNumber(0);
            visibility.setPageSize(folderIds.size());
            visibility.setFilters(new ArrayList<>(List.of(
                    hierarchyFieldFilter("_id", IN, new ArrayList<>(folderIds)))));
            for (ItemDTO folder : search(visibility, tenantId, currentUserInfo)) {
                Object itemId = folder.getData() != null ? folder.getData().get(PROPERTY_ITEM_ID) : null;
                if (itemId != null) {
                    visibleIds.add(String.valueOf(itemId));
                }
            }
        }
        for (ObjectId folderId : folderIds) {
            if (!visibleIds.contains(folderId.toHexString())) {
                throw new ResourceNotFoundBusinessException(
                        "ItemDocument not found with id: " + folderId.toHexString(), RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
            }
        }

        // Appartenenza all'ambito: collocazione principale OPPURE collegamento. Gli antenati
        // seguono solo il padre principale, quindi con le sottocartelle un item collegato a una
        // cartella del sottoalbero si trova solo conoscendo gli id di quelle cartelle: si
        // leggono una volta (solo id, senza filtro di accesso: è un vincolo strutturale, la
        // visibilità di ogni riga resta decisa dalla ricerca) e si usano nel ramo dei collegati.
        Set<ObjectId> linkTargets = new LinkedHashSet<>(folderIds);
        if (includeSubfolders) {
            linkTargets.addAll(descendantFolderIds(folderIds, folderFlags, tenantId));
        }
        List<LookupFilterExpression> restrictions = new ArrayList<>(criteria.getLookupRestrictions());
        restrictions.add(LookupFilterExpression.group(true, List.of(
                LookupFilterExpression.leaf(hierarchyFieldFilter(
                        includeSubfolders ? FIELD_ZOON_ANCESTORS : FIELD_ZOON_PARENT_ID,
                        IN, new ArrayList<>(folderIds), AND_MANDATORY)),
                LookupFilterExpression.leaf(hierarchyFieldFilter(FIELD_ZOON_LINKED_FOLDER_IDS,
                        IN, new ArrayList<>(linkTargets), AND_MANDATORY)))));
        criteria.setLookupRestrictions(List.copyOf(restrictions));
    }

    /** Pagina di lettura degli id delle sottocartelle di un ambito di ricerca. */
    private static final int FOLDER_SCOPE_DESCENDANT_PAGE_SIZE = 1000;

    /** Id di tutte le cartelle discendenti (a ogni livello) delle cartelle indicate. */
    private Set<ObjectId> descendantFolderIds(Set<ObjectId> folderIds, Map<String, Boolean> folderFlags, String tenantId) {
        List<String> folderEntities = narrowHierarchyCandidates(tenantId, resolveHierarchyCandidateEntities(tenantId).stream()
                .filter(name -> Boolean.TRUE.equals(folderFlags.get(name))).toList(),
                new org.bson.Document(FIELD_ZOON_ANCESTORS, new org.bson.Document("$in", new ArrayList<>(folderIds))));
        Set<ObjectId> descendants = new LinkedHashSet<>();
        for (String folderEntity : folderEntities) {
            for (int page = 0; ; page++) {
                SearchCriteria descendantsCriteria = new SearchCriteria();
                descendantsCriteria.setPageNumber(page);
                descendantsCriteria.setPageSize(FOLDER_SCOPE_DESCENDANT_PAGE_SIZE);
                descendantsCriteria.setSortOrder(new SearchSortOrder("_id", SearchSortDirection.ASC));
                descendantsCriteria.setFilters(new ArrayList<>(List.of(hierarchyFieldFilter(
                        FIELD_ZOON_ANCESTORS, IN, new ArrayList<>(folderIds), AND_MANDATORY))));
                List<ItemDocument> rows = mongoDbOutputPort.searchProjected(descendantsCriteria, tenantId,
                        folderEntity + INSTANCES, ItemDocument.class, "_id");
                rows.stream().map(ItemDocument::getId).filter(Objects::nonNull).forEach(descendants::add);
                if (rows.size() < FOLDER_SCOPE_DESCENDANT_PAGE_SIZE) {
                    break;
                }
            }
        }
        return descendants;
    }

    /**
     * Appartenenza a una cartella: padre principale oppure cartella collegata. Un item non può
     * avere la stessa cartella in entrambi i ruoli, quindi nessuna riga compare due volte.
     */
    private LookupFilterExpression folderMembershipExpression(ObjectId folderId) {
        return LookupFilterExpression.group(true, List.of(
                LookupFilterExpression.leaf(hierarchyFieldFilter(FIELD_ZOON_PARENT_ID, EQ, folderId, AND_MANDATORY)),
                LookupFilterExpression.leaf(hierarchyFieldFilter(FIELD_ZOON_LINKED_FOLDER_IDS, EQ, folderId, AND_MANDATORY))));
    }

    /** Stessa condizione di {@link #folderMembershipExpression} per la scoperta delle collection. */
    private org.bson.Document folderMembershipDocument(ObjectId folderId) {
        return new org.bson.Document("$or", List.of(
                new org.bson.Document(FIELD_ZOON_PARENT_ID, folderId),
                new org.bson.Document(FIELD_ZOON_LINKED_FOLDER_IDS, folderId)));
    }

    private SearchFilter hierarchyFieldFilter(String fieldName, SearchOperationType operationType, Object value) {
        return hierarchyFieldFilter(fieldName, operationType, value, AND);
    }

    private SearchFilter hierarchyFieldFilter(String fieldName, SearchOperationType operationType, Object value,
            SearchLogicalCondition logicalCondition) {
        SearchFilter filter = new SearchFilter();
        filter.setFieldName(fieldName);
        filter.setOperationType(operationType);
        filter.setLogicalCondition(logicalCondition);
        filter.setValue(value);
        return filter;
    }

    /**
     * Mappa nome-entità -> {@code sinergiaFolder}, usata per marcare i nodi restituiti dagli endpoint
     * di navigazione gerarchica (roots/children/subtree) senza che il client debba risolvere la
     * configurazione dell'entità per distinguere una cartella da una foglia.
     */
    private Map<String, Boolean> buildEntityFolderFlagMap(String tenantId) {
        List<EntityHierarchyInfo> entities = sinergiaEntityUseCase.findHierarchyEntityInfo(tenantId);
        if (entities == null) {
            return Map.of();
        }
        Map<String, Boolean> folderFlagByEntityName = new HashMap<>();
        for (EntityHierarchyInfo entity : entities) {
            folderFlagByEntityName.put(entity.entityName(), entity.sinergiaFolder());
        }
        return folderFlagByEntityName;
    }

    private HierarchyNodeDTO toHierarchyNode(ItemDTO item, Map<String, Boolean> folderFlagByEntityName) {
        boolean sinergiaFolder = Boolean.TRUE.equals(folderFlagByEntityName.get(item.getEntityName()));
        Object idValue = item.getData() != null ? item.getData().get(PROPERTY_ITEM_ID) : null;
        String id = idValue != null ? String.valueOf(idValue) : null;
        return new HierarchyNodeDTO(id, item.getEntityName(), item.getTitle(), sinergiaFolder);
    }

    @Override
    public List<HierarchyNodeDTO> getChildren(String parentId, String tenantId, Map<String, Object> currentUserInfo,
            int pageNumber, int pageSize) throws CloneNotSupportedException {
        return getChildrenPage(parentId, tenantId, currentUserInfo, pageNumber, pageSize).getNodes();
    }

    @Override
    public HierarchyPageDTO getChildrenPage(String parentId, String tenantId, Map<String, Object> currentUserInfo,
            int pageNumber, int pageSize) throws CloneNotSupportedException {
        if (parentId == null || !ObjectId.isValid(parentId)) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + parentId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        ObjectId parent = new ObjectId(parentId);
        List<String> candidates = resolveHierarchyCandidateEntities(tenantId);
        ensureHierarchyIndexes(tenantId, candidates);
        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        // Stesso filtro virtuale della lista della cartella: figli diretti più item collegati;
        // search() sostituisce l'elenco entità con le candidate della gerarchia.
        criteria.setEntityList(new ArrayList<>(candidates));
        criteria.setPageNumber(pageNumber);
        criteria.setPageSize(pageSize);
        criteria.setFilters(new ArrayList<>(List.of(
                hierarchyFieldFilter(VIRTUAL_FIELD_PARENT_SEARCH, EQ, parentId))));
        RawPageInfo raw = new RawPageInfo();
        List<ItemDTO> children = search(criteria, tenantId, currentUserInfo, raw);
        Map<String, Boolean> folderFlagByEntityName = buildEntityFolderFlagMap(tenantId);
        return new HierarchyPageDTO(children.stream().map(item -> toHierarchyNode(item, folderFlagByEntityName)).toList(),
                raw.anyFullPage);
    }

    @Override
    public List<HierarchyNodeDTO> getRoots(String entityName, String tenantId, Map<String, Object> currentUserInfo,
            int pageNumber, int pageSize) throws CloneNotSupportedException {
        return getRootsPage(entityName, tenantId, currentUserInfo, pageNumber, pageSize).getNodes();
    }

    @Override
    public Map<String, HierarchyPageDTO> getRootsPages(List<String> entityNames, String tenantId,
            Map<String, Object> currentUserInfo, int pageNumber, int pageSize) throws CloneNotSupportedException {
        if (entityNames == null || entityNames.isEmpty() || entityNames.size() > HIERARCHY_ROOTS_MAX_ENTITIES) {
            throw new IllegalArgumentException("Invalid hierarchy roots request");
        }
        Map<String, HierarchyPageDTO> pages = new LinkedHashMap<>();
        for (String entityName : entityNames) {
            if (!pages.containsKey(entityName)) {
                pages.put(entityName, getRootsPage(entityName, tenantId, currentUserInfo, pageNumber, pageSize));
            }
        }
        return pages;
    }

    private HierarchyPageDTO getRootsPage(String entityName, String tenantId, Map<String, Object> currentUserInfo,
            int pageNumber, int pageSize) throws CloneNotSupportedException {
        if (entityName == null || entityName.isBlank()) {
            throw new ResourceNotFoundBusinessException("Entity name is required", RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        // Le radici si filtrano nella query ({sinergiaParentId: null} vale anche per il campo
        // assente e usa l'indice): le pagine contengono solo radici, quindi le sottocartelle
        // dello stesso tipo non consumano pagine né spingono radici oltre il limite di lettura.
        // AND_MANDATORY: il vincolo non deve poter essere aggirato da rami OR.
        ensureHierarchyIndexes(tenantId, List.of(entityName));
        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setEntityList(new ArrayList<>(List.of(entityName)));
        criteria.setFilters(new ArrayList<>(List.of(
                hierarchyFieldFilter(FIELD_ZOON_PARENT_ID, EQ, null, AND_MANDATORY))));
        criteria.setPageNumber(pageNumber);
        criteria.setPageSize(pageSize);
        RawPageInfo raw = new RawPageInfo();
        List<ItemDTO> items = search(criteria, tenantId, currentUserInfo, raw);
        Map<String, Boolean> folderFlagByEntityName = buildEntityFolderFlagMap(tenantId);
        return new HierarchyPageDTO(items.stream()
                .filter(item -> item.getSinergiaParentId() == null)
                .map(item -> toHierarchyNode(item, folderFlagByEntityName))
                .toList(), raw.anyFullPage);
    }

    @Override
    public List<HierarchyNodeDTO> getSubtree(String nodeId, String tenantId, Map<String, Object> currentUserInfo,
            int pageNumber, int pageSize) throws CloneNotSupportedException {
        if (nodeId == null || !ObjectId.isValid(nodeId)) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + nodeId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        ObjectId node = new ObjectId(nodeId);
        List<String> candidates = resolveHierarchyCandidateEntities(tenantId);
        ensureHierarchyIndexes(tenantId, candidates);
        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setEntityList(narrowHierarchyCandidates(tenantId, candidates,
                new org.bson.Document(FIELD_ZOON_ANCESTORS, node)));
        criteria.setPageNumber(pageNumber);
        criteria.setPageSize(pageSize);
        // EQ su un campo array Mongo (sinergiaAncestors) seleziona i documenti che lo contengono:
        // un solo passaggio per l'intero sottoalbero, nessuna ricorsione applicativa.
        criteria.setFilters(new ArrayList<>(List.of(
                hierarchyFieldFilter(FIELD_ZOON_ANCESTORS, EQ, node))));
        List<ItemDTO> subtree = search(criteria, tenantId, currentUserInfo);
        Map<String, Boolean> folderFlagByEntityName = buildEntityFolderFlagMap(tenantId);
        return subtree.stream().map(item -> toHierarchyNode(item, folderFlagByEntityName)).toList();
    }

    /**
     * Cerca un item per {@code _id} nelle collection delle entità candidate, senza sapere a
     * priori in quale si trova (fan-out, coerente con {@link #resolveHierarchyCandidateEntities}).
     */
    private ItemDTO findItemByIdAcrossEntities(String itemId, String tenantId, Map<String, Object> currentUserInfo,
            List<String> candidateEntities) throws CloneNotSupportedException {
        return findItemByIdAcrossEntities(itemId, tenantId, currentUserInfo, candidateEntities, false);
    }

    private ItemDTO findItemByIdAcrossEntities(String itemId, String tenantId, Map<String, Object> currentUserInfo,
            List<String> candidateEntities, boolean strictBreadcrumbAccess) throws CloneNotSupportedException {
        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setEntityList(narrowHierarchyCandidates(tenantId, candidateEntities,
                new org.bson.Document("_id", new ObjectId(itemId))));
        criteria.setPageNumber(0);
        criteria.setPageSize(1);
        criteria.setFilters(new ArrayList<>(List.of(
                hierarchyFieldFilter("_id", EQ, new ObjectId(itemId)))));
        List<ItemDTO> items = search(criteria, tenantId, currentUserInfo, null, strictBreadcrumbAccess);
        return items.isEmpty() ? null : items.get(0);
    }

    @Override
    public List<HierarchyCreationOptionDTO> getHierarchyCreationOptions(String parentId, String tenantId,
            Map<String, Object> currentUserInfo) {
        if (parentId == null || !ObjectId.isValid(parentId)) {
            return List.of();
        }
        ItemDTO parent;
        try {
            parent = findItemByIdAcrossEntities(parentId, tenantId, currentUserInfo, resolveHierarchyCandidateEntities(tenantId));
        } catch (CloneNotSupportedException e) {
            return List.of();
        }
        if (parent == null || parent.getEntityName() == null) {
            return List.of();
        }

        SinergiaEntity parentEntity = sinergiaEntityUseCase.findByNameLastVersion(parent.getEntityName(), tenantId);
        if (parentEntity == null || parentEntity.getContents() == null) {
            return List.of();
        }

        // Stessa doppia verifica applicata in scrittura da ItemSaveService.applyHierarchyOnCreate:
        // ammissibilità strutturale (contenuto byReference configurato sul padre) e permesso
        // effettivo (addable) dell'utente su QUESTO item padre. Fail-closed su ognuna delle due.
        ItemPermissionsDTO parentPermissions = getEffectiveItemPermissions(
                parentId, tenantId, parent.getEntityName() + INSTANCES, currentUserInfo);
        Set<String> addable = parentPermissions.getAddable() != null
                ? new HashSet<>(parentPermissions.getAddable()) : Set.of();
        if (addable.isEmpty()) {
            return List.of();
        }

        List<HierarchyCreationOptionDTO> options = new ArrayList<>();
        for (SinergiaContent content : parentEntity.getContents()) {
            if (!Boolean.TRUE.equals(content.getByReference()) || content.getContent() == null) {
                continue;
            }
            String contentEntityName = HierarchyContentResolver.name(
                    content.getContent(), tenantId, sinergiaEntityUseCase);
            if (contentEntityName == null || !addable.contains(contentEntityName)) {
                continue;
            }
            SinergiaEntity contentEntity;
            try {
                contentEntity = sinergiaEntityUseCase.findByNameLastVersion(contentEntityName, tenantId);
            } catch (ResourceNotFoundBusinessException e) {
                // Un contenuto configurato ma ancora in bozza non è creabile.
                continue;
            }
            if (contentEntity == null) {
                continue;
            }
            Multilingual label = content.getLabel();
            String labelIT = label != null && label.getIt() != null ? label.getIt() : contentEntityName;
            String labelEN = label != null && label.getEn() != null ? label.getEn() : contentEntityName;
            options.add(new HierarchyCreationOptionDTO(contentEntityName, labelIT, labelEN, contentEntity.isSinergiaFolder()));
        }
        return options;
    }

    /**
     * Tipi di entità EFFETTIVAMENTE presenti fra i figli diretti di {@code parentId}, con
     * conteggio, usati dal client (solo pannello Filtri della vista a cartelle) per proporre le
     * colonne filtrabili giuste. A differenza di {@link #getHierarchyCreationOptions}, che
     * descrive cosa si può creare (config {@code contents} + permessi {@code addable}), qui si
     * riusa lo stesso identico scope che produce le righe mostrate in tabella — stessa
     * risoluzione dei candidati ({@link #resolveHierarchyCandidateEntities}), stesso filtro
     * {@code sinergiaParentSearch} — cosi il risultato coincide sempre con il contenuto reale, anche
     * quando la configurazione dell'entità cartella è incompleta o non aggiornata.
     */
    @Override
    public List<HierarchyContentTypeDTO> getHierarchyContentTypes(String parentId, String tenantId,
            Map<String, Object> currentUserInfo) {
        if (parentId == null || !ObjectId.isValid(parentId)) {
            return List.of();
        }
        return getHierarchyChildCounts(List.of(parentId), tenantId, currentUserInfo)
                .get(new ObjectId(parentId).toHexString());
    }

    /**
     * Tipi di contenuto (con conteggio) fra i figli diretti e gli item collegati di più cartelle, con una sola
     * aggregazione per entità candidata invece di caricare e mappare ogni figlio.
     *
     * <p>Conteggi esatti e identici alla lista dei figli: stessi filtri di search() (padre,
     * {@code endDate} nullo), stessa decisione per firma di visibilità (entità del documento,
     * assenza di workflow, policy del nodo per id/nome) risolta sulle policy correnti, e
     * riconteggio dei soli documenti condivisi con il profilo nei gruppi negati. Il padre è
     * solo una chiave di raggruppamento e non entra nella decisione autorizzativa.</p>
     *
     * <p>Fail-closed sull'input: elenco vuoto, troppo lungo o con id non validi è rifiutato.
     * Ogni id richiesto compare nella risposta (lista vuota se non ha figli visibili).</p>
     */
    @Override
    public Map<String, List<HierarchyContentTypeDTO>> getHierarchyChildCounts(List<String> parentIds, String tenantId,
            Map<String, Object> currentUserInfo) {
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (parentIds == null || parentIds.isEmpty() || parentIds.size() > HIERARCHY_CHILD_COUNTS_MAX_PARENTS) {
            throw new IllegalArgumentException("Invalid hierarchy child counts request");
        }
        Set<ObjectId> ids = new LinkedHashSet<>();
        for (String parentId : parentIds) {
            if (parentId == null || !ObjectId.isValid(parentId)) {
                throw new IllegalArgumentException("Invalid hierarchy child counts request");
            }
            ids.add(new ObjectId(parentId));
        }
        Map<String, Map<String, Long>> countsByParent = new LinkedHashMap<>();
        for (ObjectId id : ids) {
            // Ordine per nome entità: la risposta non dipende dall'ordine di aggregazione di Mongo.
            countsByParent.put(id.toHexString(), new TreeMap<>());
        }

        String profileId = currentProfileId(currentUserInfo);
        Map<String, SinergiaEntity> entityCache = new HashMap<>();
        Map<List<SinergiaPolicy>, Boolean> policyAccessCache = new HashMap<>();
        List<String> allCandidates = resolveHierarchyCandidateEntities(tenantId);
        ensureHierarchyIndexes(tenantId, allCandidates);
        // Due passate: figli principali e item collegati. Un item non ha mai la stessa cartella
        // in entrambi i ruoli, quindi sommare non conta nessuno due volte: il totale coincide
        // con le righe della lista della cartella (padre principale OPPURE collegato).
        for (String groupField : List.of(FIELD_ZOON_PARENT_ID, FIELD_ZOON_LINKED_FOLDER_IDS)) {
            SearchCriteria criteria = new SearchCriteria();
            criteria.setFilters(new ArrayList<>(List.of(
                    hierarchyFieldFilter(groupField, IN, new ArrayList<>(ids), AND_MANDATORY))));
            List<String> candidates = narrowHierarchyCandidates(tenantId, allCandidates,
                    new org.bson.Document(groupField, new org.bson.Document("$in", new ArrayList<>(ids))));
            for (String candidate : candidates) {
                String collectionName = candidate + INSTANCES;
                List<ItemVisibilityCount> deniedGroups = new ArrayList<>();
                for (GroupedItemVisibilityCount grouped : mongoDbOutputPort.countItemVisibilityGroupsBy(
                        criteria, tenantId, collectionName, groupField)) {
                    ItemVisibilityCount group = grouped.visibility();
                    if (policyGrantsGroup(group, tenantId, currentUserInfo, entityCache, policyAccessCache)) {
                        addChildCount(countsByParent, grouped.groupValue(), group);
                    } else {
                        deniedGroups.add(group);
                    }
                }
                if (!deniedGroups.isEmpty() && profileId != null) {
                    for (GroupedItemVisibilityCount grouped : mongoDbOutputPort.countItemVisibilityGroupsBy(
                            sharedWithProfile(criteria, profileId), tenantId, collectionName, groupField)) {
                        if (inDeniedGroups(grouped.visibility(), deniedGroups)) {
                            addChildCount(countsByParent, grouped.groupValue(), grouped.visibility());
                        }
                    }
                }
            }
        }

        Map<String, Multilingual> labelCache = new HashMap<>();
        Map<String, List<HierarchyContentTypeDTO>> response = new LinkedHashMap<>();
        countsByParent.forEach((parentId, counts) -> {
            List<HierarchyContentTypeDTO> contentTypes = new ArrayList<>();
            counts.forEach((entityName, count) -> {
                Multilingual label = labelCache.computeIfAbsent(entityName, name -> {
                    SinergiaEntity entity = sinergiaEntityUseCase.findByNameLastVersion(name, tenantId);
                    return entity != null && entity.getLabelSingle() != null ? entity.getLabelSingle() : new Multilingual();
                });
                String labelIT = label.getIt() != null ? label.getIt() : entityName;
                String labelEN = label.getEn() != null ? label.getEn() : entityName;
                contentTypes.add(new HierarchyContentTypeDTO(entityName, labelIT, labelEN, count));
            });
            response.put(parentId, contentTypes);
        });
        return response;
    }

    /** Somma un gruppo visibile al suo padre; documenti senza nome entità non sono etichettabili. */
    private static void addChildCount(Map<String, Map<String, Long>> countsByParent, Object parentValue,
                                      ItemVisibilityCount group) {
        if (parentValue instanceof Collection<?> parents) {
            // Raggruppamento sull'elenco delle cartelle collegate: il gruppo vale per ciascuna
            // cartella dell'elenco; quelle non richieste vengono scartate qui sotto.
            new LinkedHashSet<>(parents).forEach(parent -> addChildCount(countsByParent, parent, group));
            return;
        }
        String parentId = parentValue instanceof ObjectId objectId ? objectId.toHexString()
                : parentValue != null ? String.valueOf(parentValue) : null;
        Map<String, Long> counts = parentId != null ? countsByParent.get(parentId) : null;
        if (counts == null || group.entityName() == null || group.count() == 0) {
            return;
        }
        counts.merge(group.entityName(), group.count(), Long::sum);
    }

    /**
     * Collection per cui gli indici della gerarchia sono già stati garantiti da questo processo.
     * All'avvio li crea {@code ItemHierarchyIndexStartupRunner}; qui si coprono le entità create
     * dopo l'avvio, alla loro prima lettura gerarchica. Un errore non blocca la lettura (resta
     * solo più lenta) e viene ritentato alla lettura successiva.
     */
    private final Set<String> hierarchyIndexedCollections = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private void ensureHierarchyIndexes(String tenantId, Collection<String> entityNames) {
        for (String entityName : entityNames) {
            String collectionName = entityName + INSTANCES;
            String key = tenantId + "/" + collectionName;
            if (hierarchyIndexedCollections.contains(key)) {
                continue;
            }
            try {
                mongoDbOutputPort.ensureAscendingIndex(FIELD_ZOON_PARENT_ID, tenantId, collectionName);
                mongoDbOutputPort.ensureAscendingIndex(FIELD_ZOON_ANCESTORS, tenantId, collectionName);
                hierarchyIndexedCollections.add(key);
            } catch (RuntimeException e) {
                log.warn("Indici gerarchia non garantiti per {}: {}", collectionName, e.getMessage());
            }
        }
    }

    @Override
    public List<BreadcrumbEntryDTO> getBreadcrumb(String itemId, String tenantId, Map<String, Object> currentUserInfo)
            throws CloneNotSupportedException {
        if (itemId == null || !ObjectId.isValid(itemId)) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        List<String> candidateEntities = resolveHierarchyCandidateEntities(tenantId);
        ItemDTO self = findItemByIdAcrossEntities(itemId, tenantId, currentUserInfo, candidateEntities, true);
        if (self == null) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }

        List<ObjectId> ancestorIds = self.getSinergiaAncestors();
        List<BreadcrumbEntryDTO> breadcrumb = new ArrayList<>();
        boolean partial = false;

        if (ancestorIds != null && !ancestorIds.isEmpty()) {
            SearchCriteriaDTO ancestorsCriteria = new SearchCriteriaDTO();
            ancestorsCriteria.setEntityList(narrowHierarchyCandidates(tenantId, candidateEntities,
                    new org.bson.Document("_id", new org.bson.Document("$in", new ArrayList<>(ancestorIds)))));
            ancestorsCriteria.setPageNumber(0);
            ancestorsCriteria.setPageSize(ancestorIds.size());
            ancestorsCriteria.setFilters(new ArrayList<>(List.of(
                    hierarchyFieldFilter("_id", IN, new ArrayList<>(ancestorIds)))));
            List<ItemDTO> ancestorDtos = search(ancestorsCriteria, tenantId, currentUserInfo, null, true);

            Map<String, ItemDTO> byId = new HashMap<>();
            for (ItemDTO dto : ancestorDtos) {
                Object idValue = dto.getData() != null ? dto.getData().get(PROPERTY_ITEM_ID) : null;
                if (idValue != null) {
                    byId.put(String.valueOf(idValue), dto);
                }
            }

            // Percorso parziale al primo antenato non risolvibile o non autorizzato per
            // l'utente corrente: default sicuro (Fase 7), nessun titolo non autorizzato esposto.
            for (ObjectId ancestorId : ancestorIds) {
                ItemDTO dto = ancestorId == null ? null : byId.get(ancestorId.toHexString());
                if (dto == null) {
                    partial = true;
                    break;
                }
                breadcrumb.add(new BreadcrumbEntryDTO(ancestorId.toHexString(), dto.getEntityName(), dto.getTitle()));
            }
        }

        BreadcrumbEntryDTO last = new BreadcrumbEntryDTO(itemId, self.getEntityName(), self.getTitle());
        last.setGapBefore(partial);
        breadcrumb.add(last);
        final boolean incomplete = partial;
        breadcrumb.forEach(entry -> entry.setPartial(incomplete));
        return breadcrumb;
    }

    @Override
    public List<HierarchyNodeDTO> getLinkedFolders(String itemId, String tenantId, Map<String, Object> currentUserInfo)
            throws CloneNotSupportedException {
        if (itemId == null || !ObjectId.isValid(itemId)) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        List<String> candidateEntities = resolveHierarchyCandidateEntities(tenantId);
        // Identità verificata: la stessa ricerca con ACE del percorso. Senza accesso all'item
        // non si leggono nemmeno i collegamenti.
        ItemDTO self = findItemByIdAcrossEntities(itemId, tenantId, currentUserInfo, candidateEntities, true);
        if (self == null || self.getEntityName() == null) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        // L'elenco non è nell'ItemDTO pubblico: si legge dal documento persistito.
        ItemDocument document = mongoDbOutputPort.findByIdNotDeleted(new ObjectId(itemId), tenantId,
                self.getEntityName() + INSTANCES, ItemDocument.class).orElse(null);
        List<ObjectId> linkedIds = document != null && document.getSinergiaLinkedFolderIds() != null
                ? document.getSinergiaLinkedFolderIds().stream().filter(Objects::nonNull).distinct()
                        .filter(id -> !id.equals(document.getSinergiaParentId())).toList()
                : List.of();
        if (linkedIds.isEmpty()) {
            return List.of();
        }
        SearchCriteriaDTO foldersCriteria = new SearchCriteriaDTO();
        foldersCriteria.setEntityList(narrowHierarchyCandidates(tenantId, candidateEntities,
                new org.bson.Document("_id", new org.bson.Document("$in", new ArrayList<>(linkedIds)))));
        foldersCriteria.setPageNumber(0);
        foldersCriteria.setPageSize(linkedIds.size());
        foldersCriteria.setFilters(new ArrayList<>(List.of(
                hierarchyFieldFilter("_id", IN, new ArrayList<>(linkedIds)))));
        Map<String, ItemDTO> visible = new HashMap<>();
        for (ItemDTO dto : search(foldersCriteria, tenantId, currentUserInfo, null, true)) {
            Object idValue = dto.getData() != null ? dto.getData().get(PROPERTY_ITEM_ID) : null;
            if (idValue != null) {
                visible.put(String.valueOf(idValue), dto);
            }
        }
        Map<String, Boolean> folderFlags = buildEntityFolderFlagMap(tenantId);
        List<HierarchyNodeDTO> result = new ArrayList<>();
        for (ObjectId linkedId : linkedIds) {
            ItemDTO dto = visible.get(linkedId.toHexString());
            if (dto != null) {
                result.add(toHierarchyNode(dto, folderFlags));
            }
        }
        return result;
    }

    /**
     * Vincolo del campo «Cerca» per una entità: ogni termine deve comparire in almeno un campo
     * ricercabile, oppure essere l'identificativo dell'istanza, il nome di un suo tag o un dato
     * di un suo file. È un gruppo a sé (non OR_GROUPED), quindi resta in AND con gli altri filtri.
     */
    private LookupFilterExpression generalSearchExpression(String entityName, List<String> terms, String tenantId,
                                                           SearchMatchContext matchContext,
                                                           List<SearchFilter> assetProbeFilters) {
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
        List<GeneralSearch.SearchField> fields = GeneralSearch.fields(sinergiaEntity);
        matchContext.searchableFieldsByEntity.put(entityName,
                fields.stream().map(GeneralSearch.SearchField::label).toList());
        List<String> assetPaths = SearchAssetFields.forEntity(sinergiaEntity);

        List<LookupFilterExpression> perTerm = new ArrayList<>();
        for (String term : terms) {
            List<LookupFilterExpression> alternatives = new ArrayList<>(GeneralSearch.fieldAlternatives(fields, term));
            if (ObjectId.isValid(term)) {
                // Identificativo dell'istanza: confronto esatto, mai «contiene».
                alternatives.add(GeneralSearch.leaf("_id", EQ, new ObjectId(term)));
            }
            Set<ObjectId> tagged = matchContext.tagIdsByTerm.computeIfAbsent(term, t -> findTaggedItemIds(tenantId, t));
            if (!tagged.isEmpty()) {
                alternatives.add(GeneralSearch.leaf("_id", IN, new ArrayList<>(tagged)));
            }
            for (String assetPath : assetPaths) {
                alternatives.add(GeneralSearch.leaf(assetPath, CONTAINS, term));
                assetProbeFilters.add(new SearchFilter(assetPath, CONTAINS, OR_GROUPED, term));
            }
            perTerm.add(LookupFilterExpression.group(true, alternatives));
        }
        return LookupFilterExpression.group(false, perTerm);
    }

    @FunctionalInterface
    private interface EntitySearchVisitor {
        void visit(String entityName, SearchCriteria entityCriteria, List<SearchFilter> assetFilters)
                throws CloneNotSupportedException;
    }

    private void searchResultsForEntityList(String tenantId, List<String> entityList, List<ItemDocument> searchResults,
                                            SearchCriteria criteria, SearchMatchContext matchContext,
                                            RawPageInfo rawPageInfo) throws CloneNotSupportedException {
        forEachEntitySearch(tenantId, entityList, criteria, matchContext, (entityName, criteriaNew, assetFilters) -> {
            // Qui servono solo le righe della pagina: il totale per collection non viene mai
            // usato, e contarlo raddoppiava le query (una count per ogni collection candidata).
            criteriaNew.setCountResults(false);
            SearchResults<ItemDocument> page = mongoDbOutputPort.search(
                    criteriaNew, tenantId, entityName + INSTANCES, ItemDocument.class);
            List<ItemDocument> entityResults = page.getItems();
            searchResults.addAll(entityResults);
            if (rawPageInfo != null && entityResults.size() >= Math.max(1, page.getPageSize())) {
                rawPageInfo.anyFullPage = true;
            }

            if (!assetFilters.isEmpty() && !entityResults.isEmpty()) {
                List<ObjectId> resultIds = entityResults.stream().map(ItemDocument::getId)
                        .filter(Objects::nonNull).distinct().toList();
                if (!resultIds.isEmpty()) {
                    // Probe only returned IDs using the exact asset branch filters. The ID is
                    // mandatory, so other OR branches cannot label unrelated documents.
                    SearchCriteria assetCriteria = new SearchCriteria();
                    assetCriteria.setPageNumber(0);
                    assetCriteria.setPageSize(resultIds.size());
                    List<SearchFilter> probeFilters = new ArrayList<>(assetFilters);
                    probeFilters.add(new SearchFilter("_id", IN, AND_MANDATORY, resultIds));
                    assetCriteria.setFilters(probeFilters);
                    mongoDbOutputPort.search(assetCriteria, tenantId, entityName + INSTANCES, ItemDocument.class)
                            .getItems().stream().map(ItemDocument::getId)
                            .filter(Objects::nonNull).forEach(matchContext.assetMatchedItemIds::add);
                }
            }
        });
    }

    /**
     * Traduce (e rimuove) il filtro virtuale {@code sinergiaReferenceSearch}: seleziona una volta per
     * richiesta le istanze visibili della destinazione che soddisfano i criteri. Il vincolo sulle
     * pratiche è poi applicato per entità da {@link #referenceRestriction}. Fail-closed: più filtri,
     * valori malformati, destinazione fuori catalogo o criteri non ammessi fanno fallire la ricerca.
     */
    private ReferenceConstraint resolveReferenceSearchFilter(List<SearchFilter> filters, String tenantId,
                                                             Map<String, Object> currentUserInfo) {
        if (filters == null) return null;
        List<SearchFilter> found = filters.stream()
                .filter(sf -> VIRTUAL_FIELD_REFERENCE_SEARCH.equals(sf.getFieldName())).toList();
        if (found.isEmpty()) return null;
        filters.removeIf(sf -> VIRTUAL_FIELD_REFERENCE_SEARCH.equals(sf.getFieldName()));
        if (found.size() != 1 || !(found.get(0).getValue() instanceof Map<?, ?> value)
                || !Set.of("entityName", "criteria").containsAll(value.keySet())
                || !(value.get("entityName") instanceof String destination) || destination.isBlank())
            throw new IllegalArgumentException("Invalid reference search filter");
        List<SearchFilter> criteria = new ArrayList<>();
        Object rawCriteria = value.get("criteria");
        if (rawCriteria != null) {
            if (!(rawCriteria instanceof List<?> list) || list.size() > ReferenceTargetCriteria.MAX_CRITERIA)
                throw new IllegalArgumentException("Invalid reference search criteria");
            for (Object raw : list) criteria.add(referenceCriterion(raw));
        }
        List<String> ids = findReferenceTargetIds(destination, criteria, tenantId, currentUserInfo).stream()
                .map(ObjectId::toHexString).toList();
        SinergiaEntity entity = sinergiaEntityUseCase.findByNameLastVersion(destination, tenantId);
        Set<String> ancestors = ReferenceSearchCatalog.ancestorNames(entity,
                id -> sinergiaEntityUseCase.findByIdNotDeleted(id, tenantId),
                name -> sinergiaEntityUseCase.findByNameLastVersion(name, tenantId));
        return new ReferenceConstraint(destination, ancestors, ids);
    }

    /** Un criterio sulla destinazione arrivato come JSON: solo le chiavi note, operatore esistente. */
    private static SearchFilter referenceCriterion(Object raw) {
        if (!(raw instanceof Map<?, ?> map)
                || !Set.of("fieldName", "operationType", "logicalCondition", "value").containsAll(map.keySet())
                || !(map.get("fieldName") instanceof String field) || !(map.get("operationType") instanceof String op))
            throw new IllegalArgumentException("Invalid reference search criterion");
        Object logical = map.get("logicalCondition");
        if (logical != null && !(logical instanceof String)) throw new IllegalArgumentException("Invalid reference search criterion");
        try {
            return new SearchFilter(field, it.csa.sinergia.engine.domain.model.search.SearchOperationType.valueOf(op),
                    logical == null ? null : it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.valueOf((String) logical),
                    map.get("value"));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid reference search criterion");
        }
    }

    /**
     * Vincolo obbligatorio per una sorgente: almeno uno dei suoi campi che possono puntare alla
     * destinazione contiene l'identità di un'istanza selezionata. Gruppo indipendente (non
     * OR_GROUPED), quindi in AND con testo libero, cartelle e filtri del chiamante. Sorgente senza
     * campi verso la destinazione o nessuna istanza selezionata = nessun risultato, mai "nessun filtro".
     */
    private LookupFilterExpression referenceRestriction(String entityName, ReferenceConstraint reference, String tenantId) {
        SinergiaEntity source = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
        List<String> paths = source == null ? List.of() : ReferenceSearchCatalog.pathsTo(source,
                reference.destination(), reference.ancestors(), id -> sinergiaEntityUseCase.findByIdNotDeleted(id, tenantId));
        if (paths.isEmpty() || reference.targetIds().isEmpty())
            return LookupFilterExpression.leaf(new SearchFilter("_id", IN, AND_MANDATORY, List.of()));
        // Ogni percorso ripete l'elenco nella query: limitarne il prodotto evita di superare la
        // dimensione massima di un comando Mongo (errore tecnico) con un rifiuto esplicito.
        if ((long) paths.size() * reference.targetIds().size() > referenceMaxConstraintValues)
            throw new ReferenceSearchLimitException(ReferenceSearchLimitException.CONSTRAINT_TOO_LARGE);
        return LookupFilterExpression.group(true, paths.stream()
                .map(path -> LookupFilterExpression.leaf(new SearchFilter(path, IN, AND_MANDATORY, reference.targetIds())))
                .toList());
    }

    /**
     * Expands the virtual search filters (general text, tag, asset) and hands the resulting
     * per-entity criteria to {@code visitor}. Shared by search results and their totals so the
     * two can never diverge.
     */
    private void forEachEntitySearch(String tenantId, List<String> entityList, SearchCriteria criteria,
                                     SearchMatchContext matchContext, EntitySearchVisitor visitor) throws CloneNotSupportedException {

        List<SearchFilter> filters = criteria.getFilters();

        // --- Extract sinergiaGeneralSearch (virtual field, expanded per-entity) ---
        Object generalSearchValue = null;
        for (SearchFilter sf : filters) {
            if (ZOON_GENERAL_SEARCH.getCode().equals(sf.getFieldName())) {
                generalSearchValue = sf.getValue();
            }
        }
        final Object generalValue = generalSearchValue;
        filters.removeIf(sf -> ZOON_GENERAL_SEARCH.getCode().equals(sf.getFieldName()));

        Object folderSearchValue = null;
        for (SearchFilter sf : filters) {
            if (FolderInsertSearch.FIELD.equals(sf.getFieldName())) folderSearchValue = sf.getValue();
        }
        final Object folderValue = folderSearchValue;
        filters.removeIf(sf -> FolderInsertSearch.FIELD.equals(sf.getFieldName()));

        // --- Extract sinergiaTagSearch (virtual field: tag-name lookup → item-ID IN filter) ---
        Object tagSearchValue = null;
        for (SearchFilter sf : filters) {
            if (VIRTUAL_FIELD_TAG_SEARCH.equals(sf.getFieldName())) {
                tagSearchValue = sf.getValue();
            }
        }
        final Object tagValue = tagSearchValue;
        filters.removeIf(sf -> VIRTUAL_FIELD_TAG_SEARCH.equals(sf.getFieldName()));

        // --- Extract sinergiaAssetSearch (virtual field, expanded to structured properties) ---
        Object assetSearchValue = null;
        for (SearchFilter sf : filters) {
            if (VIRTUAL_FIELD_ASSET_SEARCH.equals(sf.getFieldName())) {
                assetSearchValue = sf.getValue();
            }
        }
        final Object assetValue = assetSearchValue;
        filters.removeIf(sf -> VIRTUAL_FIELD_ASSET_SEARCH.equals(sf.getFieldName()));

        // Con il campo «Cerca» i termini e i filtri tag/file espliciti formano un'unica
        // espressione (testo OPPURE tag OPPURE file, come prima); senza, vale il percorso legacy.
        List<String> generalTerms = List.of();
        if (generalValue != null) {
            generalTerms = GeneralSearch.terms(String.valueOf(generalValue));
            if (generalTerms.isEmpty() && !String.valueOf(generalValue).isBlank()) {
                generalTerms = List.of(String.valueOf(generalValue).trim());
            }
        }
        final boolean general = !generalTerms.isEmpty();
        matchContext.queryTerms = generalTerms;
        for (String term : generalTerms) {
            matchContext.tagMatchedItemIds.addAll(
                    matchContext.tagIdsByTerm.computeIfAbsent(term, t -> findTaggedItemIds(tenantId, t)));
        }

        // Tag search: resolve matching item IDs from tagInstances and add an IN filter on _id.
        // This is done once (not per-entity) because tags reference items cross-entity.
        Set<ObjectId> explicitTagIds = null;
        if (tagValue != null) {
            if (general) {
                explicitTagIds = findTaggedItemIds(tenantId, String.valueOf(tagValue));
                matchContext.tagMatchedItemIds.addAll(explicitTagIds);
            } else {
                matchContext.tagMatchedItemIds.addAll(addTagSearchFilter(criteria, tenantId, String.valueOf(tagValue)));
            }
        }

        SearchCriteria criteriaNew;
        for (String entityName : entityList) {
            List<SearchFilter> assetFilters = assetValue != null
                    ? createSinergiaAssetSearchFilter(entityName, assetValue, tenantId) : List.of();
            List<SearchFilter> assetProbeFilters = new ArrayList<>(assetFilters);
            if (general || assetValue != null || folderValue != null || matchContext.reference != null) {
                criteriaNew = criteria.clone();
                List<LookupFilterExpression> restrictions = new ArrayList<>(criteriaNew.getLookupRestrictions());
                if (matchContext.reference != null) {
                    restrictions.add(referenceRestriction(entityName, matchContext.reference, tenantId));
                }
                if (folderValue != null) {
                    criteriaNew.getFilters().addAll(FolderInsertSearch.filters(
                            sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId),
                            String.valueOf(folderValue)));
                }
                if (general) {
                    List<LookupFilterExpression> alternatives = new ArrayList<>();
                    alternatives.add(generalSearchExpression(entityName, generalTerms, tenantId, matchContext,
                            assetProbeFilters));
                    if (explicitTagIds != null && !explicitTagIds.isEmpty()) {
                        alternatives.add(GeneralSearch.leaf("_id", IN, new ArrayList<>(explicitTagIds)));
                    }
                    assetFilters.forEach(filter -> alternatives.add(LookupFilterExpression.leaf(filter)));
                    restrictions.add(LookupFilterExpression.group(true, alternatives));
                } else {
                    criteriaNew.getFilters().addAll(assetFilters);
                }
                criteriaNew.setLookupRestrictions(List.copyOf(restrictions));
            } else {
                criteriaNew = criteria;
            }
            visitor.visit(entityName, criteriaNew, assetProbeFilters);
        }
    }

    /** Identificativi delle istanze che hanno un tag il cui nome contiene il testo. */
    private Set<ObjectId> findTaggedItemIds(String tenantId, String tagText) {
        SearchCriteria tagCriteria = new SearchCriteria();
        SearchFilter nameFilter = new SearchFilter(DATA + PROPERTY_NAME, CONTAINS, AND, tagText);
        tagCriteria.setFilters(new ArrayList<>(List.of(nameFilter)));
        // Use a very large page size so all matching tag documents are retrieved, not just the first 10.
        tagCriteria.setPageNumber(0);
        tagCriteria.setPageSize(Integer.MAX_VALUE);

        Set<ObjectId> matchingItemIds = new HashSet<>();
        try {
            SearchResults<ItemDocument> tagResults =
                    mongoDbOutputPort.search(tagCriteria, tenantId, TAG + INSTANCES, ItemDocument.class);

            for (ItemDocument tagDoc : tagResults.getItems()) {
                Object entriesObj = tagDoc.getData().get(PROPERTY_ENTRIES);
                if (entriesObj instanceof List<?> entries) {
                    for (Object entryObj : entries) {
                        if (entryObj instanceof LinkedHashMap<?, ?> entry) {
                            Object taggedEntityObj = entry.get(TAGGED_ENTITY);
                            if (taggedEntityObj instanceof LinkedHashMap<?, ?> taggedEntity) {
                                Object itemIdObj = taggedEntity.get(PROPERTY_ITEM_ID);
                                if (itemIdObj instanceof String s && !s.isBlank()) {
                                    try {
                                        matchingItemIds.add(new ObjectId(s));
                                    } catch (IllegalArgumentException ignored) {
                                        log.debug("addTagSearchFilter: invalid ObjectId string in tag entry: {}", s);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("addTagSearchFilter: tag lookup failed for '{}': {}", tagText, e.getMessage());
        }
        return matchingItemIds;
    }

    /**
     * Queries the tagInstances collection for tags whose name contains {@code tagText},
     * collects the linked item IDs and adds an IN filter on {@code _id} to the given criteria.
     * If no matching tags are found, a never-match filter is added so that the search
     * returns no results (instead of silently returning everything).
     */
    private Set<ObjectId> addTagSearchFilter(SearchCriteria criteria, String tenantId, String tagText) {
        Set<ObjectId> matchingItemIds = findTaggedItemIds(tenantId, tagText);


        // Use OR_GROUPED so this IN constraint is OR-ed with the general/asset text-search
        // filters rather than AND-ed.  The intended semantics are: return items that match
        // the search text in any normal property OR have a tag whose name matches the text.
        SearchFilter idFilter = new SearchFilter();
        idFilter.setFieldName("_id");
        idFilter.setLogicalCondition(OR_GROUPED);
        if (matchingItemIds.isEmpty()) {
            // No tags match → this OR branch contributes nothing; other branches (general
            // text, asset) still apply.
            idFilter.setOperationType(EQ);
            idFilter.setValue("__tag_search_no_match__");
        } else {
            idFilter.setOperationType(IN);
            idFilter.setValue(new ArrayList<>(matchingItemIds));
        }
        criteria.getFilters().add(idFilter);
        return matchingItemIds;
    }

    /**
     * Returns CONTAINS filters for standalone and embedded uploaded-file metadata
     * ({@code data.resources.*} and {@code data.sinergiaFileAsset.<content>.assetList.resources.*})
     * and the entity's structured-property string fields (file names, extensions, etc.).
     *
     * <p>Uploaded assets are persisted under {@code data.resources} with keys such as
     * {@code originalFilename}, {@code fileExtension}, {@code description}, and
     * {@code externalLink}.  These fields are not part of the entity schema so they are
     * always added.  Structured-property string fields are added on top if the entity
     * defines any, so that both database-backed file metadata and model-defined file
     * properties are covered.</p>
     */
    private List<SearchFilter> createSinergiaAssetSearchFilter(String entityName, Object value, String tenantId) {
        List<String> fieldNameList = SearchAssetFields.forEntity(null);

        // Also include entity-defined structured-property string fields (additional file metadata)
        try {
            SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
            fieldNameList = SearchAssetFields.forEntity(sinergiaEntity);
            List<String> assetFields = fieldNameList;
            sinergiaEntity.getStructuredProperties().stream()
                    .flatMap(sp -> sp.getProperties().stream())
                    .filter(p -> p.isSearchable() && SinergiaProperty.ZoonPropertyType.STRING.equals(p.getType()))
                    .map(p -> DATA + p.getPropertyName())
                    .forEach(assetFields::add);
        } catch (Exception e) {
            log.debug("createSinergiaAssetSearchFilter: could not load entity '{}': {}", entityName, e.getMessage());
        }

        return SearchFilter.searchFilterSinergiaGeneralSearch(fieldNameList, value);
    }

    @Override
    public List<RelatedItem> getRelatedItems(String itemId, String tenantId, String collectionName) {
        if (itemId == null || !ObjectId.isValid(itemId)) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        ItemDocument itemDocument = getItemDocument(itemId, tenantId, collectionName);
        LinkedHashMap<String, Object> itemDocumentData = itemDocument.getData();

        SinergiaEntity sinergiaEntity = resolveEntityForRelatedItems(itemDocument, tenantId, collectionName);
        if (sinergiaEntity == null || sinergiaEntity.getProperties() == null || itemDocumentData == null) {
            return new ArrayList<>();
        }
        ArrayList<SinergiaProperty> propertyList = sinergiaEntity.getProperties();

        List<SinergiaProperty> zoonPropertyList = propertyList.stream()
                .filter(property -> property != null && property.getType() == WEAKREFERENCE)
                .toList();

        List<RelatedItem> response = new ArrayList<>();
        for (SinergiaProperty wekRefZoonProperty : zoonPropertyList) {

            String wekRefPropertyName = wekRefZoonProperty.getPropertyName();
            Object rawWeakRefValue = itemDocumentData.get(wekRefPropertyName);
            if (!(rawWeakRefValue instanceof List<?>)) {
                continue;
            }

            List<LinkedHashMap<String, Object>> weakRefValue = new ArrayList<>();
            for (Object weakReferenceValue : (List<?>) rawWeakRefValue) {
                if (weakReferenceValue instanceof LinkedHashMap<?, ?>) {
                    weakRefValue.add((LinkedHashMap<String, Object>) weakReferenceValue);
                }
            }
            int size = weakRefValue.size();
            ArrayList<Reference> entityReferenceList = wekRefZoonProperty.getEntityReferenceList();
            if (size == 0 || entityReferenceList == null) {
                continue;
            }

            for (Reference reference : entityReferenceList) {
                if (reference == null || reference.getId() == null) {
                    continue;
                }
                SinergiaEntity wekRefSinergiaEntityType = findEntityByIdOrNull(reference.getId(), tenantId);
                if (wekRefSinergiaEntityType == null) {
                    continue;
                }

                RelatedItem relatedItem = new RelatedItem();
                relatedItem.setColor(wekRefSinergiaEntityType.getColor());
                relatedItem.setEntityLabelMultilingual(wekRefSinergiaEntityType.getLabelSingle());
                relatedItem.setEntityName(wekRefSinergiaEntityType.getEntityName());

                SearchCriteria criteria = new SearchCriteria();
                SearchFilter searchFilter = new SearchFilter("data", EQ, AND, wekRefPropertyName);
                criteria.setFilters(List.of(searchFilter));
                relatedItem.setFilters(criteria);

                List<LinkedHashMap<String, Object>> itemList = new ArrayList<>();
                int limit = size < 4 ? size : 3;
                for (int i = 0; i < limit; i++) {
                    itemList.add(weakRefValue.get(i));
                }

                relatedItem.setItemList(itemList);

                response.add(relatedItem);
            }
        }

        return response;
    }

    /**
     * L'item conserva l'id della versione dell'entità con cui è stato creato: quando quella versione
     * viene ritirata, la ricerca per id fallisce e il pannello degli elementi correlati rispondeva 404
     * su un Documento perfettamente valido. Si ricade quindi sulla definizione corrente dell'entità,
     * risolta per nome, che è la sola fonte attendibile delle proprietà weak reference da mostrare.
     * Se nemmeno quella è risolvibile l'item esiste comunque: non ci sono correlati da elencare e il
     * chiamante riceve una lista vuota, non un "risorsa non trovata".
     */
    private SinergiaEntity resolveEntityForRelatedItems(ItemDocument itemDocument, String tenantId, String collectionName) {
        SinergiaEntity sinergiaEntity = findEntityByIdOrNull(itemDocument.getSinergiaEntityModelId(), tenantId);
        if (sinergiaEntity != null) {
            return sinergiaEntity;
        }
        String entityName = resolveEntityName(itemDocument, collectionName);
        if (StringUtils.isBlank(entityName)) {
            return null;
        }
        try {
            return sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
        } catch (ResourceNotFoundBusinessException | IllegalArgumentException e) {
            log.warn("getRelatedItems: nessuna definizione corrente per l'entità '{}': {}", entityName, e.getMessage());
            return null;
        }
    }

    /**
     * Le entità referenziate dalle weak reference possono essere state ritirate a loro volta:
     * un riferimento non più risolvibile va saltato, non fatto esplodere in un 404.
     */
    private SinergiaEntity findEntityByIdOrNull(ObjectId sinergiaEntityModelId, String tenantId) {
        if (sinergiaEntityModelId == null) {
            return null;
        }
        try {
            return sinergiaEntityUseCase.findById(sinergiaEntityModelId, tenantId);
        } catch (ResourceNotFoundBusinessException | IllegalArgumentException e) {
            log.debug("getRelatedItems: entità '{}' non più presente: {}", sinergiaEntityModelId, e.getMessage());
            return null;
        }
    }

    /**
     * Il nome dell'entità va letto dai dati dell'item; la collection ("DocumentoInstances") resta
     * l'ultima risorsa perché il chiamante può già averla normalizzata con il suffisso.
     */
    private String resolveEntityName(ItemDocument itemDocument, String collectionName) {
        LinkedHashMap<String, Object> data = itemDocument.getData();
        if (data != null) {
            Object entityName = data.get(PROPERTY_ENTITY_NAME);
            if (entityName instanceof String value && StringUtils.isNotBlank(value)) {
                return value;
            }
            Object entityJcrName = data.get("entityJcrName");
            if (entityJcrName instanceof String value && StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        if (StringUtils.isBlank(collectionName)) {
            return null;
        }
        return collectionName.endsWith(INSTANCES)
                ? collectionName.substring(0, collectionName.length() - INSTANCES.length())
                : collectionName;
    }

    @Override
    public ItemDocument getItemDocument(String itemId, String tenantId, String collectionName) {
        Optional<ItemDocument> optionalItemDocument = mongoDbOutputPort.findById(
                new ObjectId(itemId), tenantId, normalizeCollectionName(collectionName), ItemDocument.class);
        if (optionalItemDocument.isEmpty()) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        return optionalItemDocument.get();
    }

    /**
     * Permessi effettivi sull'item per l'utente corrente, calcolati con la stessa catena usata dalla
     * ricerca (definizione corrente dell'entità → Policy → ACE/Job → permessi). Le operazioni di
     * scrittura la usano per autorizzarsi lato server, senza fidarsi di quanto deciso dal client.
     */
    @Override
    public boolean isItemAccessible(String itemId, String entityName, String tenantId, Map<String, Object> currentUserInfo) {
        if (itemId == null || !ObjectId.isValid(itemId) || entityName == null) {
            return false;
        }
        try {
            return findItemByIdAcrossEntities(itemId, tenantId, currentUserInfo, List.of(entityName), true) != null;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public ItemPermissionsDTO getEffectiveItemPermissions(String itemId, String tenantId, String collectionName,
            Map<String, Object> currentUserInfo) {
        ItemDocument item = getItemDocument(itemId, tenantId, collectionName);
        ItemDTO dto = new ItemDTO();
        dto.setData(item.getData() != null ? item.getData() : new LinkedHashMap<>());
        refreshPermissionsFromLatestEntity(dto, item, tenantId, currentUserInfo, new HashMap<>());
        return dto.getPermissions() != null ? dto.getPermissions() : new ItemPermissionsDTO();
    }

    @Override
    public void updateItemDocument(ItemDocument itemDocument, String tenantId, String collectionName) {
        mongoDbOutputPort.update(itemDocument, tenantId, normalizeCollectionName(collectionName));
    }

    /**
     * I chiamanti passano il nome dell'entità ("Documento"), mentre le istanze vivono nella
     * collection omonima con suffisso "Instances". La normalizzazione deve stare in un unico
     * punto: quando lettura e scrittura la applicavano in modo diverso, l'update finiva su una
     * collection inesistente e falliva in silenzio restituendo comunque esito positivo.
     */
    private String normalizeCollectionName(String collectionName) {
        if (collectionName == null || collectionName.endsWith(INSTANCES)) {
            return collectionName;
        }
        return collectionName + INSTANCES;
    }

    @Override
    public LinkedHashMap<String, List<Object>> getPropertiesAvailableValues(String entityType, String[] split, String itemId, String tenantId, String collectionName, Map<String, Object> currentUserInfo) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        SinergiaEntity sinergiaEntity;
        ItemPermissionsDTO permissions;
        if (itemId == null || itemId.isBlank()) {
            sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityType, tenantId);
            permissions = getNewEntityCustom(entityType, null, null, null, null, tenantId, currentUserInfo).getPermissions();
        } else {
            ItemDocument item = getItemDocument(itemId, tenantId, collectionName);
            // Serve solo la definizione corrente: si risolve per nome. L'id salvato sull'item punta alla
            // versione di creazione, che findById non trova più appena l'entità viene modificata.
            String entityName = resolveEntityName(item, collectionName);
            if (StringUtils.isBlank(entityName)) {
                throw new ResourceNotFoundBusinessException("Entity name not resolvable for item: " + itemId,
                        RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
            }
            sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
            permissions = getEffectiveItemPermissions(itemId, tenantId, collectionName, currentUserInfo);
        }
        List<String> requested = Arrays.stream(split).map(String::trim).toList();
        List<SinergiaProperty> propertyList = sinergiaEntity.getProperties().stream()
                .filter(property -> requested.contains(property.getPropertyName()))
                .filter(property -> permissions != null && permissions.getVisible() != null
                        && permissions.getVisible().contains(property.getPropertyName()))
                .filter(property -> COMBOBOX.equals(property.getWidget()) || AUTOCOMPLETE.equals(property.getWidget()))
                .toList();

        LinkedHashMap<String, List<Object>> propertiesAvailableValuesMap = new LinkedHashMap<>();
        for (SinergiaProperty property : propertyList) {
            SinergiaProperty.ZoonPropertyOption propertyOption = property.getOption();
            if (property.getType().equals(WEAKREFERENCE)) {
                if (RULE.equals(propertyOption)) {
                    List<Object> ruleResponse = getRuleResponse(tenantId, property);
                    List<Object> itemMapList = new ArrayList<>();
                    for (Object itemObj : ruleResponse) {
                        Item item = (Item) itemObj;
                        Map<String, Object> itemMap = new HashMap<>();
                        Map<String, Object> weakRefMap = new HashMap<>();
                        weakRefMap.put(PROPERTY_ITEM_ID, item.getId());
                        SinergiaEntity sinergiaEntityWeakRef = sinergiaEntityUseCase.findById(item.getSinergiaEntityModelId(), tenantId);
                        weakRefMap.put(PROPERTY_ENTITY_NAME, sinergiaEntityWeakRef.getEntityName());
                        weakRefMap.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, sinergiaEntityWeakRef.getLabelMulti());
                        Multilingual value = new Multilingual((String) item.getPropertyValue(PROPERTY_DESCRIPTION));
                        weakRefMap.put(PROPERTY_REPR, value);
                        itemMap.put(KEY, weakRefMap);
                        itemMap.put(VALUE, value);
                        itemMapList.add(itemMap);
                    }
                    propertiesAvailableValuesMap.put(property.getPropertyName(), itemMapList);
                }
            } else {
                if (STRING.equals(propertyOption)) {
                    propertiesAvailableValuesMap.put(property.getPropertyName(),
                            it.csa.sinergia.engine.domain.utils.AvailableOptions.fromString(property.getStringValue()));
                } else if (RULE.equals(propertyOption)) {
                    List<Object> ruleResponse = getRuleResponse(tenantId, property);
                    propertiesAvailableValuesMap.put(property.getPropertyName(),
                            ruleResponse.stream().map(it.csa.sinergia.engine.domain.utils.AvailableOptions::normalize).toList());
                }
            }
        }

        return propertiesAvailableValuesMap;
    }

    private List<Object> getRuleResponse(String tenantId, SinergiaProperty property) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        Rule rule = ruleUseCase.findById(property.getRuleValueId(), tenantId);
        Map<String, Object> params = new HashMap<>();
        params.put(TENANT_ID, tenantId);
        return (List<Object>) sinergiaSDKUseCase.executeRule(rule.getName(), params);
    }

    @Override
    public List<ItemDTO> searchWeakreference(String entityType, String propertyName, String charactersToSearch, String tenantId, Map<String, Object> currentUserInfo) {
        return searchWeakreference(entityType, propertyName, charactersToSearch, tenantId,
                currentUserInfo, it.csa.sinergia.engine.domain.utils.LookupFilters.parse(List.of()));
    }

    @Override
    public List<ItemDTO> searchWeakreference(String entityType, String propertyName, String charactersToSearch,
            String tenantId, Map<String, Object> currentUserInfo,
            it.csa.sinergia.engine.domain.model.search.LookupFilterExpression filters) {
        return searchWeakreferencePage(entityType, propertyName, charactersToSearch, tenantId,
                currentUserInfo, filters, LookupPaging.DEFAULT_LIMIT, null).items();
    }

    private List<ItemDTO> searchAdvancedLookup(SearchCriteriaDTO request, String tenantId,
            Map<String, Object> currentUserInfo) {
        var context = request.getLookupContext();
        if (!context.isObject()) throw new IllegalArgumentException("Invalid lookup context");
        context.fieldNames().forEachRemaining(key -> {
            if (!Set.of("entityType", "propertyName", "charactersToSearch", "filters", "targetsOnly").contains(key))
                throw new IllegalArgumentException("Unknown lookup context field: " + key);
        });
        for (String key : List.of("entityType", "propertyName")) {
            if (!context.hasNonNull(key) || !context.get(key).isTextual() || context.get(key).asText().isBlank())
                throw new IllegalArgumentException("Missing lookup " + key);
        }
        if (context.has("charactersToSearch") && !context.get("charactersToSearch").isTextual())
            throw new IllegalArgumentException("Invalid lookup text");
        if (context.has("targetsOnly")) {
            if (!context.get("targetsOnly").isBoolean()) throw new IllegalArgumentException("Invalid lookup targetsOnly");
            if (context.get("targetsOnly").asBoolean()) {
                if (request.getFilters() != null && !request.getFilters().isEmpty())
                    throw new IllegalArgumentException("Lookup filters belong in lookupContext");
                return describeLookupTargets(context.get("entityType").asText(),
                        context.get("propertyName").asText(), tenantId);
            }
        }
        // The flat legacy filters must not become a second, less strict lookup channel.
        if (request.getFilters() != null && !request.getFilters().isEmpty())
            throw new IllegalArgumentException("Lookup filters belong in lookupContext");
        var expression = it.csa.sinergia.engine.domain.utils.LookupFilters.parse(
                context.has("filters") ? context.get("filters") : List.of());
        SearchCriteria options = new SearchCriteria();
        options.setSortOrder(request.getSortOrder());
        List<SearchFilter> scope = new ArrayList<>();
        SearchType type = request.getSearchType() == null ? SearchType.NORMAL : request.getSearchType();
        switch (type) {
            case NORMAL -> { }
            case MY_ITEMS -> scope.add(SearchFilter.searchFilterMyItems((String) currentUserInfo.get(CURRENT_PROFILE)));
            case FAVORITES -> scope.add(SearchFilter.searchFilterFavorites((String) currentUserInfo.get(CURRENT_PROFILE)));
            case OTHER_ITEMS -> {
                GroupModel group = groupManagementInterface.getGroupById((String) currentUserInfo.get(CURRENT_GROUP), tenantId);
                List<String> profiles = new ArrayList<>();
                for (RoleModel role : group.getChildrenRoles()) {
                    for (SinergiaProfileModel profile : profileManagementInterface.getProfileByRoleId(role.getId(), tenantId))
                        profiles.add(String.valueOf(profile.getId()));
                }
                scope.add(SearchFilter.searchFilterOtherItems(profiles));
            }
            default -> throw new IllegalArgumentException("Invalid lookup search type");
        }
        scope.forEach(filter -> filter.setLogicalCondition(AND_MANDATORY));
        options.setFilters(scope);
        // entityList and collectionName are deliberately ignored: only the current source
        // property's references (and their controlled descendants) define lookup scope.
        return searchWeakreferencePage(context.get("entityType").asText(), context.get("propertyName").asText(),
                context.path("charactersToSearch").asText(""), tenantId, currentUserInfo, expression,
                LookupPaging.DEFAULT_LIMIT, null, options).items();
    }

    /** Tipo collegabile risolto dalla proprietà corrente: dichiarato o discendente. */
    private record LookupTarget(SinergiaEntity entity, boolean includeDescendants, boolean descendant) { }

    /** Risolve sempre dalle definizioni correnti; ogni errore di risoluzione blocca la richiesta. */
    private Map<String, LookupTarget> resolveLookupTargets(SinergiaProperty weakRefProperty, String tenantId) {
        Map<String, LookupTarget> allowed = new TreeMap<>();
        List<SinergiaEntity> catalog = weakRefProperty.getEntityReferenceList().stream()
                .anyMatch(r -> r != null && Boolean.TRUE.equals(r.getIncludeDescendants()))
                ? sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId) : List.of();
        Map<ObjectId, SinergiaEntity> parents = new HashMap<>();
        Map<String, SinergiaEntity> currentParents = new HashMap<>();
        Set<String> includeDescendants = new HashSet<>();
        for (Reference reference : weakRefProperty.getEntityReferenceList()) {
            if (reference == null || reference.getId() == null)
                throw new IllegalArgumentException("Invalid lookup target");
            SinergiaEntity historical = sinergiaEntityUseCase.findById(reference.getId(), tenantId);
            if (historical == null) throw new IllegalArgumentException("Unknown lookup target");
            SinergiaEntity target = sinergiaEntityUseCase.findByNameLastVersion(historical.getEntityName(), tenantId);
            if (target == null) throw new IllegalArgumentException("Unknown current lookup target");
            if (Boolean.TRUE.equals(reference.getIncludeDescendants())) includeDescendants.add(target.getEntityName());
            allowed.put(target.getEntityName(), new LookupTarget(target, false, false));
        }
        allowed.replaceAll((name, t) -> new LookupTarget(t.entity(), includeDescendants.contains(name), false));
        for (SinergiaEntity candidate : catalog) {
            if (candidate.getStatus() == PUBLISHED && !allowed.containsKey(candidate.getEntityName())
                    && isLookupDescendant(candidate, includeDescendants, tenantId, parents, currentParents))
                allowed.put(candidate.getEntityName(), new LookupTarget(candidate, false, true));
        }
        return allowed;
    }

    /** Metadata dei soli tipi collegabili (una riga per tipo), senza item né filtri. */
    private List<ItemDTO> describeLookupTargets(String entityType, String propertyName, String tenantId) {
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityType, tenantId);
        if (sinergiaEntity == null || sinergiaEntity.getProperties() == null)
            throw new IllegalArgumentException("Unknown lookup entity");
        SinergiaProperty weakRefProperty = sinergiaEntity.getProperties().stream()
                .filter(property -> propertyName.equals(property.getPropertyName()) && property.getType() == WEAKREFERENCE)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown weakreference property"));
        if (weakRefProperty.getEntityReferenceList() == null || weakRefProperty.getEntityReferenceList().isEmpty())
            throw new IllegalArgumentException("Missing lookup targets");
        List<ItemDTO> targets = new ArrayList<>();
        resolveLookupTargets(weakRefProperty, tenantId).forEach((name, target) -> {
            ItemDTO dto = new ItemDTO();
            dto.getData().put("entityName", name);
            dto.getData().put("entityId", String.valueOf(target.entity().getId()));
            dto.getData().put("includeDescendants", target.includeDescendants());
            dto.getData().put("descendant", target.descendant());
            targets.add(dto);
        });
        return targets;
    }

    @Override
    public LookupPage searchWeakreferencePage(String entityType, String propertyName, String charactersToSearch,
            String tenantId, Map<String, Object> currentUserInfo,
            it.csa.sinergia.engine.domain.model.search.LookupFilterExpression filters, int limit, String cursor) {
        return searchWeakreferencePage(entityType, propertyName, charactersToSearch, tenantId,
                currentUserInfo, filters, limit, cursor, null);
    }

    private LookupPage searchWeakreferencePage(String entityType, String propertyName, String charactersToSearch,
            String tenantId, Map<String, Object> currentUserInfo,
            it.csa.sinergia.engine.domain.model.search.LookupFilterExpression filters, int limit, String cursor,
            SearchCriteria options) {
        limit = LookupPaging.limit(limit);
        LookupPaging.Position position = LookupPaging.decode(cursor);
        // Advanced saved searches still require the complete authorized list for their
        // existing session/pagination contract, including the requested per-type ordering.
        // They use bounded raw batches; autocomplete additionally bounds each request.
        boolean advanced = options != null;
        if (StringUtils.isBlank(tenantId) || StringUtils.isBlank(entityType) || StringUtils.isBlank(propertyName)
                || charactersToSearch == null || filters == null) {
            throw new IllegalArgumentException("Missing lookup parameters");
        }
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityType, tenantId);
        if (sinergiaEntity == null || sinergiaEntity.getProperties() == null)
            throw new IllegalArgumentException("Unknown lookup entity");
        SinergiaProperty weakRefProperty = sinergiaEntity.getProperties().stream()
                .filter(property -> propertyName.equals(property.getPropertyName()) && property.getType() == WEAKREFERENCE)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown weakreference property"));
        if (weakRefProperty.getEntityReferenceList() == null || weakRefProperty.getEntityReferenceList().isEmpty())
            throw new IllegalArgumentException("Missing lookup targets");
        var configured = it.csa.sinergia.engine.domain.utils.LookupFilters.configured(weakRefProperty.getFilters());
        it.csa.sinergia.engine.domain.utils.LookupFilters.validateCombined(List.of(configured, filters));
        Map<String, SinergiaEntity> allowed = new TreeMap<>();
        List<SinergiaEntity> catalog = weakRefProperty.getEntityReferenceList().stream()
                .anyMatch(r -> r != null && Boolean.TRUE.equals(r.getIncludeDescendants()))
                ? sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId) : List.of();
        Map<ObjectId, SinergiaEntity> parents = new HashMap<>();
        Map<String, SinergiaEntity> currentParents = new HashMap<>();
        Set<String> includeDescendants = new HashSet<>();
        for (Reference reference : weakRefProperty.getEntityReferenceList()) {
            if (reference == null || reference.getId() == null)
                throw new IllegalArgumentException("Invalid lookup target");
            SinergiaEntity historical = sinergiaEntityUseCase.findById(reference.getId(), tenantId);
            if (historical == null) throw new IllegalArgumentException("Unknown lookup target");
            SinergiaEntity target = sinergiaEntityUseCase.findByNameLastVersion(historical.getEntityName(), tenantId);
            if (target == null) throw new IllegalArgumentException("Unknown current lookup target");
            allowed.put(target.getEntityName(), target);
            if (Boolean.TRUE.equals(reference.getIncludeDescendants())) includeDescendants.add(target.getEntityName());
        }
        // Traverse the catalog once, not once per configured root; historical/current parent
        // resolutions are shared by every candidate and overlapping roots.
        for (SinergiaEntity candidate : catalog) {
            if (candidate.getStatus() == PUBLISHED
                    && isLookupDescendant(candidate, includeDescendants, tenantId, parents, currentParents))
                allowed.put(candidate.getEntityName(), candidate);
        }
        if (position != null && !allowed.containsKey(position.target()))
            throw new IllegalArgumentException("Lookup cursor target is outside configured scope");
        List<ItemDTO> result = new ArrayList<>();
        // Advanced searches: each target is queried sorted, then merged into one stable global order.
        var sortOrder = advanced ? options.getSortOrder() : null;
        boolean globalSort = sortOrder != null && StringUtils.isNotBlank(sortOrder.getFieldName());
        Map<ItemDTO, Object> sortKeys = new IdentityHashMap<>();
        int scanned = 0;
        int queries = 0;
        for (SinergiaEntity target : allowed.values()) {
            if (position != null && target.getEntityName().compareTo(position.target()) < 0) continue;
            ObjectId after = position != null && target.getEntityName().equals(position.target()) ? position.after() : null;
            int pageNumber = 0;
            while (true) {
                LookupPaging.Position resume = new LookupPaging.Position(target.getEntityName(), after);
                if (!advanced && (scanned >= LookupPaging.MAX_SCANNED || queries >= LookupPaging.MAX_QUERIES))
                    return new LookupPage(result, false, resume.encode());
                SearchCriteria criteria = new SearchCriteria();
                // A custom OR must never bypass target scope or the text entered by the user.
                List<SearchFilter> mandatory = new ArrayList<>(
                        advanced && options.getFilters() != null ? options.getFilters() : List.of());
                mandatory.add(new SearchFilter(DATA + PROPERTY_ENTITY_NAME, EQ, AND_MANDATORY, target.getEntityName()));
                if (!charactersToSearch.isBlank())
                    mandatory.add(new SearchFilter(DATA + PROPERTY_TITLE, CONTAINS, AND_MANDATORY, charactersToSearch));
                if (!advanced && after != null)
                    mandatory.add(new SearchFilter("_id", it.csa.sinergia.engine.domain.model.search.SearchOperationType.GT,
                            AND_MANDATORY, after));
                criteria.setFilters(mandatory);
                criteria.setLookupRestrictions(List.of(configured, filters));
                criteria.setPageSize(advanced ? LookupPaging.BATCH_SIZE
                        : Math.min(LookupPaging.BATCH_SIZE, LookupPaging.MAX_SCANNED - scanned));
                criteria.setPageNumber(pageNumber);
                criteria.setSortOrder(advanced ? options.getSortOrder() : new SearchSortOrder("_id", SearchSortDirection.ASC));
                criteria.setCountResults(false);
                queries++;
                SearchResults<ItemDocument> searchResults = mongoDbOutputPort.search(criteria, tenantId,
                        normalizeCollectionName(target.getEntityName()), ItemDocument.class);
                for (ItemDocument item : searchResults.getItems()) {
                    resume = new LookupPaging.Position(target.getEntityName(), after);
                    if (item.getId() == null || (!advanced && after != null && item.getId().compareTo(after) <= 0))
                        throw new IllegalStateException("Lookup batch is not ordered by unique item ID");
                    after = item.getId();
                    scanned++;
                    if (item.getData() == null || !target.getEntityName().equals(item.getData().get(PROPERTY_ENTITY_NAME)))
                        continue;
                    List<SinergiaPolicy> policies = getCurrentPoliciesForItem(item, target, tenantId);
                    // Technical, workflow-free entities without policies retain standard access.
                    // A workflow with an unresolved policy is always denied, never treated as public.
                    if ((item.getTaskSummary() != null || (target.getPolicies() != null && !target.getPolicies().isEmpty()))
                            && (policies.isEmpty() || zoonPolicyUseCase.getAceListFromPolicyList(
                                    policies, currentUserInfo, tenantId).isEmpty())) continue;
                    // Look ahead by one authorized item. Do not consume it in the returned cursor.
                    if (!advanced && result.size() == limit) return new LookupPage(result, false, resume.encode());
                    ItemDTO dto = mapToItemDTOWithJcrUUID(item, currentUserInfo);
                    refreshPermissionsFromLatestEntity(dto, item, tenantId, currentUserInfo, new HashMap<>());
                    removeUnreadableProperties(dto, target);
                    fillTitleFallback(dto, tenantId, allowed);
                    result.add(dto);
                    if (globalSort) sortKeys.put(dto, lookupSortValue(item, sortOrder.getFieldName()));
                }
                if (searchResults.getItems().size() < criteria.getPageSize()) break;
                if (advanced) pageNumber++;
            }
        }
        if (globalSort) {
            // Missing values follow MongoDB (first ascending, last descending); ties keep the
            // target/query order, so the result is deterministic.
            boolean asc = sortOrder.getDirection() == SearchSortDirection.ASC;
            result.sort((x, y) -> {
                int c = compareLookupSortValues(sortKeys.get(x), sortKeys.get(y));
                return asc ? c : -c;
            });
        }
        return new LookupPage(result, true, null);
    }

    private static Object lookupSortValue(ItemDocument item, String path) {
        try {
            Object current = item;
            for (String part : path.split("\\.")) {
                if (current == null) return null;
                if (current instanceof Map<?, ?> map) current = map.get(part);
                else if (current instanceof ItemDocument && ("_id".equals(part) || "id".equals(part))) current = item.getId();
                else current = new org.springframework.beans.BeanWrapperImpl(current).getPropertyValue(part);
            }
            if (current instanceof ObjectId oid) return oid.toHexString();
            if (current instanceof Multilingual m) return String.valueOf(m);
            if (current instanceof Enum<?> e) return e.name();
            return current;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Ascending order: null < numbers < strings < booleans < dates < other (by text). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static int compareLookupSortValues(Object a, Object b) {
        int ra = lookupSortRank(a), rb = lookupSortRank(b);
        if (ra != rb) return Integer.compare(ra, rb);
        if (a == null) return 0;
        if (a instanceof Number x && b instanceof Number y)
            return new java.math.BigDecimal(x.toString()).compareTo(new java.math.BigDecimal(y.toString()));
        if (a instanceof Date x && b instanceof Date y) return x.compareTo(y);
        if (a instanceof Comparable && a.getClass().equals(b.getClass())) return ((Comparable) a).compareTo(b);
        return String.valueOf(a).compareTo(String.valueOf(b));
    }

    private static int lookupSortRank(Object v) {
        if (v == null) return 0;
        if (v instanceof Number) return 1;
        if (v instanceof CharSequence) return 2;
        if (v instanceof Boolean) return 3;
        if (v instanceof Date) return 4;
        return 5;
    }

    private boolean isLookupDescendant(SinergiaEntity candidate, Set<String> targetNames, String tenantId,
            Map<ObjectId, SinergiaEntity> parents, Map<String, SinergiaEntity> currentParents) {
        Set<ObjectId> visited = new HashSet<>();
        ObjectId parentId = candidate.getParentId();
        while (parentId != null) {
            if (!visited.add(parentId)) throw new IllegalArgumentException("Cyclic lookup entity hierarchy");
            SinergiaEntity historical = parents.computeIfAbsent(parentId,
                    id -> sinergiaEntityUseCase.findById(id, tenantId));
            if (historical == null) throw new IllegalArgumentException("Unresolved lookup parent");
            SinergiaEntity parent = currentParents.computeIfAbsent(historical.getEntityName(),
                    name -> sinergiaEntityUseCase.findByNameLastVersionAnyStatus(name, tenantId));
            if (parent == null) throw new IllegalArgumentException("Unresolved current lookup parent");
            if (targetNames.contains(parent.getEntityName())) return true;
            parentId = parent.getParentId();
        }
        return false;
    }

    /**
     * Lookup rows carry the whole stored data map. Drop every configured property the current
     * profile cannot read so private values never reach the lookup response.
     */
    private void removeUnreadableProperties(ItemDTO dto, SinergiaEntity entity) {
        if (dto.getData() == null) {
            return;
        }
        // Allowlist: only metadata and properties readable by the profile survive. Structured
        // children and fields no longer in the current definition are dropped with the rest.
        Set<String> keep = new HashSet<>(Set.of(PROPERTY_ITEM_ID, PROPERTY_ENTITY_NAME, PROPERTY_TITLE,
                PROPERTY_REPR, "jcrUUID", "entityId"));
        if (dto.getPermissions() != null && dto.getPermissions().getVisible() != null) {
            keep.addAll(dto.getPermissions().getVisible());
        }
        dto.getData().keySet().removeIf(key -> !keep.contains(key));
    }

    @Override
    public Object getEntityForLog(String itemId, String collectionName, String tenantId) {
        ItemDocument itemDocument = getItemDocument(itemId, tenantId, collectionName);
        LinkedHashMap<String, Object> entityForLog = new LinkedHashMap<>();
        entityForLog.put(PROPERTY_ITEM_ID, itemId);
        String title = resolveTitleForLog(itemDocument, tenantId);
        entityForLog.put(PROPERTY_REPR, new Multilingual(title));
        entityForLog.put(PROPERTY_ENTITY_NAME, collectionName);
        entityForLog.put(PROPERTY_TITLE, title);
        entityForLog.put(PROPERTY_WORKFLOW_PROPERTY_STATE, workflowStateForLog(itemDocument));
        return entityForLog;
    }

    /**
     * Titolo da registrare nel log dell'attività utente.
     *
     * <p>Usa la stessa risoluzione della lettura ({@link ItemTitleResolver}) e non il solo campo
     * persistito: gli item scritti prima che il titolo venisse salvato, o da percorsi che non lo
     * calcolano, hanno {@code data.title} vuoto e finirebbero nella Storia senza titolo.</p>
     */
    private String resolveTitleForLog(ItemDocument itemDocument, String tenantId) {
        LinkedHashMap<String, Object> data = itemDocument.getData();
        if (data == null) {
            return null;
        }
        return ItemTitleResolver.resolve(data, findEntityForItem(itemDocument, tenantId));
    }

    /**
     * Definizione corrente dell'entità dell'item, risolta per nome e, se il documento non lo
     * riporta, per id del modello. Restituisce {@code null} quando non è recuperabile: il titolo
     * ripiega allora sul valore persistito, senza far fallire la registrazione del log.
     */
    private SinergiaEntity findEntityForItem(ItemDocument itemDocument, String tenantId) {
        LinkedHashMap<String, Object> data = itemDocument.getData();
        Object entityName = data != null ? data.get(PROPERTY_ENTITY_NAME) : null;
        if (entityName instanceof String name && !name.isBlank()) {
            try {
                return sinergiaEntityUseCase.findByNameLastVersion(name, tenantId);
            } catch (Exception e) {
                log.debug("findEntityForItem: entità '{}' non risolvibile per nome: {}", name, e.getMessage());
            }
        }
        if (itemDocument.getSinergiaEntityModelId() != null) {
            try {
                return sinergiaEntityUseCase.findById(itemDocument.getSinergiaEntityModelId(), tenantId);
            } catch (Exception e) {
                log.debug("findEntityForItem: entità {} non risolvibile per id: {}",
                        itemDocument.getSinergiaEntityModelId(), e.getMessage());
            }
        }
        return null;
    }

    /**
     * Stato di workflow da registrare nel log, vuoto quando l'item non ha un workflow.
     *
     * <p>Senza questo ripiego l'intera lettura dei dati per il log fallirebbe per gli item senza
     * workflow, e il chiamante userebbe un ripiego privo di titolo.</p>
     */
    private Multilingual workflowStateForLog(ItemDocument itemDocument) {
        try {
            Multilingual state = itemDocument.getWorkflowStateMultilingualLabel();
            return state != null ? state : new Multilingual();
        } catch (Exception e) {
            log.debug("workflowStateForLog: stato workflow non disponibile: {}", e.getMessage());
            return new Multilingual();
        }
    }

    /**
     * Catalogo dei tab del Client: solo le entità che l'utente può aprire come tab autonomo.
     */
    @Override
    public List<LinkedHashMap<String, Object>> getAllCustomEntitiesForProfile(Map<String, Object> currentUserInfo, String tenantId) {
        return collectCustomEntitiesForProfile(currentUserInfo, tenantId, true, false);
    }

    @Override
    public List<LinkedHashMap<String, Object>> getAllSearchableEntitiesForProfile(Map<String, Object> currentUserInfo, String tenantId) {
        return collectCustomEntitiesForProfile(currentUserInfo, tenantId, false, true);
    }

    @Override
    public List<LinkedHashMap<String, Object>> getReferenceSearchEntitiesForProfile(
            Map<String, Object> currentUserInfo, String tenantId) {
        if (StringUtils.isBlank(tenantId) || currentUserInfo == null || currentUserInfo.isEmpty())
            throw new IllegalArgumentException("Missing reference search identity");
        List<SinergiaEntity> definitions = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
        List<LinkedHashMap<String, Object>> searchable = getAllSearchableEntitiesForProfile(currentUserInfo, tenantId);
        Set<String> names = searchable.stream().map(e -> (String) e.get(KEY)).collect(Collectors.toSet());
        Set<String> targets = ReferenceSearchCatalog.targetNames(definitions, names,
                id -> sinergiaEntityUseCase.findByIdNotDeleted(id, tenantId));
        return searchable.stream().filter(e -> targets.contains(e.get(KEY)))
                .sorted(Comparator.comparing(e -> (String) e.get(KEY))).toList();
    }

    /** Righe lette per blocco nella selezione delle destinazioni. */
    static final int REFERENCE_TARGET_BATCH = 500;

    /*
     * Limiti della ricerca per referenza (misurati su Mongo: tempi lineari, ~1,5 s fra selezione e
     * pagina a 50.000 destinazioni visibili; la query si avvicina ai 16 MB di Mongo oltre ~400.000
     * valori). Superarli rifiuta la richiesta con un codice esplicito, mai risultati parziali.
     */
    @org.springframework.beans.factory.annotation.Value("${sinergia.engine.config.search.reference.max-targets:50000}")
    private int referenceMaxTargets = 50_000;
    @org.springframework.beans.factory.annotation.Value("${sinergia.engine.config.search.reference.max-scanned:500000}")
    private int referenceMaxScanned = 500_000;
    @org.springframework.beans.factory.annotation.Value("${sinergia.engine.config.search.reference.max-constraint-values:250000}")
    private int referenceMaxConstraintValues = 250_000;

    /** Solo per i test costruiti a mano (senza contesto Spring). */
    void setReferenceSearchLimits(int maxTargets, int maxScanned, int maxConstraintValues) {
        this.referenceMaxTargets = maxTargets;
        this.referenceMaxScanned = maxScanned;
        this.referenceMaxConstraintValues = maxConstraintValues;
    }

    /**
     * Istanze dell'entità destinazione accessibili al chiamante che soddisfano tutti i criteri,
     * in ordine di {@code _id}. L'entità deve essere nel catalogo delle destinazioni del profilo;
     * i criteri sono validati sui campi ricercabili correnti. Le ACL sono un post-filtro (stessa
     * regola di {@code search()}, condivisione inclusa): la scansione prosegue a blocchi con
     * cursore sull'identificativo e non si ferma a un blocco accorciato dai permessi. Un campo
     * usato nei criteri deve essere leggibile sull'istanza, altrimenti l'istanza non corrisponde.
     */
    @Override
    public List<ObjectId> findReferenceTargetIds(String entityName, List<SearchFilter> criteria, String tenantId,
                                                 Map<String, Object> currentUserInfo) {
        if (StringUtils.isBlank(entityName))
            throw new IllegalArgumentException("Missing reference target entity");
        boolean allowed = getReferenceSearchEntitiesForProfile(currentUserInfo, tenantId).stream()
                .anyMatch(e -> entityName.equals(e.get(KEY)));
        if (!allowed) throw new IllegalArgumentException("Reference target entity not available");
        SinergiaEntity entity = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
        if (entity == null) throw new IllegalArgumentException("Reference target entity not found");
        ReferenceTargetCriteria.Validated validated = ReferenceTargetCriteria.validate(entity, criteria);
        String profileId = currentProfileId(currentUserInfo);
        Map<String, SinergiaEntity> entityCache = new HashMap<>(Map.of(entityName, entity));
        Map<List<SinergiaPolicy>, Boolean> aceCache = new HashMap<>();
        Map<List<Object>, Boolean> readableCache = new HashMap<>();
        List<ObjectId> result = new ArrayList<>();
        ObjectId after = null;
        long scanned = 0;
        while (true) {
            List<SearchFilter> filters = new ArrayList<>(validated.filters());
            filters.add(new SearchFilter(DATA + PROPERTY_ENTITY_NAME, EQ, AND_MANDATORY, entityName));
            if (after != null)
                filters.add(new SearchFilter("_id", it.csa.sinergia.engine.domain.model.search.SearchOperationType.GT,
                        AND_MANDATORY, after));
            SearchCriteria batch = new SearchCriteria();
            batch.setFilters(filters);
            batch.setPageNumber(0);
            batch.setPageSize(REFERENCE_TARGET_BATCH);
            batch.setSortOrder(new SearchSortOrder("_id", SearchSortDirection.ASC));
            batch.setCountResults(false);
            List<ItemDocument> items = mongoDbOutputPort.searchProjected(batch, tenantId,
                    normalizeCollectionName(entityName), ItemDocument.class,
                    "_id", "taskSummary", DATA + PROPERTY_ENTITY_NAME, DATA + ItemCollaborators.PROPERTY_COLLABORATORS);
            // Limiti verificati durante la scansione: si interrompe appena superati, senza leggere il resto.
            if (!items.isEmpty() && scanned >= referenceMaxScanned)
                throw new ReferenceSearchLimitException(ReferenceSearchLimitException.TOO_MANY_CANDIDATES);
            scanned += items.size();
            for (ItemDocument item : items) {
                if (item.getId() == null || (after != null && item.getId().compareTo(after) <= 0))
                    throw new IllegalStateException("Reference target batch is not ordered by unique item ID");
                after = item.getId();
                if (item.getData() == null || !entityName.equals(item.getData().get(PROPERTY_ENTITY_NAME))) continue;
                List<SinergiaPolicy> policies = getCurrentPoliciesForItem(item, entity, tenantId);
                String sharedAccess = ItemCollaborators.accessOf(item.getData(), profileId);
                boolean visible = item.getTaskSummary() == null || sharedAccess != null
                        || (!policies.isEmpty() && aceCache.computeIfAbsent(policies, p ->
                        !zoonPolicyUseCase.getAceListFromPolicyList(p, currentUserInfo, tenantId).isEmpty()));
                if (!visible) continue;
                if (!validated.empty() && !readableCache.computeIfAbsent(Arrays.asList(policies, sharedAccess),
                        key -> readableFields(item, entityName, tenantId, currentUserInfo, entityCache)
                                .containsAll(validated.fieldNames()))) continue;
                result.add(item.getId());
                if (result.size() > referenceMaxTargets)
                    throw new ReferenceSearchLimitException(ReferenceSearchLimitException.TOO_MANY_TARGETS);
            }
            if (items.size() < REFERENCE_TARGET_BATCH) return result;
        }
    }

    /** Campi leggibili sull'istanza: stessa risoluzione dei permessi esposti al Client. */
    private List<String> readableFields(ItemDocument item, String entityName, String tenantId,
                                        Map<String, Object> currentUserInfo, Map<String, SinergiaEntity> entityCache) {
        ItemDTO probe = new ItemDTO();
        probe.getData().put(PROPERTY_ENTITY_NAME, entityName);
        refreshPermissionsFromLatestEntity(probe, item, tenantId, currentUserInfo, entityCache);
        return probe.getPermissions() != null && probe.getPermissions().getVisible() != null
                ? probe.getPermissions().getVisible() : List.of();
    }

    /**
     * Entità di primo livello accessibili al profilo a prescindere dalla presenza nel catalogo.
     * Serve a chi deve coprire tutti gli item visibili all'utente (per esempio l'ambito di ricerca
     * dei grafici delle attività): nascondere un tab non deve far sparire i suoi item dai conteggi.
     */
    @Override
    public List<LinkedHashMap<String, Object>> getAllAccessibleEntitiesForProfile(Map<String, Object> currentUserInfo, String tenantId) {
        return collectCustomEntitiesForProfile(currentUserInfo, tenantId, false, false);
    }

    private List<LinkedHashMap<String, Object>> collectCustomEntitiesForProfile(Map<String, Object> currentUserInfo, String tenantId,
            boolean onlyClientCatalog, boolean searchableOnly) {
        List<SinergiaEntity> sinergiaEntityList = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
        // Un'entità usata come "contents" di un'altra E priva di ricerca/creazione autonoma
        // (embedded asset come DocumentoAsset, o contenitore di gerarchia come Fascicolo/Archivio)
        // non è un'entità di primo livello: si raggiunge solo navigando dal genitore, mai come tab
        // autonomo. Non basta essere "contents" di un'altra entità: Documento è contenuto in
        // Fascicolo ma resta ricercabile/creabile in autonomia, quindi deve restare un tab.
        // Prima di questo fix, abilitare permessi/ACE sull'entità figlia (es. per la policy
        // "permessi_cartella" di Archivio) la faceva comparire anche come tab indipendente.
        Set<String> contentOnlyEntityNames = collectContentOnlyEntityNames(sinergiaEntityList);
        List<LinkedHashMap<String, Object>> response = new ArrayList<>();
        for (SinergiaEntity sinergiaEntity : sinergiaEntityList) {
            // I permessi non rendono pubblica una bozza: nel Client devono apparire solo le
            // entità effettivamente pubblicate. L'assenza dello stato non dà accesso.
            if (sinergiaEntity.getStatus() != PUBLISHED) {
                continue;
            }
            // Pubblicazione e presenza nel catalogo sono due decisioni distinte: un'entità può
            // essere pubblicata (quindi definizione stabile, versionata, utilizzabile a runtime e
            // creabile dentro una cartella) senza avere un tab proprio nel Client. Il flag non
            // sostituisce i permessi: toglierlo nasconde il tab, non concede nulla.
            if (onlyClientCatalog && !sinergiaEntity.isShownInClientCatalog()) {
                continue;
            }
            if (searchableOnly && !sinergiaEntity.isSearchable()) {
                continue;
            }
            if (contentOnlyEntityNames.contains(sinergiaEntity.getEntityName())) {
                continue;
            }
            ArrayList<SinergiaPolicy> entityPolicies = sinergiaEntity.getPolicies();
            if (entityPolicies == null || entityPolicies.isEmpty()) {
                continue;
            }
            List<SinergiaAce> aceListFromPolicyList = zoonPolicyUseCase.getAceListFromPolicyList(entityPolicies, currentUserInfo, tenantId);
            if (!aceListFromPolicyList.isEmpty()) {
                LinkedHashMap<String, Object> customEntity = new LinkedHashMap<>();
                customEntity.put(KEY, sinergiaEntity.getEntityName());
                customEntity.put(TYPE, sinergiaEntity.getTemplateHtml().toString());
                customEntity.put(LABEL_MULTILINGUAL, sinergiaEntity.getLabelMulti());
                // Il Client usa questo flag per instradare il tab verso la vista di navigazione
                // gerarchica a cartelle (albero + lista foglie) invece della tabella di ricerca
                // generica: senza, non ha modo di distinguere un'entità cartella da una qualunque.
                customEntity.put(ZOON_FOLDER, sinergiaEntity.isSinergiaFolder());
                response.add(customEntity);
            }
        }
        return response;
    }

    /**
     * Nomi delle entità referenziate come "contents" da qualunque altra entità (embedded o
     * byReference) E che non sono ricercabili né creabili in autonomia: solo queste non devono
     * comparire come tab di primo livello, perché si aprono esclusivamente dal genitore.
     * Un'entità content-riferita ma searchable/creatable (es. Documento dentro Fascicolo) resta
     * un'entità di primo livello a tutti gli effetti e mantiene il proprio tab.
     */
    private Set<String> collectContentOnlyEntityNames(List<SinergiaEntity> sinergiaEntityList) {
        Map<String, SinergiaEntity> entityByName = new HashMap<>();
        for (SinergiaEntity sinergiaEntity : sinergiaEntityList) {
            entityByName.put(sinergiaEntity.getEntityName(), sinergiaEntity);
        }

        Set<String> referencedContentNames = new HashSet<>();
        for (SinergiaEntity sinergiaEntity : sinergiaEntityList) {
            if (sinergiaEntity.getContents() == null) {
                continue;
            }
            for (SinergiaContent content : sinergiaEntity.getContents()) {
                if (content != null && content.getContent() != null && content.getContent().getName() != null) {
                    referencedContentNames.add(content.getContent().getName());
                }
            }
        }

        Set<String> contentOnlyEntityNames = new HashSet<>();
        for (String contentName : referencedContentNames) {
            SinergiaEntity contentEntity = entityByName.get(contentName);
            if (contentEntity != null && !contentEntity.isSearchable() && !contentEntity.isCreatable()) {
                contentOnlyEntityNames.add(contentName);
            }
        }
        return contentOnlyEntityNames;
    }

    @Override
    public ItemDTO getNewEntityCustom(String entityType, String containerId, String itemIdOrigin, String textOrigin, String parentId, String tenantId, Map<String, Object> currentUserInfo) {
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityType, tenantId);

        // Policy del nodo Start risolta sulla definizione dell'entità richiesta (fail-closed), non sulla
        // relazione globale: questa può contenere altre entità o versioni ritirate della stessa policy.
        SinergiaPolicy policyStart = StartNodePolicyResolver.resolve(sinergiaEntity);
        // Riallineamento alla definizione corrente dei job dell'entità: le copie incorporate nelle
        // ACE restano ferme alla versione presente quando la policy è stata salvata.
        List<SinergiaJob> jobListFromAceList = zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(
                zoonPolicyUseCase.getJobListFromAceList(policyStart.getAces(), currentUserInfo, tenantId),
                sinergiaEntity);

        List<SinergiaPermission> permissionListFromJobList = zoonPolicyUseCase.getPermissionListFromJobList(jobListFromAceList);
        ItemPermissionsDTO permissionsItemDTO = getPermissionsItemDTO(
                resolveLatestPermissionDefinitions(permissionListFromJobList, sinergiaEntity), sinergiaEntity);
        injectEntityFlagPermissions(permissionsItemDTO, sinergiaEntity);
        injectContentEntityFieldPermissions(permissionsItemDTO, sinergiaEntity, tenantId, currentUserInfo);

        List<String> propertyListFromPermissionList = zoonPolicyUseCase.getPropertyListFromPermissionList(permissionListFromJobList);
        List<String> structuredPropertyListFromPermissionList = zoonPolicyUseCase.getStructuredPropertyListFromPermissionList(permissionListFromJobList);
        LinkedHashMap<String, Object> data = getDataItemDTO(sinergiaEntity, tenantId, currentUserInfo, propertyListFromPermissionList, structuredPropertyListFromPermissionList);

        List<SinergiaAction> actionListFromJobList = zoonPolicyUseCase.getActionListFromJobList(jobListFromAceList);
        // Fallback: only when the start node policy has NO ACEs configured at all (i.e. the workflow has
        // not yet been set up), surface SALVA actions from the entity's own policies so the item can be
        // created.  If the start node does have ACEs but none match the current user, we do NOT fall
        // back — that is an intentional access-control decision and the user should see an empty action list.
        if (actionListFromJobList.isEmpty() && policyStart.getAces().isEmpty()) {
            actionListFromJobList = zoonPolicyUseCase.getActionListFromJobList(
                            zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(
                                    zoonPolicyUseCase.getJobListFromPolicyList(sinergiaEntity.getPolicies(), currentUserInfo, tenantId),
                                    sinergiaEntity))
                    .stream()
                    .filter(a -> a.getType() == SinergiaAction.ZoonActionType.SALVA)
                    .collect(Collectors.toList());
        }
        List<ItemActionDTO> actionsItemDTO = getActionsItemDTO(actionListFromJobList);

        LinkedHashMap<String, List<String>> requiredAssetItemDTO = getRequiredAssetItemDTO(sinergiaEntity, tenantId, currentUserInfo);

        ItemDTO itemDTO = new ItemDTO(data, permissionsItemDTO, actionsItemDTO, requiredAssetItemDTO,
                sinergiaEntity.getEntityName().equals(ZOON_NOTE) ? NOTE : ENTITY, sinergiaEntity.getId(), null,
                new ArrayList<>(), new ArrayList<>());
        // Fase gerarchia a cartelle: il padre scelto dall'utente in fase di creazione (via la
        // creationOptions/UI del browser gerarchico) viene solo "proposto" qui, cosi il client lo
        // riporta indietro invariato sull'ItemDTO al momento del salvataggio. La validazione reale
        // (ammissibilità del tipo, permesso addable, profondità) avviene sempre e soltanto in
        // ItemSaveService.applyHierarchyOnCreate, mai qui: nessuna scrittura avviene in questa chiamata.
        if (parentId != null && ObjectId.isValid(parentId)) {
            itemDTO.setSinergiaParentId(new ObjectId(parentId));
        }
        return itemDTO;
    }

    @Override
    public Boolean deleteContainedEntity(String containerId, String itemId, String tenantId, String collectionName) {
        return mongoDbOutputPort.deleteById(new ObjectId(itemId), tenantId, collectionName);
    }

    @Override
    public InfoDTO getInfo(String currentUserId, String tenantId) {
        InfoDTO infoDTO = new InfoDTO();
        SinergiaProfileModel  userProfile = null;
        try{
            InfoUserDTO userDTO = new InfoUserDTO();
            UserModel user = userManagementInterface.getUserByKeycloakId(currentUserId, tenantId);
            userDTO.setUserId(user.getId());
            userDTO.setUsername(user.getUsername());
            userDTO.setEmail(user.getEmail());
            userDTO.setFirstName(user.getFirstName());
            userDTO.setSurname(user.getLastName());
            List<SinergiaProfileModel> profileByUserIdList = profileManagementInterface.getProfileByUserId(user.getId(), tenantId);
            List<String> profileIdList = new ArrayList<>();
            profileByUserIdList.forEach(profile -> profileIdList.add(profile.getId().toString()));
            userDTO.setProfileIdList(profileIdList);
            //todo controllare -> da eliminare
            userDTO.setEnabledChangePassword(false);

            infoDTO.setUser(userDTO);

            InfoProfileDTO infoProfileDTO = new InfoProfileDTO();

            if(user.getDefaultProfile()!= null && user.getDefaultProfile().getEnabled()){

                String profileId = user.getDefaultProfile().getId().toString();
                userProfile = profileManagementInterface.getProfileById(profileId, tenantId);

                infoProfileDTO.setProfileId(profileId);
                infoProfileDTO.setName(userProfile.getName());
                infoProfileDTO.setDescriptionMultilingual(new Multilingual(userProfile.getLabel()));
                infoProfileDTO.setUserId(user.getId());
                infoProfileDTO.setRoleId(String.valueOf(userProfile.getRoleId()));
            }else{
                for (String profileId : profileIdList) {

                    SinergiaProfileModel profileById = profileManagementInterface.getProfileById(profileId, tenantId);

                    if (profileById.getEnabled()) {
                        userProfile = profileById;
                        infoProfileDTO.setProfileId(profileId);
                        infoProfileDTO.setName(profileById.getName());
                        infoProfileDTO.setDescriptionMultilingual(new Multilingual(profileById.getLabel()));
                        infoProfileDTO.setUserId(user.getId());
                        infoProfileDTO.setRoleId(String.valueOf(profileById.getRoleId()));
                        break;
                    }
                }
            }

            infoDTO.setProfile(infoProfileDTO);

            InfoRoleDTO infoRoleDTO = new InfoRoleDTO();
            String roleId = null;

            if (userProfile != null) {
                roleId = userProfile.getRoleId().toHexString();
            }else{
                throw new BusinessRuleViolationException("No active profile found for user: " + user.getId() + " in tenant: " + tenantId, BUSINESS_RULE_VIOLATION_ERROR_CODE);
            }

            infoRoleDTO.setRoleId(roleId);
            RoleModel role = roleManagementInterface.getRoleById(roleId, tenantId);
            infoRoleDTO.setName(role.getName());
            infoRoleDTO.setDescriptionMultilingual(new Multilingual(role.getLabel()));
            String applicationRoleKey = role.getApplicationRoleKey();
            infoRoleDTO.setRoleDefinitionId(applicationRoleKey);
            infoRoleDTO.setGroupId(role.getAssociatedGroupName());
            infoRoleDTO.setProfileIdList(profileIdList);

            infoDTO.setRole(infoRoleDTO);

            InfoRoleDefinitionDTO infoRoleDefinitionDTO = new InfoRoleDefinitionDTO();
            infoRoleDefinitionDTO.setRoleDefinitionId(applicationRoleKey);
            SinergiaApplicationRole zoonApplicationRole = zoonApplicationRoleUseCase.findById(new ObjectId(applicationRoleKey), tenantId);
            infoRoleDefinitionDTO.setName(zoonApplicationRole.getRoleName());
            infoRoleDefinitionDTO.setDescriptionMultilingual(new Multilingual(zoonApplicationRole.getDescription()));

            infoDTO.setRoleDefinition(infoRoleDefinitionDTO);

            InfoGroupDTO infoGroupDTO = new InfoGroupDTO();
            String groupId = role.getAssociatedGroupId();
            infoGroupDTO.setGroupId(groupId);
            GroupModel groupById = groupManagementInterface.getGroupById(groupId, tenantId);
            infoGroupDTO.setName(groupById.getName());
            infoGroupDTO.setDescriptionMultilingual(new Multilingual(groupById.getLabel()));
            List<String> roleIdList = new ArrayList<>();
            groupById.getChildrenRoles().stream().forEach(roleModel -> roleIdList.add(roleModel.getId()));
            infoGroupDTO.setRoleIdList(roleIdList);
            infoGroupDTO.setParentGroupId(groupById.getParentId());
            List<String> childrenGroupIdList = new ArrayList<>();
            groupById.getChildrenGroups().forEach(childrenGroup -> childrenGroupIdList.add(childrenGroup.getId()));
            infoGroupDTO.setChildrenGroupIdList(childrenGroupIdList);

            infoDTO.setGroup(infoGroupDTO);

            //todo controllare -> da eliminare
            InfoRoleDefinitionAdminDTO infoRoleDefinitionAdminDTO = new InfoRoleDefinitionAdminDTO();
            //infoDTO.setRoleDefinitionAdmin(infoRoleDefinitionAdminDTO);
            infoDTO.setUseActiveDirectory(false);
            infoDTO.setSuperAdmin(false);
        }catch (Exception e){
            log.error("Error getting info", e);
            throw new TechnicalException("Error getting info", TECHNICAL_ERROR_GETTING_USER_INFO, e);
        }


        return infoDTO;
    }

    private LinkedHashMap<String, Object> getDataItemDTO(SinergiaEntity sinergiaEntity, String tenantId, Map<String, Object> currentUserInfo, List<String> propertyListFromPermissionList, List<String> structuredPropertyListFromPermissionList) {

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put(PROPERTY_ITEM_ID, null);
        data.put("jcrUUID", null);                          // Angular alias for itemId
        data.put(PROPERTY_FAVORITE, "0");
        data.put(PROPERTY_HAS_COLLABORATOR, "0");
        data.put(PROPERTY_IS_COLLABORATOR, "0");
        data.put(PROPERTY_MATCHING_SEARCH, List.of());
        data.put(PROPERTY_CONTAINER_ID, null);
        data.put("containerJcrUUID", null);                 // Angular alias for containerId
        data.put(PROPERTY_ENTITY_NAME, sinergiaEntity.getEntityName());
        data.put("entityJcrName", sinergiaEntity.getEntityName()); // Angular alias for entityName
        data.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, sinergiaEntity.getLabelSingle());
        data.put(PROPERTY_TITLE, null);
        data.put(PROPERTY_REPR, null);

        //todo da verificare
        data.put(PROPERTY_ROLE_ID, "entityContainerId");
        data.put(PROPERTY_GROUP_ID, "entityContainerEntityContainerId");

        propertyListFromPermissionList.forEach(property -> data.put(property, null));

        structuredPropertyListFromPermissionList.forEach(strProp -> data.put(strProp, List.of()));

        data.put(PROPERTY_WORKFLOW, List.of());

        ArrayList<SinergiaContent> contents = sinergiaEntity.getContents();
        LinkedHashMap<String, Object> sinergiaFileAsset = new LinkedHashMap<>();
        for (SinergiaContent zoonContent : contents) {
            // Contenuto per riferimento (navigazione a cartelle): l'item figlio ha identità
            // propria e non va materializzato come asset embedded nel padre.
            if (Boolean.TRUE.equals(zoonContent.getByReference())) continue;
            Reference content = zoonContent.getContent();
            String name = content.getName();
            LinkedHashMap<String, Object> asset = new LinkedHashMap<>();
            asset.put(PROPERTY_ENTITY_NAME, name);
            asset.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, new LabelTranslationDTO(content.getLabelIT(), content.getLabelEN()));
            // Un item nuovo non ha ancora nessun allegato: la lista parte vuota.
            // Inserire qui un elemento segnaposto (getItemAsset) produceva nel Client UI una riga
            // Asset vuota, non eliminabile e mai riusata dall'upload (che accoda sempre una nuova
            // voce), quindi il primo file caricato compariva come seconda riga.
            // Il contenitore sinergiaFileAsset e la voce per ogni entità contenuta restano presenti:
            // il form di upload si costruisce dalla configurazione dell'entità, non dal segnaposto.
            asset.put(PROPERTY_ASSET_LIST, List.of());
            sinergiaFileAsset.put(name, asset);
        }
        data.put(PROPERTY_ZOON_FILE_ASSET, sinergiaFileAsset);

        return data;
    }

    public LinkedHashMap<String, Object> getItemAsset(Reference content, String tenantId, Map<String, Object> currentUserInfo) {
        LinkedHashMap<String, Object> itemAsset = new LinkedHashMap<>();
        String name = content.getName();
        itemAsset.put(PROPERTY_ITEM_ID, content.getId());
        itemAsset.put(PROPERTY_ENTITY_NAME, name);
        itemAsset.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, new LabelTranslationDTO(content.getLabelIT(), content.getLabelEN()));  //la chiave è "entityLabelMultilingual"

        SinergiaEntity sinergiaEntityContent = sinergiaEntityUseCase.findById(content.getId(), tenantId);

        List<String> propertyListFromPermissionList = zoonPolicyUseCase.getPropertyListFromPolicyList(sinergiaEntityContent.getPolicies(), currentUserInfo, tenantId);
        propertyListFromPermissionList.forEach(property -> itemAsset.put(property, null));

        List<String> structuredPropertyListFromPermissionList = zoonPolicyUseCase.getStructuredPropertyListFromPolicyList(sinergiaEntityContent.getPolicies(), currentUserInfo, tenantId);
        structuredPropertyListFromPermissionList.forEach(strProp -> itemAsset.put(strProp, List.of()));

        itemAsset.put(PROPERTY_OWNER, List.of());
        itemAsset.put(PROPERTY_ZOON_ASSET_VERSION, "");
        return itemAsset;
    }

    private LinkedHashMap<String, Object> getRecordStructuredProperty() {
        LinkedHashMap<String, Object> record = new LinkedHashMap<>();
        record.put(PROPERTY_STRUCTURED_ID, "structuredPropertyRecordId");
        record.put("propertyDefinitionName1", "propertyDefinitionValue1");
        record.put("propertyDefinitionName2", "propertyDefinitionValue2");
        return record;
    }

    /**
     * Per ogni contenuto embedded (asset) la cui chiave compare già nei permessi visibili del
     * parent item, aggiunge i campi dell'entità contenuta con il prefisso {@code contentName_}
     * (es. {@code documentoAsset_descrizione}).  Il Client UI li usa per costruire il form del
     * pannello asset senza richiedere configurazione manuale dei permessi campo-per-campo.
     */
    private void injectContentEntityFieldPermissions(ItemPermissionsDTO dto, SinergiaEntity entity,
            String tenantId, Map<String, Object> currentUserInfo) {
        it.csa.sinergia.engine.domain.utils.StructuredFieldPermissions.apply(dto, entity);
        ArrayList<SinergiaContent> contents = entity.getContents();
        if (contents == null || contents.isEmpty()) return;
        for (SinergiaContent zoonContent : contents) {
            // Contenuto per riferimento: nessuno scheletro asset è stato creato per lui,
            // quindi non ha senso iniettare permessi campo-livello prefissati contentName_campo.
            if (Boolean.TRUE.equals(zoonContent.getByReference())) continue;
            Reference content = zoonContent.getContent();
            String contentName = content.getName();
            boolean isVisibleByPolicy  = dto.getVisible().contains(contentName);
            boolean isWritableByPolicy = dto.getWritable().contains(contentName);
            try {
                SinergiaEntity contentEntity = sinergiaEntityUseCase.findById(content.getId(), tenantId);
                boolean hasNoPolicies = contentEntity.getPolicies() == null || contentEntity.getPolicies().isEmpty();

                // Skip only when the entity HAS explicit policies but none granted this user access.
                // When there are no policies at all we fall back to full visibility so the embedded
                // asset panel and its dedicated tab are not silently hidden.
                if (!isVisibleByPolicy && !hasNoPolicies) continue;

                List<String> readableFields = zoonPolicyUseCase.getPropertyListFromPolicyList(
                        contentEntity.getPolicies(), currentUserInfo, tenantId);
                // Fallback: se l'entità contenuto non ha policy configurate, esponi tutti i suoi
                // campi (propertyName). Questo evita che la sezione asset appaia vuota quando
                // non è stata configurata una policy esplicita su documentoAsset o simili.
                if (readableFields.isEmpty() && hasNoPolicies) {
                    readableFields = contentEntity.getProperties() == null
                            ? List.of()
                            : contentEntity.getProperties().stream()
                                    .map(SinergiaProperty::getPropertyName)
                                    .filter(name -> name != null && !name.isBlank())
                                    .collect(Collectors.toList());
                }

                // Grant the content entity name itself at the top-level permissions so that the
                // dedicated asset tab (ZoonItemAssetsComponent) can enable action buttons.
                // The tab checks item.permissions.visible.includes(entityJcrName) as its first gate.
                boolean isWritable = isWritableByPolicy || hasNoPolicies;
                if (!dto.getVisible().contains(contentName))   dto.addVisible(contentName);
                if (!dto.getAddable().contains(contentName))   dto.addAddable(contentName);
                if (!dto.getRemovable().contains(contentName)) dto.addRemovable(contentName);
                if (isWritable && !dto.getWritable().contains(contentName)) dto.addWritable(contentName);

                for (String field : readableFields) {
                    String qualified = contentName + "_" + field;
                    if (!dto.getVisible().contains(qualified)) dto.addVisible(qualified);
                    if (isWritable && !dto.getWritable().contains(qualified)) dto.addWritable(qualified);
                }
            } catch (Exception e) {
                log.warn("injectContentEntityFieldPermissions: impossibile caricare contenuto '{}': {}", contentName, e.getMessage());
            }
        }
    }

    /**
     * Automatically injects 'sinergiaNote' and 'sinergiaAttachment' into the permissions DTO
     * when the entity flags sinergiaNote/sinergiaAttachment are enabled, so that the Client UI
     * shows the notes and attachments tabs without requiring manual MongoDB edits.
     */
    private void injectEntityFlagPermissions(ItemPermissionsDTO dto, SinergiaEntity entity) {
        if (entity.isSinergiaNote()) {
            if (!dto.getVisible().contains("sinergiaNote"))  dto.addVisible("sinergiaNote");
            if (!dto.getAddable().contains("sinergiaNote"))  dto.addAddable("sinergiaNote");
            if (!dto.getRemovable().contains("sinergiaNote")) dto.addRemovable("sinergiaNote");
        }
        if (entity.isSinergiaAttachment()) {
            if (!dto.getVisible().contains("sinergiaAttachment"))  dto.addVisible("sinergiaAttachment");
            if (!dto.getAddable().contains("sinergiaAttachment"))  dto.addAddable("sinergiaAttachment");
            if (!dto.getRemovable().contains("sinergiaAttachment")) dto.addRemovable("sinergiaAttachment");
        }
        // Il flag sinergiaTag sull'entità abilita la gestione tag, come note e allegati.
        // La capability virtuale "tag" viene derivata automaticamente da questo flag,
        // senza richiedere la configurazione di tagAddable/tagRemovable nei permessi.
        if (entity.isSinergiaTag()) {
            if (!dto.getVisible().contains(TAG))  dto.addVisible(TAG);
            if (!dto.getWritable().isEmpty()) {
                if (!dto.getAddable().contains(TAG)) dto.addAddable(TAG);
                if (!dto.getRemovable().contains(TAG)) dto.addRemovable(TAG);
            } else {
                dto.getAddable().remove(TAG);
                dto.getRemovable().remove(TAG);
            }
        }
    }

    /**
     * Rebuilds permissions for stored items from the latest entity definition and the
     * policies applicable to the current user. ItemDocument contains only the snapshot
     * produced when the item was created, which becomes stale after entity changes.
     */
    private void refreshPermissionsFromLatestEntity(ItemDTO dto, ItemDocument item, String tenantId,
            Map<String, Object> currentUserInfo, Map<String, SinergiaEntity> latestEntityCache) {
        String entityName = dto.getEntityName();
        if (entityName == null || entityName.isBlank()) {
            dto.setPermissions(new ItemPermissionsDTO());
            return;
        }
        try {
            SinergiaEntity entity = getLatestEntity(entityName, tenantId, latestEntityCache);
            if (entity == null) {
                dto.setPermissions(new ItemPermissionsDTO());
                return;
            }

            List<SinergiaPolicy> policies = getCurrentPoliciesForItem(item, entity, tenantId);
            List<SinergiaJob> jobs = policies.isEmpty()
                    ? List.of()
                    : zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(
                            zoonPolicyUseCase.getJobListFromPolicyList(policies, currentUserInfo, tenantId),
                            entity);
            List<SinergiaPermission> selectedPermissions = jobs == null || jobs.isEmpty()
                    ? List.of()
                    : zoonPolicyUseCase.getPermissionListFromJobList(jobs);
            List<SinergiaPermission> permissions = resolveLatestPermissionDefinitions(
                    selectedPermissions != null ? selectedPermissions : List.of(),
                    entity);
            ItemPermissionsDTO currentPermissions = getPermissionsItemDTO(
                    permissions, entity);

            // Audit dates are exposed in data for display, but remain system-managed.
            // Un campo reale omonimo (entità storiche) resta invece scrivibile.
            java.util.Set<String> systemNames =
                    it.csa.sinergia.engine.domain.utils.SystemProperties.effectiveNames(entity);
            currentPermissions.getWritable().removeAll(systemNames);
            currentPermissions.getAddable().removeAll(systemNames);
            currentPermissions.getRemovable().removeAll(systemNames);

            applyCollaboratorPermissions(currentPermissions, item, entity, currentUserInfo, systemNames);
            injectEntityFlagPermissions(currentPermissions, entity);
            injectContentEntityFieldPermissions(currentPermissions, entity, tenantId, currentUserInfo);
            dto.setPermissions(currentPermissions);
        } catch (Exception e) {
            // Never expose stale permissions if the current policy cannot be evaluated.
            dto.setPermissions(new ItemPermissionsDTO());
            log.warn("refreshPermissionsFromLatestEntity fallito per entity '{}': {}", entityName, e.toString(), e);
        }
    }

    /**
     * Policies and jobs determine which permission names apply to the current user, but
     * their embedded permission objects can belong to an older entity version. Resolve
     * those selected permissions against the entity's current top-level definitions.
     */
    private List<SinergiaPermission> resolveLatestPermissionDefinitions(
            List<SinergiaPermission> selectedPermissions, SinergiaEntity entity) {
        List<SinergiaPermission> latestDefinitions =
                entity.getPermissions() != null ? entity.getPermissions() : List.of();
        if (selectedPermissions.isEmpty() || latestDefinitions.isEmpty()) {
            return List.of();
        }

        List<SinergiaPermission> resolved = new ArrayList<>();
        for (SinergiaPermission selected : selectedPermissions) {
            if (selected == null) {
                continue;
            }
            Optional<SinergiaPermission> latestById = selected.getId() == null
                    ? Optional.empty()
                    : latestDefinitions.stream()
                            .filter(Objects::nonNull)
                            .filter(permission -> selected.getId().equals(permission.getId()))
                            .findFirst();
            Optional<SinergiaPermission> latestByName =
                    selected.getName() == null || selected.getName().isBlank()
                            ? Optional.empty()
                            : latestDefinitions.stream()
                                    .filter(Objects::nonNull)
                                    .filter(permission -> selected.getName().equals(permission.getName()))
                                    .findFirst();

            SinergiaPermission latest = latestById.orElseGet(() -> latestByName.orElse(null));
            if (latest != null && !resolved.contains(latest)) {
                resolved.add(latest);
            }
        }
        return resolved;
    }

    private SinergiaEntity getLatestEntity(Object entityNameValue, String tenantId,
            Map<String, SinergiaEntity> latestEntityCache) {
        if (!(entityNameValue instanceof String entityName) || entityName.isBlank()) {
            return null;
        }
        return latestEntityCache.computeIfAbsent(entityName, name -> {
            try {
                return sinergiaEntityUseCase.findByNameLastVersion(name, tenantId);
            } catch (Exception e) {
                return null;
            }
        });
    }

    /**
     * A workflow item must retain the policy of its current node. Looking at all entity
     * policies would incorrectly merge permissions belonging to other workflow states.
     * Policy ids change at every policy update: the node reference is resolved to the current
     * policy by id, stable key, name and, for legacy id-only references, through the entity
     * history (see {@link PolicyReferences}). Unresolvable = no policy = denied.
     */
    private List<SinergiaPolicy> getCurrentPoliciesForItem(ItemDocument item, SinergiaEntity entity, String tenantId) {
        List<SinergiaPolicy> entityPolicies = entity.getPolicies() != null ? entity.getPolicies() : List.of();
        TaskSummaryDocument taskSummary = item.getTaskSummary();
        SinergiaNodeDocument node = taskSummary != null ? taskSummary.getZoonWorkflowNode() : null;
        if (taskSummary == null) {
            return entityPolicies;
        }
        if (node == null) {
            return List.of();
        }
        Optional<SinergiaPolicy> policy = PolicyReferences.resolve(entity, node.getPolicyId(), node.getPolicyKey(),
                node.getPolicyName(), tenantId,
                sinergiaEntityUseCase::findHistoricalPolicyIdentity);
        if (policy.isEmpty() && (node.getPolicyId() != null || node.getPolicyName() != null || node.getPolicyKey() != null)) {
            log.warn("Item {}: policy del nodo (id {}, chiave {}, nome {}) non risolvibile sull'entità '{}', accesso negato",
                    item.getId(), node.getPolicyId(), node.getPolicyKey(), node.getPolicyName(), entity.getEntityName());
        }
        return policy.map(List::of).orElseGet(List::of);
    }

    private ItemPermissionsDTO getPermissionsItemDTO(List<SinergiaPermission> zoonPermissionList, SinergiaEntity entity) {
        ItemPermissionsDTO itemPermissionsDTO = new ItemPermissionsDTO();
        Set<String> systemNames = it.csa.sinergia.engine.domain.utils.SystemProperties.effectiveNames(entity);
        for (SinergiaPermission permission : zoonPermissionList) {
            if (permission == null) continue;
            if (permission.getReadableComponent() != null) permission.getReadableComponent().stream()
                    .map(c -> it.csa.sinergia.engine.domain.utils.SystemFieldPermissions.readableName(c, entity, systemNames))
                    .filter(Objects::nonNull).distinct().forEach(itemPermissionsDTO::addVisible);
            if (permission.getWritableComponent() != null) permission.getWritableComponent().stream()
                    .map(c -> it.csa.sinergia.engine.domain.utils.SystemFieldPermissions.writableName(c, systemNames))
                    .filter(Objects::nonNull).distinct().forEach(itemPermissionsDTO::addWritable);
            if (permission.getAddableComponent() != null) permission.getAddableComponent().stream()
                    .map(c -> it.csa.sinergia.engine.domain.utils.SystemFieldPermissions.writableName(c, systemNames))
                    .filter(Objects::nonNull).distinct().forEach(itemPermissionsDTO::addAddable);
            if (permission.getRemovableComponent() != null) permission.getRemovableComponent().stream()
                    .map(c -> it.csa.sinergia.engine.domain.utils.SystemFieldPermissions.writableName(c, systemNames))
                    .filter(Objects::nonNull).distinct().forEach(itemPermissionsDTO::addRemovable);
            // tagAddable/tagRemovable sui permessi sono stati sostituiti dal flag sinergiaTag
            // sull'entità. I valori legacy vengono ancora letti per compatibilità con entità
            // esistenti non ancora migrate, ma la fonte primaria è injectEntityFlagPermissions().
            if (permission.isTagAddable() || permission.isTagRemovable()) {
                if (!itemPermissionsDTO.getVisible().contains(TAG)) itemPermissionsDTO.addVisible(TAG);
            }
            if (permission.isTagAddable() && !itemPermissionsDTO.getAddable().contains(TAG)) {
                itemPermissionsDTO.addAddable(TAG);
            }
            if (permission.isTagRemovable() && !itemPermissionsDTO.getRemovable().contains(TAG)) {
                itemPermissionsDTO.addRemovable(TAG);
            }
        }
        return itemPermissionsDTO;
    }

    private List<ItemActionDTO> getActionsItemDTO(List<SinergiaAction> zoonActionList) {
        List<ItemActionDTO> response = new ArrayList<>();
        for (SinergiaAction action : zoonActionList) {
            ItemActionDTO itemActionDTO = new ItemActionDTO();
            itemActionDTO.setName(action.getName());
            itemActionDTO.setColor(action.getIconColor());
            itemActionDTO.setIcon(action.getIcon());
            itemActionDTO.setSystem(false);
            itemActionDTO.setLabelMultilingual(action.getLabel());
            itemActionDTO.setDisabledIf(action.getDisabledCondition());
            itemActionDTO.setHiddenIf(action.getHidingCondition());
            itemActionDTO.setPostAction(action.getPostExecutionScript());
            itemActionDTO.setPreAction(action.getPreExecutionScript());
            itemActionDTO.setConfirmationMessage(action.getConfirmationMessage());
            itemActionDTO.setActionType(action.getType().toString());
            itemActionDTO.setRequired(action.getComponents() != null ? action.getComponents().stream().map(Component::getName).toList() : List.of());
            response.add(itemActionDTO);
        }
        return response;
    }

    private LinkedHashMap<String, List<String>> getRequiredAssetItemDTO(SinergiaEntity sinergiaEntity, String tenantId, Map<String, Object> currentUserInfo) {
        ArrayList<SinergiaContent> contentList = sinergiaEntity.getContents();
        LinkedHashMap<String, List<String>> requiredAssets = new LinkedHashMap<>();
        for (SinergiaContent zoonContent : contentList) {
            // Contenuto per riferimento: nessun asset embedded da salvare, quindi nessun
            // requiredAsset da calcolare per lui.
            if (Boolean.TRUE.equals(zoonContent.getByReference())) continue;
            Reference content = zoonContent.getContent();
            // Il tenant arriva dal contesto della richiesta: SinergiaEntityService.findById non popola
            // tenantId sull'entità di dominio, quindi leggerlo dall'entità (padre o contenuta)
            // restituirebbe null e la query fallirebbe con DATABASE_NAME_NULL.
            // L'id salvato nel contenuto può riferirsi a una versione ritirata (anche della stessa
            // entità): in tal caso si risolve la versione corrente per nome, mai si fallisce la creazione.
            SinergiaEntity entityNameById;
            try {
                entityNameById = sinergiaEntityUseCase.findById(content.getId(), tenantId);
            } catch (ResourceNotFoundBusinessException e) {
                entityNameById = sinergiaEntityUseCase.findByNameLastVersion(content.getName(), tenantId);
            }
            List<SinergiaAction> actionList = zoonPolicyUseCase.getActionListFromJobList(
                    zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(
                            zoonPolicyUseCase.getJobListFromPolicyList(entityNameById.getPolicies(), currentUserInfo, tenantId),
                            entityNameById));
            actionList.stream().map(SinergiaAction::getComponents).forEach(contentsList -> requiredAssets.put(content.getName(), contentsList.stream().map(Component::getName).toList()));
        }
        return requiredAssets;
    }
    //MOK DI RIFERIMENTO NON ELIMINARE
    public LinkedHashMap<String, Object> getWeakReferenceInfo(Item item, SinergiaEntity sinergiaEntity) {
        LinkedHashMap<String, Object> response = new LinkedHashMap();
        response.put(PROPERTY_ITEM_ID, item.getId().toString());
        response.put(PROPERTY_ENTITY_NAME, item.getEntityName());
        response.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, sinergiaEntity.getLabelSingle());
        response.put(PROPERTY_REPR, item.getTitle());
        return response;
    }

    @Override
    public void updateWorkflowInfo(ObjectId itemId, String tenantId, String collectionName, String assigneeProfileId, TaskSummaryDocument taskSummary) {

        log.info("Update taskSummary for itemId: {}", itemId);

        if (org.apache.commons.lang3.StringUtils.isEmpty(tenantId)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (org.apache.commons.lang3.StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (itemId == null || itemId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(DOCUMENT_ID_NULL_ERROR_CODE);
        }

        mongoDbOutputPort.replaceFieldValue(itemId, "taskSummary", taskSummary, null, null, tenantId, collectionName, assigneeProfileId);
    }
}
