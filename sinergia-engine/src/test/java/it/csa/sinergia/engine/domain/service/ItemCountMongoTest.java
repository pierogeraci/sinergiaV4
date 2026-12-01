package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.*;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantMongoDatabaseFactory;
import it.csa.sinergia.engine.infrastructure.mapper.*;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.csa.sinergia.engine.domain.utils.ItemCollaborators;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.*;

import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.*;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.*;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Real Mongo regression/benchmark, no Docker or application data. Opt in with
 * -Dsinergia.count.mongoUri=mongodb://127.0.0.1:PORT.
 * Only randomly named count_test_* databases are created and dropped.
 */
@EnabledIfSystemProperty(named = "sinergia.count.mongoUri", matches = ".+")
class ItemCountMongoTest {
    private static final String ENTITY = "Documento";
    private static final String COLLECTION = ENTITY + INSTANCES;
    private static final String TEAM_PROFILE = "222222222222222222222222";
    private static final ObjectId ALLOW_ID = new ObjectId();
    private static final ObjectId DENY_ID = new ObjectId();
    private static final Map<String, Object> USER = Map.of(
            CURRENT_USER, "tester", CURRENT_PROFILE, "profile-1", CURRENT_GROUP, "group-1");
    private MongoClient client;
    private String database;
    private MongoTemplate template;
    private MongoDbAdapter<ItemDocument> adapter;
    private ItemService service;
    private SinergiaEntityUseCase entities;
    private SinergiaPolicyUseCase policies;
    private SinergiaPolicy allow;
    private SinergiaPolicy deny;

    @BeforeEach
    void setup() {
        database = "count_test_" + UUID.randomUUID().toString().replace("-", "");
        client = MongoClients.create(System.getProperty("sinergia.count.mongoUri"));
        template = new MongoTemplate(new TenantMongoDatabaseFactory(client, database));
        adapter = new MongoDbAdapter<>(template, new SearchCriteriaMapper(), new SearchCriteriaPageableMapper());
        entities = mock(SinergiaEntityUseCase.class);
        policies = mock(SinergiaPolicyUseCase.class);
        allow = new SinergiaPolicy();
        allow.setId(ALLOW_ID);
        allow.setName("allowed");
        deny = new SinergiaPolicy();
        deny.setId(DENY_ID);
        deny.setName("denied");
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY);
        entity.setPolicies(new ArrayList<>(List.of(allow, deny)));
        entity.setStructuredProperties(new ArrayList<>());
        entity.setContents(new ArrayList<>());
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName("subject");
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setSearchable(true);
        entity.setProperties(new ArrayList<>(List.of(property)));
        when(entities.findByNameLastVersion(ENTITY, database)).thenReturn(entity);
        when(policies.getAceListFromPolicyList(anyList(), eq(USER), eq(database))).thenAnswer(call ->
                call.<List<SinergiaPolicy>>getArgument(0).equals(List.of(allow))
                        ? List.of(new SinergiaAce()) : List.of());
        GroupManagementInterface groups = mock(GroupManagementInterface.class);
        ProfileManagementInterface profiles = mock(ProfileManagementInterface.class);
        GroupModel group = new GroupModel();
        RoleModel role = new RoleModel();
        role.setId("role-1");
        group.setChildrenRoles(List.of(role));
        when(groups.getGroupById("group-1", database)).thenReturn(group);
        SinergiaProfileModel profile = new SinergiaProfileModel();
        profile.setId(new ObjectId(TEAM_PROFILE));
        when(profiles.getProfileByRoleId("role-1", database)).thenReturn(List.of(profile));
        service = spy(new ItemService(entities, adapter, mock(RuleUseCase.class),
                mock(SinergiaSDKUseCase.class), new ItemDocumentMapper(), profiles,
                mock(RoleManagementInterface.class), mock(SinergiaApplicationRoleUseCase.class),
                groups, mock(UserManagementInterface.class), policies, mock(SinergiaPropertyUseCase.class)));
        doReturn(List.of(new LinkedHashMap<>(Map.of("key", ENTITY))))
                .when(service).getAllCustomEntitiesForProfile(USER, database);
    }

    @AfterEach
    void cleanup() {
        if (client != null) {
            client.getDatabase(database).drop();
            client.close();
        }
    }

    private Document document(int i, int payloadSize) {
        Document data = new Document("entityName", ENTITY)
                .append("title", "Title " + i)
                .append("subject", i % 3 == 0 ? "needle" : "other")
                .append("status", i % 2 == 0 ? "Open" : "Closed")
                .append("favorite", List.of(new Document("itemId", i % 3 == 0 ? "profile-1" : "profile-2")))
                .append("resources", List.of(new Document("originalFilename", i % 5 == 0 ? "needle.pdf" : "other.pdf")))
                .append("payload", "x".repeat(payloadSize));
        Document doc = new Document("_id", new ObjectId()).append("data", data)
                .append("modificationUser", "tester").append("modificationDate", new Date());
        // Policy ID wins over name; retired IDs fall back by name; empty/missing nodes deny.
        Document node = switch (i % 8) {
            case 2 -> new Document("policyId", ALLOW_ID).append("policyName", "denied");
            case 3 -> new Document("policyId", DENY_ID).append("policyName", "allowed");
            case 4 -> new Document("policyId", new ObjectId("111111111111111111111111"))
                    .append("policyName", "allowed");
            case 5 -> new Document("policyName", "deleted-policy");
            default -> new Document();
        };
        if (i % 8 > 1) {
            Document task = new Document("taskId", (long) i).append("processInstanceId", (long) i)
                    .append("actualOwner", i % 2 == 0 ? "profile-1" : TEAM_PROFILE);
            if (i % 8 != 6) task.append("zoonWorkflowNode", node);
            doc.append("taskSummary", task);
        } else if (i % 8 == 1) {
            doc.append("taskSummary", null); // both null and absent are workflow-free
        }
        if (i % 11 == 0) doc.append("endDate", new Date());
        return doc;
    }

    private void seed(int total, int payloadSize) {
        for (int start = 0; start < total; start += 500) {
            List<Document> rows = new ArrayList<>();
            for (int i = start; i < Math.min(total, start + 500); i++) rows.add(document(i, payloadSize));
            template.getCollection(COLLECTION).insertMany(rows);
        }
    }

    private SearchCriteriaDTO request(SearchType scope, List<SearchFilter> filters) {
        SearchCriteriaDTO request = new SearchCriteriaDTO();
        request.setEntityList(List.of(ENTITY));
        request.setSearchType(scope);
        request.setFilters(new ArrayList<>(filters));
        request.setPageSize(10);
        request.setSortOrder(new SearchSortOrder("_id", SearchSortDirection.ASC));
        return request;
    }

    private void assertCountMatchesPages(SearchType scope, List<SearchFilter> filters) throws Exception {
        long total = service.countSearchItemsByEntity(request(scope, filters), database, USER).get(ENTITY);
        long visible = 0;
        // Do not stop at a short/empty authorized page: raw candidates are paginated first.
        for (int page = 0; page < 14; page++) {
            SearchCriteriaDTO request = request(scope, filters);
            request.setPageNumber(page);
            visible += service.search(request, database, USER).size();
        }
        assertThat(total).as("scope %s, filters %s", scope, filters).isEqualTo(visible);
    }

    @ParameterizedTest
    @EnumSource(value = SearchType.class, names = {"NORMAL", "MY_ITEMS", "OTHER_ITEMS", "FAVORITES"})
    void totalsMatchRealAuthorizedPagesForEveryItemScope(SearchType scope) throws Exception {
        seed(127, 100);
        SearchFilter specific = new SearchFilter("data.status", EQ, AND_MANDATORY, "Open");
        SearchFilter text = new SearchFilter(SearchType.ZOON_GENERAL_SEARCH.getCode(), CONTAINS, OR_GROUPED, "needle");
        SearchFilter asset = new SearchFilter(VIRTUAL_FIELD_ASSET_SEARCH, CONTAINS, OR_GROUPED, "needle");
        SearchFilter tag = new SearchFilter(VIRTUAL_FIELD_TAG_SEARCH, CONTAINS, OR_GROUPED, "needle");
        List<Document> entries = template.getCollection(COLLECTION).find().limit(23).into(new ArrayList<>()).stream()
                .map(row -> new Document(TAGGED_ENTITY,
                        new Document(PROPERTY_ITEM_ID, row.getObjectId("_id").toHexString()))).toList();
        template.getCollection(TAG + INSTANCES).insertOne(new Document("data",
                new Document("name", "needle").append(PROPERTY_ENTRIES, entries)));
        assertCountMatchesPages(scope, List.of());
        assertCountMatchesPages(scope, List.of(specific));
        assertCountMatchesPages(scope, List.of(text));
        assertCountMatchesPages(scope, List.of(asset));
        assertCountMatchesPages(scope, List.of(tag));
        assertCountMatchesPages(scope, List.of(text, asset, tag, specific));
        assertCountMatchesPages(scope, List.of(
                new SearchFilter("data.status", EQ, AND, "Open"),
                new SearchFilter("data.subject", EQ, OR, "other"), text));
        assertCountMatchesPages(scope, List.of(
                new SearchFilter("data.subject", EQ, AND_MANDATORY, "not-found")));
        String id = template.getCollection(COLLECTION).find().first().getObjectId("_id").toHexString();
        assertCountMatchesPages(scope, List.of(new SearchFilter("id", EQ, AND_MANDATORY, id)));
    }

    @Test
    void recentCountAndSearchCountAgreeAndCallerCriteriaIsUntouched() throws Exception {
        seed(127, 0);
        List<SearchFilter> filters = List.of(
                new SearchFilter("modificationUser", EQ, AND_MANDATORY, "tester"),
                new SearchFilter("modificationDate", GTE, AND_MANDATORY, new Date(0)));
        SearchCriteriaDTO request = request(SearchType.NORMAL, filters);
        request.setPageNumber(999); // counts ignore caller pagination
        assertThat(service.countRecentItemsByEntity(request, database, USER))
                .isEqualTo(service.countSearchItemsByEntity(request, database, USER));
        assertThat(request.getFilters()).containsExactlyElementsOf(filters);
        assertCountMatchesPages(SearchType.NORMAL, filters);
    }

    @Test
    void entityIdentityAndCurrentPolicyChangesMatchList() throws Exception {
        seed(127, 0);
        // Unknown/missing entity identity must not inherit the collection's policy.
        template.getCollection(COLLECTION).updateMany(
                new Document("taskSummary.zoonWorkflowNode.policyId", ALLOW_ID),
                new Document("$set", new Document("data.entityName", "MissingEntity")));
        assertCountMatchesPages(SearchType.NORMAL, List.of());
        when(policies.getAceListFromPolicyList(anyList(), eq(USER), eq(database))).thenReturn(List.of());
        assertCountMatchesPages(SearchType.NORMAL, List.of());
    }

    @Test
    void folderScopeRestrictsRowsAndTotalsAndRejectsInvalidOrHiddenFolders() throws Exception {
        SinergiaEntity folderEntity = new SinergiaEntity();
        folderEntity.setEntityName("Cartella");
        folderEntity.setSinergiaFolder(true);
        folderEntity.setPolicies(new ArrayList<>());
        folderEntity.setStructuredProperties(new ArrayList<>());
        folderEntity.setContents(new ArrayList<>());
        folderEntity.setProperties(new ArrayList<>());
        SinergiaEntity docEntity = entities.findByNameLastVersion(ENTITY, database);
        when(entities.findByNameLastVersion("Cartella", database)).thenReturn(folderEntity);
        when(entities.findAllSinergiaEntityModel(database)).thenReturn(List.of(docEntity, folderEntity));
        when(entities.findHierarchyEntityInfo(database)).thenReturn(List.of(
                new it.csa.sinergia.engine.domain.model.EntityHierarchyInfo(docEntity.getEntityName(), false, false),
                new it.csa.sinergia.engine.domain.model.EntityHierarchyInfo("Cartella", true, false)));
        doReturn(List.of(new LinkedHashMap<>(Map.of("key", ENTITY)), new LinkedHashMap<>(Map.of("key", "Cartella"))))
                .when(service).getAllCustomEntitiesForProfile(USER, database);

        ObjectId root = new ObjectId(), child = new ObjectId(), other = new ObjectId();
        template.getCollection("Cartella" + INSTANCES).insertMany(List.of(
                new Document("_id", root).append("data", new Document("entityName", "Cartella")),
                new Document("_id", child).append("data", new Document("entityName", "Cartella"))
                        .append("sinergiaParentId", root).append("sinergiaAncestors", List.of(root)),
                new Document("_id", other).append("data", new Document("entityName", "Cartella"))));
        Document rootDoc = new Document("data", new Document("entityName", ENTITY));
        template.getCollection(COLLECTION).insertMany(List.of(
                new Document(rootDoc).append("sinergiaParentId", root).append("sinergiaAncestors", List.of(root)),
                new Document(rootDoc).append("sinergiaParentId", child)
                        .append("sinergiaAncestors", List.of(root, child)),
                new Document(rootDoc).append("sinergiaParentId", child)
                        .append("sinergiaAncestors", List.of(root, child)),
                new Document(rootDoc).append("sinergiaParentId", other).append("sinergiaAncestors", List.of(other)),
                new Document(rootDoc)));

        java.util.function.BiFunction<List<String>, Object, SearchCriteriaDTO> req = (ids, sub) -> request(
                SearchType.NORMAL, List.of(new SearchFilter(VIRTUAL_FIELD_FOLDER_SCOPE, EQ, AND_MANDATORY,
                        new LinkedHashMap<>(Map.of("folderIds", ids, "includeSubfolders", sub)))));
        String r = root.toHexString();
        // Direct only: 1 item. With subfolders: 3. Totals equal real rows.
        assertThat(service.countSearchItemsByEntity(req.apply(List.of(r), false), database, USER).get(ENTITY)).isEqualTo(1L);
        assertThat(service.search(req.apply(List.of(r), false), database, USER)).hasSize(1);
        assertThat(service.countSearchItemsByEntity(req.apply(List.of(r), true), database, USER).get(ENTITY)).isEqualTo(3L);
        assertThat(service.search(req.apply(List.of(r), true), database, USER)).hasSize(3);
        // Selecting parent and child together does not duplicate rows.
        assertThat(service.search(req.apply(List.of(r, child.toHexString()), true), database, USER)).hasSize(3);
        // No scope: everything, including documents without a folder.
        assertThat(service.search(request(SearchType.NORMAL, List.of()), database, USER)).hasSize(5);
        // An explicit scope can exceed 50 folders: no arbitrary selection cap
        // in the engine. Every folder must still exist and pass the same ACE.
        List<Document> manyFolders = new ArrayList<>();
        List<Document> manyItems = new ArrayList<>();
        List<String> manyFolderIds = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            ObjectId folderId = new ObjectId();
            manyFolderIds.add(folderId.toHexString());
            manyFolders.add(new Document("_id", folderId)
                    .append("data", new Document("entityName", "Cartella")));
            manyItems.add(new Document("data", new Document("entityName", ENTITY))
                    .append("sinergiaParentId", folderId)
                    .append("sinergiaAncestors", List.of(folderId)));
        }
        template.getCollection("Cartella" + INSTANCES).insertMany(manyFolders);
        template.getCollection(COLLECTION).insertMany(manyItems);
        for (boolean includeSubfolders : List.of(false, true)) {
            SearchCriteriaDTO manyFolderRequest = req.apply(manyFolderIds, includeSubfolders);
            manyFolderRequest.setPageSize(100);
            assertThat(service.search(manyFolderRequest, database, USER)).hasSize(60);
            assertThat(service.countSearchItemsByEntity(
                    req.apply(manyFolderIds, includeSubfolders), database, USER).get(ENTITY)).isEqualTo(60L);
        }
        List<String> invisibleScope = new ArrayList<>(manyFolderIds);
        invisibleScope.add(new ObjectId().toHexString());
        assertThatThrownBy(() -> service.search(req.apply(invisibleScope, true), database, USER))
                .isInstanceOf(it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException.class);
        // Fail-closed cases.
        for (SearchCriteriaDTO bad : List.of(
                req.apply(List.of(), true), req.apply(List.of("zz"), true), req.apply(List.of(r), "yes"),
                req.apply(List.of(new ObjectId().toHexString()), true),   // not an existing folder
                req.apply(List.of(root.toHexString(), new ObjectId().toHexString()), false))) {
            assertThatThrownBy(() -> service.search(bad, database, USER)).isInstanceOfAny(
                    IllegalArgumentException.class,
                    it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException.class);
        }
        // An id of a non-folder item is rejected as well.
        String docId = template.getCollection(COLLECTION).find().first().getObjectId("_id").toHexString();
        assertThatThrownBy(() -> service.search(req.apply(List.of(docId), true), database, USER))
                .isInstanceOf(it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException.class);
    }

    /**
     * Batch child counts must equal, parent by parent and entity by entity, the rows that the
     * folder listing (search with the parent filter) really returns: same policy mix, retired
     * documents, unknown entity identity, workflow-free items and sharing in denied groups.
     * Roots are read with the query filter: subfolders of the same type never consume pages.
     */
    @Test
    void batchChildCountsMatchFolderListingAndRootsSkipSubfolders() throws Exception {
        SinergiaEntity folderEntity = new SinergiaEntity();
        folderEntity.setEntityName("Cartella");
        folderEntity.setSinergiaFolder(true);
        folderEntity.setPolicies(new ArrayList<>(List.of(allow, deny)));
        folderEntity.setStructuredProperties(new ArrayList<>());
        folderEntity.setContents(new ArrayList<>());
        folderEntity.setProperties(new ArrayList<>());
        SinergiaEntity docEntity = entities.findByNameLastVersion(ENTITY, database);
        when(entities.findByNameLastVersion("Cartella", database)).thenReturn(folderEntity);
        when(entities.findAllSinergiaEntityModel(database)).thenReturn(List.of(docEntity, folderEntity));
        when(entities.findHierarchyEntityInfo(database)).thenReturn(List.of(
                new it.csa.sinergia.engine.domain.model.EntityHierarchyInfo(docEntity.getEntityName(), false, false),
                new it.csa.sinergia.engine.domain.model.EntityHierarchyInfo("Cartella", true, false)));

        List<ObjectId> parents = List.of(new ObjectId(), new ObjectId(), new ObjectId(), new ObjectId());
        List<Document> folders = new ArrayList<>();
        for (ObjectId parent : parents) {
            folders.add(new Document("_id", parent).append("data", new Document("entityName", "Cartella")));
        }
        // Many subfolders of the same type under the first parent, more than a roots page.
        for (int i = 0; i < 60; i++) {
            Document sub = document(i, 0);
            sub.get("data", Document.class).put("entityName", "Cartella");
            folders.add(sub.append("sinergiaParentId", parents.get(0))
                    .append("sinergiaAncestors", List.of(parents.get(0))));
        }
        template.getCollection("Cartella" + INSTANCES).insertMany(folders);
        List<Document> docs = new ArrayList<>();
        for (int i = 0; i < 211; i++) {
            Document doc = document(i, 0);
            ObjectId parent = parents.get(i % 3); // the fourth parent stays empty
            doc.append("sinergiaParentId", parent).append("sinergiaAncestors", List.of(parent));
            if (i % 7 == 0) {
                doc.get("data", Document.class).put(ItemCollaborators.PROPERTY_COLLABORATORS, List.of(new Document(
                        ItemCollaborators.FIELD_PROFILE_ID, "profile-1")
                        .append(ItemCollaborators.FIELD_PERMISSION, ItemCollaborators.READ)));
            }
            if (i % 13 == 0) {
                doc.get("data", Document.class).put("entityName", "MissingEntity");
            }
            docs.add(doc);
        }
        docs.add(document(1, 0)); // no parent: never counted
        template.getCollection(COLLECTION).insertMany(docs);

        List<String> parentIds = parents.stream().map(ObjectId::toHexString).toList();
        Map<String, List<it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyContentTypeDTO>> batch =
                service.getHierarchyChildCounts(parentIds, database, USER);
        assertThat(batch.keySet()).containsExactlyElementsOf(parentIds);
        Set<String> listedIds = new HashSet<>();
        for (String parentId : parentIds) {
            SearchCriteriaDTO listing = new SearchCriteriaDTO();
            listing.setFilters(new ArrayList<>(List.of(new SearchFilter(VIRTUAL_FIELD_PARENT_SEARCH, EQ, AND, parentId))));
            listing.setPageNumber(0);
            listing.setPageSize(Integer.MAX_VALUE);
            Map<String, Long> expected = new TreeMap<>();
            for (var item : service.search(listing, database, USER)) {
                if (item.getEntityName() != null) expected.merge(item.getEntityName(), 1L, Long::sum);
                listedIds.add(String.valueOf(item.getData().get("itemId")));
            }
            Map<String, Long> actual = new TreeMap<>();
            batch.get(parentId).forEach(type -> actual.put(type.getEntityName(), type.getCount()));
            assertThat(actual).as("parent %s", parentId).isEqualTo(expected);
            assertThat(service.getHierarchyContentTypes(parentId, database, USER))
                    .usingRecursiveFieldByFieldElementComparator().containsExactlyElementsOf(batch.get(parentId));
        }
        // Sharing takes part in the comparison: shared items whose policy denies are listed.
        List<String> sharedDenied = new ArrayList<>();
        template.getCollection(COLLECTION).find(new Document("data.collaborators.profileId", "profile-1")
                .append("data.entityName", ENTITY).append("endDate", null)
                .append("taskSummary.zoonWorkflowNode.policyName", "deleted-policy"))
                .forEach(d -> sharedDenied.add(d.getObjectId("_id").toHexString()));
        assertThat(sharedDenied).isNotEmpty();
        assertThat(listedIds).containsAll(sharedDenied);
        // Shared workflow-free items (e.g. i=105, 168) are visible once: the shared recount must
        // not confuse them with denied workflow nodes that have no policy (same null fields).
        assertThat(template.getCollection(COLLECTION).countDocuments(new Document("taskSummary", null)
                .append("data.collaborators.profileId", "profile-1").append("endDate", null)
                .append("sinergiaParentId", parents.get(0)))).isPositive();
        assertThat(batch.get(parentIds.get(3))).isEmpty();
        assertThat(batch.get(parentIds.get(0))).extracting("entityName").contains("Cartella", ENTITY);

        // Policy changes are read live: denying everything leaves workflow-free and shared items.
        when(policies.getAceListFromPolicyList(anyList(), eq(USER), eq(database))).thenReturn(List.of());
        Map<String, List<it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyContentTypeDTO>> denied =
                service.getHierarchyChildCounts(parentIds, database, USER);
        for (String parentId : parentIds) {
            SearchCriteriaDTO listing = new SearchCriteriaDTO();
            listing.setFilters(new ArrayList<>(List.of(new SearchFilter(VIRTUAL_FIELD_PARENT_SEARCH, EQ, AND, parentId))));
            listing.setPageNumber(0);
            listing.setPageSize(Integer.MAX_VALUE);
            long rows = service.search(listing, database, USER).stream().filter(i -> i.getEntityName() != null).count();
            assertThat(denied.get(parentId).stream().mapToLong(t -> t.getCount()).sum()).isEqualTo(rows);
        }

        // Roots: only the four parents, in a single small page, despite 60 same-type subfolders.
        when(policies.getAceListFromPolicyList(anyList(), eq(USER), eq(database))).thenAnswer(call ->
                call.<List<SinergiaPolicy>>getArgument(0).equals(List.of(allow))
                        ? List.of(new SinergiaAce()) : List.of());
        assertThat(service.getRoots("Cartella", database, USER, 0, 10)).extracting("id")
                .containsExactlyInAnyOrderElementsOf(parentIds);

        // Fail-closed input.
        for (List<String> bad : List.of(List.<String>of(), List.of("zz"),
                Collections.nCopies(HIERARCHY_CHILD_COUNTS_MAX_PARENTS + 1, parentIds.get(0)))) {
            assertThatThrownBy(() -> service.getHierarchyChildCounts(bad, database, USER))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    private long legacyScan(SearchCriteria criteria) {
        long visible = 0;
        for (int page = 0; ; page++) {
            SearchCriteria batch = criteria.clone();
            batch.setPageNumber(page);
            batch.setPageSize(500);
            batch.setSortOrder(new SearchSortOrder("_id", SearchSortDirection.ASC));
            batch.setCountResults(false);
            List<ItemDocument> items = adapter.search(batch, database, COLLECTION, ItemDocument.class).getItems();
            for (ItemDocument item : items) {
                if (item.getTaskSummary() == null) {
                    visible++;
                } else if (item.getTaskSummary().getZoonWorkflowNode() != null) {
                    var node = item.getTaskSummary().getZoonWorkflowNode();
                    if (ALLOW_ID.equals(node.getPolicyId())
                            || (!DENY_ID.equals(node.getPolicyId()) && "allowed".equals(node.getPolicyName()))) {
                        visible++;
                    }
                }
            }
            if (items.size() < 500) return visible;
        }
    }

    @Test
    @EnabledIfSystemProperty(named = "sinergia.count.benchmark", matches = "true")
    void benchmarkRepresentativeVolumes() throws Exception {
        for (int volume : new int[]{1_000, 10_000, 100_000}) {
            template.dropCollection(COLLECTION);
            seed(volume, 2048);
            // Same filters, _id index only, identical payload and ACL mix for both paths.
            for (boolean text : new boolean[]{false, true}) {
                List<SearchFilter> expanded = text ? List.of(
                        new SearchFilter("data.subject", CONTAINS, OR_GROUPED, "needle"),
                        new SearchFilter("data.title", CONTAINS, OR_GROUPED, "needle")) : List.of();
                List<SearchFilter> submitted = text ? List.of(new SearchFilter(
                        SearchType.ZOON_GENERAL_SEARCH.getCode(), CONTAINS, OR_GROUPED, "needle")) : List.of();
                SearchCriteria criteria = new SearchCriteria(request(SearchType.NORMAL, expanded)).clone();
                // Warm up mapping/driver on the same query.
                legacyScan(criteria);
                service.countSearchItemsByEntity(request(SearchType.NORMAL, submitted), database, USER);
                List<Long> oldTimes = new ArrayList<>();
                List<Long> newTimes = new ArrayList<>();
                for (int repeat = 0; repeat < 3; repeat++) {
                    long start = System.nanoTime();
                    long oldCount = legacyScan(criteria);
                    oldTimes.add((System.nanoTime() - start) / 1_000_000);
                    start = System.nanoTime();
                    long newCount = service.countSearchItemsByEntity(
                            request(SearchType.NORMAL, submitted), database, USER).get(ENTITY);
                    newTimes.add((System.nanoTime() - start) / 1_000_000);
                    assertThat(newCount).isEqualTo(oldCount);
                }
                Collections.sort(oldTimes);
                Collections.sort(newTimes);
                int groups = adapter.countItemVisibilityGroups(criteria, database, COLLECTION).size();
                System.out.printf("COUNT_BENCH documents=%d text=%s legacyMedianMs=%d groupedMedianMs=%d groups=%d%n",
                        volume, text, oldTimes.get(1), newTimes.get(1), groups);
            }
        }
    }

    /**
     * Folder child counts: one listing per folder (what the per-folder contentTypes call did)
     * against one batch call. Same documents, same ACL mix; counts must agree.
     */
    @Test
    @EnabledIfSystemProperty(named = "sinergia.count.benchmark", matches = "true")
    void benchmarkFolderChildCounts() throws Exception {
        SinergiaEntity folderEntity = new SinergiaEntity();
        folderEntity.setEntityName("Cartella");
        folderEntity.setSinergiaFolder(true);
        folderEntity.setPolicies(new ArrayList<>(List.of(allow, deny)));
        folderEntity.setStructuredProperties(new ArrayList<>());
        folderEntity.setContents(new ArrayList<>());
        folderEntity.setProperties(new ArrayList<>());
        SinergiaEntity docEntity = entities.findByNameLastVersion(ENTITY, database);
        when(entities.findByNameLastVersion("Cartella", database)).thenReturn(folderEntity);
        when(entities.findAllSinergiaEntityModel(database)).thenReturn(List.of(docEntity, folderEntity));
        when(entities.findHierarchyEntityInfo(database)).thenReturn(List.of(
                new it.csa.sinergia.engine.domain.model.EntityHierarchyInfo(docEntity.getEntityName(), false, false),
                new it.csa.sinergia.engine.domain.model.EntityHierarchyInfo("Cartella", true, false)));
        for (int[] shape : new int[][]{{50, 20}, {200, 50}}) {
            template.dropCollection(COLLECTION);
            template.dropCollection("Cartella" + INSTANCES);
            List<ObjectId> parents = new ArrayList<>();
            List<Document> folders = new ArrayList<>();
            for (int f = 0; f < shape[0]; f++) {
                ObjectId id = new ObjectId();
                parents.add(id);
                folders.add(new Document("_id", id).append("data", new Document("entityName", "Cartella")));
            }
            template.getCollection("Cartella" + INSTANCES).insertMany(folders);
            List<Document> docs = new ArrayList<>();
            for (int i = 0; i < shape[0] * shape[1]; i++) {
                ObjectId parent = parents.get(i % shape[0]);
                docs.add(document(i, 2048).append("sinergiaParentId", parent).append("sinergiaAncestors", List.of(parent)));
            }
            template.getCollection(COLLECTION).insertMany(docs);
            // Hierarchy indexes are created by the first batch call (warm-up round), for both paths.
            List<String> ids = parents.stream().map(ObjectId::toHexString).toList();
            List<Long> oldTimes = new ArrayList<>();
            List<Long> newTimes = new ArrayList<>();
            for (int repeat = 0; repeat < 4; repeat++) {
                long start = System.nanoTime();
                long oldTotal = 0;
                for (String parentId : ids) {
                    SearchCriteriaDTO listing = new SearchCriteriaDTO();
                    listing.setFilters(new ArrayList<>(List.of(new SearchFilter(VIRTUAL_FIELD_PARENT_SEARCH, EQ, AND, parentId))));
                    listing.setPageNumber(0);
                    listing.setPageSize(Integer.MAX_VALUE);
                    oldTotal += service.search(listing, database, USER).size();
                }
                long oldMs = (System.nanoTime() - start) / 1_000_000;
                start = System.nanoTime();
                long newTotal = service.getHierarchyChildCounts(ids, database, USER).values().stream()
                        .flatMap(List::stream).mapToLong(t -> t.getCount()).sum();
                long newMs = (System.nanoTime() - start) / 1_000_000;
                assertThat(newTotal).isEqualTo(oldTotal);
                if (repeat > 0) { // first round is warm-up
                    oldTimes.add(oldMs);
                    newTimes.add(newMs);
                }
            }
            Collections.sort(oldTimes);
            Collections.sort(newTimes);
            System.out.printf("FOLDER_BENCH folders=%d children=%d perFolderMedianMs=%d batchMedianMs=%d%n",
                    shape[0], shape[0] * shape[1], oldTimes.get(1), newTimes.get(1));
        }
    }
}
