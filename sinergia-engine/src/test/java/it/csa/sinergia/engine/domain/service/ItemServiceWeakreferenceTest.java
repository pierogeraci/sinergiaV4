package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.utils.LookupFilters;
import it.csa.sinergia.engine.domain.utils.LookupPaging;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.*;
import it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.ItemController;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemServiceWeakreferenceTest {
    @Mock SinergiaEntityUseCase entities;
    @Mock MongoDbOutputPort<ItemDocument> mongo;
    @Mock SinergiaPolicyUseCase policies;
    ItemService service;
    SinergiaEntity source, base, child, grandchild, other;
    SinergiaProperty reference;

    @BeforeEach
    void setup() {
        service = new ItemService(entities, mongo, null, null, new ItemDocumentMapper(),
                null, null, null, null, null, policies, null);
        source = entity("source");
        base = entity("base");
        child = entity("child");
        grandchild = entity("grandchild");
        other = entity("other");
        child.setParentId(base.getId());
        grandchild.setParentId(child.getId());
        reference = new SinergiaProperty();
        reference.setPropertyName("link");
        reference.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        reference.setEntityReferenceList(new ArrayList<>(List.of(ref(base, false))));
        source.setProperties(new ArrayList<>(List.of(reference)));
        lenient().when(entities.findByNameLastVersion("source", "tenant")).thenReturn(source);
    }

    SinergiaEntity entity(String name) {
        SinergiaEntity e = new SinergiaEntity();
        e.setId(new ObjectId());
        e.setEntityName(name);
        e.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        e.setProperties(new ArrayList<>());
        return e;
    }

    Reference ref(SinergiaEntity e, boolean descendants) {
        return new Reference(e.getId(), e.getEntityName(), "", "", descendants);
    }

    void resolve(SinergiaEntity e) {
        when(entities.findById(e.getId(), "tenant")).thenReturn(e);
        lenient().when(entities.findByNameLastVersion(e.getEntityName(), "tenant")).thenReturn(e);
        lenient().when(entities.findByNameLastVersionAnyStatus(e.getEntityName(), "tenant")).thenReturn(e);
    }

    ItemDocument item(SinergiaEntity e) {
        ItemDocument d = new ItemDocument();
        d.setId(new ObjectId());
        d.setSinergiaEntityModelId(e.getId());
        d.setData(new LinkedHashMap<>(Map.of("entityName", e.getEntityName(), "title", "Project")));
        return d;
    }

    void results(SinergiaEntity e, ItemDocument... documents) {
        SearchResults<ItemDocument> result = new SearchResults<>();
        result.setItems(List.of(documents));
        when(mongo.search(any(), eq("tenant"), eq(e.getEntityName() + "Instances"), eq(ItemDocument.class)))
                .thenReturn(result);
    }

    @Test
    void getAndPostUseConfiguredMandatoryFiltersAndMultipleDeduplicatedTargets() {
        resolve(base);
        resolve(other);
        reference.setEntityReferenceList(new ArrayList<>(List.of(ref(base, false), ref(other, false), ref(base, false))));
        reference.setFilters("[{\"fieldName\":\"data.region\",\"operationType\":\"EQ\",\"value\":\"IT\"}]");
        results(base, item(base), item(other)); // Defense in depth against an out-of-scope result.
        results(other, item(other));
        var controller = new ItemController(service, null, new ItemDocumentMapper());
        assertEquals(2, controller.searchWeakreference("tenant", "g", "r", "p", "u",
                "source", "link", "Pro").size());
        var response = controller.searchWeakreferenceForClient("tenant", "g", "r", "p", "u",
                "source", "link", "Pro", Map.of("filters", List.of(
                        Map.of("fieldName", "data.enabled", "operationType", "EQ", "value", true),
                        "OR", Map.of("rsqlPF", "count", "operator", "=gt=", "rsqlSF", 5))));
        assertEquals(2, response.getItems().size());
        ArgumentCaptor<SearchCriteria> criteria = ArgumentCaptor.forClass(SearchCriteria.class);
        verify(mongo, times(2)).search(criteria.capture(), eq("tenant"), eq("baseInstances"), eq(ItemDocument.class));
        String getQuery = new SearchCriteriaMapper().domainObj2OutputObject(criteria.getAllValues().get(0)).getQueryObject().toJson();
        String postQuery = new SearchCriteriaMapper().domainObj2OutputObject(criteria.getValue()).getQueryObject().toJson();
        assertTrue(getQuery.contains("\"data.region\": \"IT\""));
        assertTrue(postQuery.contains("$or"));
        assertTrue(postQuery.contains("\"data.entityName\": \"base\""));
        assertTrue(postQuery.contains("\"data.title\""));
        assertTrue(postQuery.contains("\"data.region\": \"IT\""));
        verify(entities, never()).findAllSinergiaEntityModel(any());
    }

    @Test
    void includeDescendantsExpandsTransitivePublishedTypesAndDeduplicatesOverlap() {
        resolve(base);
        resolve(child);
        grandchild.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        SinergiaEntity draft = entity("draft");
        draft.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        draft.setParentId(base.getId());
        reference.setEntityReferenceList(new ArrayList<>(List.of(ref(base, true), ref(child, false))));
        when(entities.findAllSinergiaEntityModel("tenant")).thenReturn(List.of(base, child, grandchild, other, draft));
        results(base, item(base));
        results(child, item(child));
        results(grandchild, item(grandchild));
        assertEquals(3, service.searchWeakreference("source", "link", "", "tenant", Map.of()).size());
        verify(mongo, times(3)).search(any(), eq("tenant"), anyString(), eq(ItemDocument.class));
        verify(mongo, never()).search(any(), eq("tenant"), eq("otherInstances"), eq(ItemDocument.class));
        verify(mongo, never()).search(any(), eq("tenant"), eq("draftInstances"), eq(ItemDocument.class));
    }

    @Test
    void historicalReferenceAndParentIdsResolveToCurrentDefinitions() {
        SinergiaEntity historical = entity("base");
        reference.setEntityReferenceList(new ArrayList<>(List.of(ref(historical, true))));
        child.setParentId(historical.getId());
        when(entities.findById(historical.getId(), "tenant")).thenReturn(historical);
        when(entities.findByNameLastVersion("base", "tenant")).thenReturn(base);
        when(entities.findByNameLastVersionAnyStatus("base", "tenant")).thenReturn(base);
        when(entities.findAllSinergiaEntityModel("tenant")).thenReturn(List.of(base, child));
        results(base, item(base));
        results(child, item(child));
        assertEquals(2, service.searchWeakreference("source", "link", "", "tenant", Map.of()).size());
    }

    @Test
    void policiesApplyToEachItemAndWorkflowFreeEntitiesWithPoliciesAreNotPublic() {
        resolve(base);
        SinergiaPolicy allowed = new SinergiaPolicy();
        allowed.setId(new ObjectId());
        allowed.setName("allowed");
        SinergiaPolicy denied = new SinergiaPolicy();
        denied.setId(new ObjectId());
        denied.setName("denied");
        base.setPolicies(new ArrayList<>(List.of(allowed, denied)));
        ItemDocument accessible = item(base);
        accessible.setTaskSummary(task(allowed));
        ItemDocument forbidden = item(base);
        forbidden.setTaskSummary(task(denied));
        ItemDocument unresolved = item(base);
        unresolved.setTaskSummary(new TaskSummaryDocument());
        ItemDocument workflowFree = item(base);
        when(policies.getAceListFromPolicyList(eq(List.of(allowed)), anyMap(), eq("tenant")))
                .thenReturn(List.of(new SinergiaAce()));
        when(policies.getAceListFromPolicyList(eq(List.of(denied)), anyMap(), eq("tenant"))).thenReturn(List.of());
        when(policies.getAceListFromPolicyList(eq(List.of(allowed, denied)), anyMap(), eq("tenant"))).thenReturn(List.of());
        results(base, accessible, forbidden, unresolved, workflowFree);
        var found = service.searchWeakreference("source", "link", "", "tenant", Map.of("currentProfile", "p"));
        assertEquals(1, found.size());
        assertEquals(accessible.getId().toHexString(), found.get(0).getData().get("itemId"));
    }

    TaskSummaryDocument task(SinergiaPolicy policy) {
        SinergiaNodeDocument node = new SinergiaNodeDocument();
        node.setPolicyId(policy.getId());
        TaskSummaryDocument task = new TaskSummaryDocument();
        task.setZoonWorkflowNode(node);
        task.setProcessInstanceId(1L);
        task.setTaskId(1L);
        return task;
    }

    @Test
    void malformedConfigurationAndNonReferencePropertiesFailBeforeMongo() {
        reference.setFilters("invalid");
        assertThrows(IllegalArgumentException.class, () -> service.searchWeakreference("source", "link", "", "tenant", Map.of()));
        reference.setType(SinergiaProperty.ZoonPropertyType.STRING);
        assertThrows(IllegalArgumentException.class, () -> service.searchWeakreference("source", "link", "", "tenant", Map.of()));
        verifyNoInteractions(mongo);
    }

    @Test
    void advancedLookupUsesServerTargetsAndPreservesMandatoryGroups() throws Exception {
        resolve(base);
        resolve(other);
        reference.setEntityReferenceList(new ArrayList<>(List.of(ref(base, true), ref(other, false))));
        when(entities.findAllSinergiaEntityModel("tenant")).thenReturn(List.of(base, child, other));
        reference.setFilters("[{\"rsqlPF\":\"region\",\"operator\":\"==\",\"rsqlSF\":\"IT\"}]");
        results(base, item(base));
        results(child, item(child));
        results(other, item(other));
        var request = advanced("""
                {"entityType":"source","propertyName":"link","charactersToSearch":"Project",
                 "filters":[[{"rsqlPF":"status","operator":"==","rsqlSF":"active"},"OR",
                 {"rsqlPF":"count","operator":"=gt=","rsqlSF":5}],"AND",
                 {"rsqlPF":"enabled","operator":"==","rsqlSF":true}]}
                """);
        request.setEntityList(List.of("forbidden"));
        request.setSortOrder(new it.csa.sinergia.engine.domain.model.search.SearchSortOrder(
                "data.title", it.csa.sinergia.engine.domain.model.search.SearchSortDirection.ASC));
        assertEquals(3, service.search(request, "tenant", Map.of()).size());
        ArgumentCaptor<SearchCriteria> queries = ArgumentCaptor.forClass(SearchCriteria.class);
        verify(mongo, times(3)).search(queries.capture(), eq("tenant"), anyString(), eq(ItemDocument.class));
        for (SearchCriteria criteria : queries.getAllValues()) {
            String query = new SearchCriteriaMapper().domainObj2OutputObject(criteria).getQueryObject().toJson();
            assertTrue(query.contains("\"data.region\": \"IT\""));
            assertTrue(query.contains("\"$or\""));
            assertTrue(query.contains("\"data.enabled\": true"));
            assertTrue(query.contains("\"data.entityName\""));
            assertTrue(query.contains("\"data.title\""));
            assertEquals(request.getSortOrder(), criteria.getSortOrder());
        }
        verify(mongo, never()).search(any(), anyString(), eq("forbiddenInstances"), any());
    }

    @Test
    void advancedLookupRejectsInvalidContextsAndFlatFilterBypass() throws Exception {
        for (String json : List.of("null", "[]", "{}", """
                {"entityType":"source","propertyName":"link","entityList":["forbidden"]}
                """, """
                {"entityType":"source","propertyName":"link","filters":null}
                """, """
                {"entityType":"source","propertyName":"link","charactersToSearch":null}
                """, """
                {"entityType":"source","propertyName":"link","filters":["OR"]}
                """)) {
            var request = advanced(json);
            assertThrows(IllegalArgumentException.class, () -> service.search(request, "tenant", Map.of()), json);
        }
        var request = advanced("{\"entityType\":\"source\",\"propertyName\":\"link\"}");
        request.setFilters(List.of(new it.csa.sinergia.engine.domain.model.search.SearchFilter()));
        assertThrows(IllegalArgumentException.class, () -> service.search(request, "tenant", Map.of()));
        verifyNoInteractions(mongo);
    }

    @Test
    void advancedLookupRechecksCurrentConfigurationAndPoliciesWithoutWorkflow() throws Exception {
        resolve(base);
        results(base, item(base));
        var request = advanced("{\"entityType\":\"source\",\"propertyName\":\"link\"}");
        assertEquals(1, service.search(request, "tenant", Map.of()).size());
        reference.setFilters("not JSON");
        assertThrows(IllegalArgumentException.class, () -> service.search(request, "tenant", Map.of()));
        reference.setFilters(null);
        base.setPolicies(new ArrayList<>(List.of(new SinergiaPolicy())));
        assertTrue(service.search(request, "tenant", Map.of()).isEmpty());
        reference.setType(SinergiaProperty.ZoonPropertyType.STRING);
        assertThrows(IllegalArgumentException.class, () -> service.search(request, "tenant", Map.of()));
    }

    private it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO advanced(String json) throws Exception {
        var request = new it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO();
        request.setLookupContext(new com.fasterxml.jackson.databind.ObjectMapper().readTree(json));
        return request;
    }

    ItemDocument sorted(SinergiaEntity e, String title, Object rank) {
        ItemDocument d = item(e);
        d.getData().put("title", title);
        if (rank != null) d.getData().put("rank", rank);
        return d;
    }

    List<String> sortedTitles(String direction) throws Exception {
        var request = advanced("{\"entityType\":\"source\",\"propertyName\":\"link\"}");
        request.setSortOrder(new it.csa.sinergia.engine.domain.model.search.SearchSortOrder("data.rank",
                it.csa.sinergia.engine.domain.model.search.SearchSortDirection.valueOf(direction)));
        return service.search(request, "tenant", Map.of()).stream().map(i -> (String) i.getData().get("title")).toList();
    }

    @Test
    void advancedLookupSortsInterleavedTargetsGloballyAndStably() throws Exception {
        resolve(base);
        lenient().when(entities.findByNameLastVersionAnyStatus("child", "tenant")).thenReturn(child);
        lenient().when(entities.findByNameLastVersion("child", "tenant")).thenReturn(child);
        lenient().when(entities.findById(child.getId(), "tenant")).thenReturn(child);
        lenient().when(entities.findByNameLastVersionAnyStatus("base", "tenant")).thenReturn(base);
        reference.setEntityReferenceList(new ArrayList<>(List.of(ref(base, true))));
        when(entities.findAllSinergiaEntityModel("tenant")).thenReturn(List.of(child));
        results(base, sorted(base, "b1", 1), sorted(base, "b3", 3), sorted(base, "bNone", null), sorted(base, "b5", 5));
        results(child, sorted(child, "c2", 2), sorted(child, "c3", 3), sorted(child, "c4", 4.5), sorted(child, "cNone", null));
        assertEquals(List.of("bNone", "cNone", "b1", "c2", "b3", "c3", "c4", "b5"), sortedTitles("ASC"));
        assertEquals(List.of("b5", "c4", "b3", "c3", "c2", "b1", "bNone", "cNone"), sortedTitles("DESC"));
    }

    @Test
    void sortValuesOfDifferentTypesHaveDeterministicOrder() {
        assertTrue(ItemService.compareLookupSortValues(null, 1) < 0);
        assertTrue(ItemService.compareLookupSortValues(2, "a") < 0);
        assertTrue(ItemService.compareLookupSortValues("a", true) < 0);
        assertEquals(0, ItemService.compareLookupSortValues(1, 1.0));
        assertTrue(ItemService.compareLookupSortValues("a", "b") < 0);
    }

    @Test
    void advancedSessionKeepsAllAuthorizedRowsAndRequestedSortUsingBoundedBatches() throws Exception {
        resolve(base);
        List<ItemDocument> records = new ArrayList<>();
        for (int i = 0; i < 150; i++) records.add(item(base));
        when(mongo.search(any(), eq("tenant"), eq("baseInstances"), eq(ItemDocument.class)))
                .thenAnswer(invocation -> {
                    SearchCriteria criteria = invocation.getArgument(0);
                    assertEquals(LookupPaging.BATCH_SIZE, criteria.getPageSize());
                    assertEquals("data.title", criteria.getSortOrder().getFieldName());
                    assertFalse(criteria.isCountResults());
                    SearchResults<ItemDocument> result = new SearchResults<>();
                    result.setItems(records.stream().skip((long) criteria.getPageNumber() * criteria.getPageSize())
                            .limit(criteria.getPageSize()).toList());
                    return result;
                });
        var request = advanced("{\"entityType\":\"source\",\"propertyName\":\"link\"}");
        request.setSortOrder(new it.csa.sinergia.engine.domain.model.search.SearchSortOrder(
                "data.title", it.csa.sinergia.engine.domain.model.search.SearchSortDirection.DESC));
        assertEquals(150, service.search(request, "tenant", Map.of()).size());
        verify(mongo, times(2)).search(any(), eq("tenant"), eq("baseInstances"), eq(ItemDocument.class));
    }

    @Test
    void cycleFailsClosedBeforeAnyCollectionQuery() {
        resolve(base);
        SinergiaEntity cyclic = entity("cyclic");
        cyclic.setParentId(cyclic.getId());
        resolve(cyclic);
        reference.setEntityReferenceList(new ArrayList<>(List.of(ref(base, true))));
        when(entities.findAllSinergiaEntityModel("tenant")).thenReturn(List.of(cyclic));
        assertThrows(IllegalArgumentException.class, () -> service.searchWeakreference("source", "link", "", "tenant", Map.of(),
                LookupFilters.parse(List.of())));
        verifyNoInteractions(mongo);
    }

    /** Simulates the real ordered keyset contract instead of returning the same page forever. */
    void pagedResults(SinergiaEntity entity, List<ItemDocument> documents) {
        when(mongo.search(any(), eq("tenant"), eq(entity.getEntityName() + "Instances"), eq(ItemDocument.class)))
                .thenAnswer(invocation -> {
                    SearchCriteria criteria = invocation.getArgument(0);
                    assertTrue(criteria.getPageSize() <= LookupPaging.BATCH_SIZE);
                    assertEquals(0, criteria.getPageNumber());
                    assertEquals("_id", criteria.getSortOrder().getFieldName());
                    assertFalse(criteria.isCountResults());
                    ObjectId after = criteria.getFilters().stream().filter(f -> "_id".equals(f.getFieldName()))
                            .map(f -> (ObjectId) f.getValue()).findFirst().orElse(null);
                    SearchResults<ItemDocument> page = new SearchResults<>();
                    page.setItems(documents.stream().filter(d -> after == null || d.getId().compareTo(after) > 0)
                            .sorted(Comparator.comparing(ItemDocument::getId)).limit(criteria.getPageSize()).toList());
                    return page;
                });
    }

    @Test
    void thousandsOfDeniedRowsDoNotHideLaterAuthorizedRowsAndEmptyPagesAreNotTerminal() {
        resolve(base);
        SinergiaPolicy denied = new SinergiaPolicy();
        denied.setId(new ObjectId());
        denied.setName("denied");
        SinergiaPolicy granted = new SinergiaPolicy();
        granted.setId(new ObjectId());
        granted.setName("granted");
        base.setPolicies(new ArrayList<>(List.of(denied, granted)));
        when(policies.getAceListFromPolicyList(eq(List.of(denied)), anyMap(), eq("tenant"))).thenReturn(List.of());
        when(policies.getAceListFromPolicyList(eq(List.of(granted)), anyMap(), eq("tenant")))
                .thenReturn(List.of(new SinergiaAce()));
        List<ItemDocument> records = new ArrayList<>();
        for (int i = 0; i < 2300; i++) {
            ItemDocument d = item(base);
            d.setTaskSummary(task(denied));
            records.add(d);
        }
        for (int i = 0; i < 3; i++) {
            ItemDocument d = item(base);
            d.setTaskSummary(task(granted));
            records.add(d);
        }
        pagedResults(base, records);
        var first = service.searchWeakreferencePage("source", "link", "", "tenant", Map.of(),
                LookupFilters.parse(List.of()), 2, null);
        assertTrue(first.items().isEmpty());
        assertFalse(first.lastPage());
        assertNotNull(first.cursor());
        verify(mongo, times(20)).search(any(), eq("tenant"), anyString(), eq(ItemDocument.class));
        var second = service.searchWeakreferencePage("source", "link", "", "tenant", Map.of(),
                LookupFilters.parse(List.of()), 2, first.cursor());
        assertEquals(2, second.items().size());
        assertFalse(second.lastPage());
        var third = service.searchWeakreferencePage("source", "link", "", "tenant", Map.of(),
                LookupFilters.parse(List.of()), 2, second.cursor());
        assertEquals(1, third.items().size());
        assertTrue(third.lastPage());
        assertNull(third.cursor());
        assertEquals(records.get(2302).getId().toHexString(), third.items().get(0).getData().get("itemId"));
    }

    @Test
    void overlappingRootsHaveStableDeduplicatedPagesAndExactLastPage() {
        resolve(base);
        resolve(child);
        reference.setEntityReferenceList(new ArrayList<>(List.of(ref(base, true), ref(child, true), ref(base, false))));
        when(entities.findAllSinergiaEntityModel("tenant")).thenReturn(List.of(grandchild, child, base));
        pagedResults(base, List.of(item(base), item(base)));
        pagedResults(child, List.of(item(child)));
        pagedResults(grandchild, List.of(item(grandchild)));
        Set<String> found = new HashSet<>();
        String cursor = null;
        for (int page = 0; page < 2; page++) {
            var result = service.searchWeakreferencePage("source", "link", "", "tenant", Map.of(),
                    LookupFilters.parse(List.of()), 2, cursor);
            assertEquals(2, result.items().size());
            assertEquals(page == 1, result.lastPage());
            result.items().forEach(d -> assertTrue(found.add((String) d.getData().get("itemId"))));
            cursor = result.cursor();
        }
        assertEquals(4, found.size());
        assertNull(cursor);
    }

    @Test
    void largeSubtypeCatalogCapsCollectionFanOutAndResumesThroughEmptyCollections() {
        resolve(base);
        reference.setEntityReferenceList(new ArrayList<>(List.of(ref(base, true))));
        List<SinergiaEntity> catalog = new ArrayList<>();
        for (int i = 0; i < 250; i++) {
            var subtype = entity(String.format("type%03d", i));
            subtype.setParentId(base.getId());
            catalog.add(subtype);
        }
        when(entities.findAllSinergiaEntityModel("tenant")).thenReturn(catalog);
        when(mongo.search(any(), eq("tenant"), anyString(), eq(ItemDocument.class))).thenAnswer(invocation -> {
            SearchResults<ItemDocument> page = new SearchResults<>();
            page.setItems(List.of());
            return page;
        });
        var first = service.searchWeakreferencePage("source", "link", "", "tenant", Map.of(),
                LookupFilters.parse(List.of()), 5, null);
        assertFalse(first.lastPage());
        verify(mongo, times(100)).search(any(), eq("tenant"), anyString(), eq(ItemDocument.class));
        verify(entities, times(1)).findByNameLastVersionAnyStatus("base", "tenant");
        var second = service.searchWeakreferencePage("source", "link", "", "tenant", Map.of(),
                LookupFilters.parse(List.of()), 5, first.cursor());
        assertFalse(second.lastPage());
        var third = service.searchWeakreferencePage("source", "link", "", "tenant", Map.of(),
                LookupFilters.parse(List.of()), 5, second.cursor());
        assertTrue(third.lastPage());
        verify(mongo, times(251)).search(any(), eq("tenant"), anyString(), eq(ItemDocument.class));
    }

    @Test
    void cursorCannotAddATargetOutsideTheConfiguredScope() {
        resolve(base);
        assertThrows(IllegalArgumentException.class, () -> service.searchWeakreferencePage(
                "source", "link", "", "tenant", Map.of(), LookupFilters.parse(List.of()), 5,
                new LookupPaging.Position("outside", null).encode()));
        verifyNoInteractions(mongo);
    }

    @Test
    void exactBatchBoundaryAndLargeCallerLimitAreHandledWithoutDuplicates() {
        resolve(base);
        List<ItemDocument> records = new ArrayList<>();
        for (int i = 0; i < 200; i++) records.add(item(base));
        pagedResults(base, records);
        var first = service.searchWeakreferencePage("source", "link", "", "tenant", Map.of(),
                LookupFilters.parse(List.of()), Integer.MAX_VALUE, null);
        assertEquals(100, first.items().size());
        assertFalse(first.lastPage());
        var second = service.searchWeakreferencePage("source", "link", "", "tenant", Map.of(),
                LookupFilters.parse(List.of()), Integer.MAX_VALUE, first.cursor());
        assertEquals(100, second.items().size());
        assertTrue(second.lastPage());
        assertNull(second.cursor());
        Set<Object> ids = new HashSet<>();
        first.items().forEach(d -> assertTrue(ids.add(d.getData().get("itemId"))));
        second.items().forEach(d -> assertTrue(ids.add(d.getData().get("itemId"))));
    }
}
