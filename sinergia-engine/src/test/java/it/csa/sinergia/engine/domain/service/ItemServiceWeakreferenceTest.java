package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.utils.LookupFilters;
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
        when(entities.findByNameLastVersion("source", "tenant")).thenReturn(source);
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
}
