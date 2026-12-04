package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.*;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaEntityEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.EntityFormPayload;
import it.csa.sinergia.engine.infrastructure.mapper.*;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static it.csa.sinergia.engine.domain.service.IncrementalEntityInheritanceTest.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Exercises real update, mapping, hierarchy, property relations and sync events. */
class SinergiaEntityBaseChangeTest {
    private final Map<ObjectId, SinergiaEntityDocument> documents = new LinkedHashMap<>();
    private final Map<ObjectId, SinergiaEntityHierarchyList> hierarchies = new LinkedHashMap<>();
    private final Map<ObjectId, Property2Entity> properties = new HashMap<>();
    private MongoDbOutputPort<SinergiaEntityDocument> mongo;
    private SinergiaEntityHierarchyListUseCase hierarchy;
    private Property2EntityUseCase propertyRelations;
    private Permission2EntityUseCase permissionRelations;
    private Layout2EntityUseCase layoutRelations;
    private EventHandler events;
    private SinergiaEntityDocumentMapper mapper;
    private SinergiaEntityService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setup() {
        mongo = mock(MongoDbOutputPort.class);
        hierarchy = mock(SinergiaEntityHierarchyListUseCase.class);
        propertyRelations = mock(Property2EntityUseCase.class);
        permissionRelations = mock(Permission2EntityUseCase.class);
        layoutRelations = mock(Layout2EntityUseCase.class);
        events = mock(EventHandler.class);
        SinergiaPropertyDocumentMapper p = new SinergiaPropertyDocumentMapper();
        SinergiaPermissionToDocumentMapper permission = new SinergiaPermissionToDocumentMapper(new ComponentToDocumentMapper());
        mapper = new SinergiaEntityDocumentMapper(p, new SinergiaJobDocumentMapper(),
                new SinergiaActionToDocumentMapper(new ComponentToDocumentMapper()), permission, permission,
                new SinergiaStructuredPropertyDocumentMapper(p), new SinergiaContentToDocumentMapper(),
                new SinergiaWorkflowToDocumentMapper(), new SinergiaPolicyToDocumentMapper(), new SinergiaLayoutToDocumentMapper());
        Content2EntityUseCase contentRelations = mock(Content2EntityUseCase.class);
        service = new SinergiaEntityService(events, mongo, hierarchy, null, propertyRelations,
                null, null, permissionRelations, contentRelations, null, null, null, layoutRelations);
        ReflectionTestUtils.setField(service, "sinergiaEntityDocumentMapper", mapper);
        when(mongo.findById(any(), eq("tenant"), anyString(), eq(SinergiaEntityDocument.class)))
                .thenAnswer(call -> Optional.ofNullable(documents.get(call.getArgument(0))));
        when(mongo.findDocumentListByFieldEqualsTo(eq("entityName"), anyString(), eq("tenant"),
                anyString(), eq(SinergiaEntityDocument.class))).thenAnswer(call -> documents.values().stream()
                .filter(doc -> doc.getEntityName().equals(call.getArgument(1))).toList());
        when(mongo.save(any(), eq("tenant"), anyString())).thenAnswer(call -> {
            SinergiaEntityDocument doc = call.getArgument(0);
            documents.put(doc.getId(), doc);
            return doc;
        });
        when(mongo.update(any(), eq("tenant"), anyString())).thenAnswer(call -> {
            SinergiaEntityDocument doc = call.getArgument(0);
            documents.put(doc.getId(), doc);
            return com.mongodb.client.result.UpdateResult.acknowledged(1, 1L, null);
        });
        when(hierarchy.findByEntityId(any(), eq("tenant"))).thenAnswer(call -> hierarchies.values().stream()
                .filter(h -> h.getEntityId().equals(call.getArgument(0))).findFirst().orElseThrow());
        when(hierarchy.findByChildId(any(), eq("tenant"))).thenAnswer(call -> hierarchies.values().stream()
                .filter(h -> h.getChildrenIds().contains(call.getArgument(0))).toList());
        when(hierarchy.addChild(any(), any(), eq("tenant"), anyString())).thenAnswer(call -> {
            SinergiaEntityHierarchyList h = hierarchies.get(call.getArgument(0));
            h.getChildrenIds().add(call.getArgument(1));
            return h;
        });
        when(hierarchy.removeChild(any(), any(), eq("tenant"), anyString())).thenAnswer(call -> {
            SinergiaEntityHierarchyList h = hierarchies.get(call.getArgument(0));
            h.getChildrenIds().remove(call.getArgument(1));
            return h;
        });
        when(hierarchy.updateEntityId(any(), any(), eq("tenant"), anyString())).thenAnswer(call -> {
            SinergiaEntityHierarchyList h = hierarchies.get(call.getArgument(0));
            h.setEntityId(call.getArgument(1));
            return h;
        });
        when(propertyRelations.findByPropertyId(any(), eq("tenant"))).thenAnswer(call ->
                properties.computeIfAbsent(call.getArgument(0), id ->
                        new Property2Entity(id, id, new ArrayList<>())));
        when(propertyRelations.addEntityToProperty(any(), any(), eq("tenant"), anyString())).thenAnswer(call -> {
            Property2Entity relation = properties.get(call.getArgument(0));
            relation.getEntityIds().add(call.getArgument(1));
            return relation;
        });
        when(propertyRelations.removeEntityFromProperty(any(), any(), eq("tenant"), anyString())).thenAnswer(call -> {
            Property2Entity relation = properties.get(call.getArgument(0));
            relation.getEntityIds().remove(call.getArgument(1));
            return relation;
        });
    }

    private SinergiaEntity store(SinergiaEntity entity) {
        SinergiaEntityDocument doc = mapper.domainObj2OutputObject(entity);
        doc.setLatestVersion(true);
        doc.setVersion(1);
        documents.put(entity.getId(), doc);
        SinergiaEntityHierarchyList h = new SinergiaEntityHierarchyList(new ObjectId(), entity.getId(), new ArrayList<>());
        hierarchies.put(h.getId(), h);
        return entity;
    }

    private List<ObjectId> descendants(SinergiaEntity entity) {
        return hierarchy.findByEntityId(entity.getId(), "tenant").getChildrenIds();
    }

    @Test
    void draftFirstAssignmentThenReplacementPreservesFieldsAndMovesWholeSubtree() {
        SinergiaEntity a = store(entity("A", field("a")));
        SinergiaEntity b = entity("B", field("b"));
        SinergiaStructuredProperty g = group("contacts", field("pec"));
        b.setStructuredProperties(new ArrayList<>(List.of(g)));
        store(b);
        SinergiaEntity current = store(entity("PA", field("local")));
        ObjectId child = new ObjectId();
        descendants(current).add(child);
        current.setParentId(a.getId());
        current = service.update(current, "tenant", "admin");
        assertEquals(2, current.getProperties().size());
        assertTrue(descendants(a).containsAll(List.of(current.getId(), child)));
        current.setParentId(b.getId());
        current = service.simpleUpdate(current, "tenant", "admin");
        assertEquals(3, current.getProperties().size());
        assertEquals(1, current.getStructuredProperties().size());
        assertFalse(descendants(a).contains(child));
        assertFalse(descendants(a).contains(current.getId()));
        assertTrue(descendants(b).containsAll(List.of(current.getId(), child)));
        assertTrue(properties.get(g.getId()).getEntityIds().contains(current.getId()));
        assertTrue(properties.get(g.getProperties().get(0).getId()).getEntityIds().contains(current.getId()));
        assertEquals(5, businessFields(current));
        verify(events, times(2)).publishAndPersist(any(RegisterSinergiaEntityEvent.class));
        int count = documents.size();
        service.update(current, "tenant", "admin");
        assertEquals(count, documents.size());
        assertEquals(3, service.findById(current.getId(), "tenant").getProperties().size());
    }

    @Test
    void publishedChangesVersionAndKeepsHistoricalDocumentsAndNestedReferences() {
        SinergiaEntity a = entity("A", field("a"));
        SinergiaStructuredProperty g = group("contacts", field("pec"));
        a.setStructuredProperties(new ArrayList<>(List.of(g)));
        store(a);
        SinergiaEntity b = store(entity("B", field("b")));
        SinergiaEntity current = entity("PA", field("local"));
        current.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        store(current);
        ObjectId firstId = current.getId();
        current.setParentId(a.getId());
        current = service.update(current, "tenant", "admin");
        ObjectId secondId = current.getId();
        assertNotEquals(firstId, secondId);
        assertFalse(documents.get(firstId).isLatestVersion());
        assertNotNull(documents.get(firstId).getEndDate());
        assertEquals(1, documents.get(firstId).getProperties().size());
        current.setParentId(b.getId());
        current = service.update(current, "tenant", "admin");
        assertNotEquals(secondId, current.getId());
        assertTrue(documents.containsKey(firstId));
        assertTrue(documents.containsKey(secondId));
        assertEquals(3, documents.get(current.getId()).getVersion());
        assertFalse(descendants(a).contains(secondId));
        assertTrue(descendants(b).contains(current.getId()));
        SinergiaProperty nested = current.getStructuredProperties().get(0).getProperties().get(0);
        assertEquals(current.getId(), nested.getEntityId());
        assertEquals(g.getId(), nested.getStructuredId());
        assertEquals(List.of(current.getId()), properties.get(nested.getId()).getEntityIds());
        verify(events, times(2)).publishAndPersist(any(RegisterSinergiaEntityEvent.class));
    }

    @Test
    void staleBaseReferenceResolvesCurrentVersionAndCyclesFailBeforeWrites() {
        SinergiaEntity original = store(entity("A", field("old")));
        SinergiaEntity latest = entity("A", field("latest"));
        store(latest);
        documents.get(latest.getId()).setVersion(2);
        documents.get(original.getId()).setLatestVersion(false);
        SinergiaEntity current = store(entity("PA", field("local")));
        current.setParentId(original.getId());
        current = service.update(current, "tenant", "admin");
        assertEquals(latest.getId(), current.getParentId());
        assertEquals("latest", current.getProperties().get(1).getPropertyName());
        SinergiaEntity cyclic = store(entity("cycle"));
        documents.get(cyclic.getId()).setParentId(current.getId());
        current.setParentId(cyclic.getId());
        clearInvocations(mongo, events, hierarchy, propertyRelations);
        SinergiaEntity request = current;
        assertThrows(BusinessRuleViolationException.class, () -> service.update(request, "tenant", "admin"));
        verify(mongo, never()).save(any(), anyString(), anyString());
        verify(mongo, never()).update(any(), anyString(), anyString());
        verifyNoInteractions(events, propertyRelations);
        verify(hierarchy, never()).addChild(any(), any(), anyString(), anyString());
    }

    private static SinergiaProperty column(String name) {
        SinergiaProperty property = field(name);
        property.setTableColumn(true);
        return property;
    }

    private SinergiaEntity baseWithChoice(String choice, SinergiaProperty... fields) {
        SinergiaEntity base = entity("base", fields);
        base.setOpenPropertyName(choice);
        return store(base);
    }

    private SinergiaEntity derivedRequest(SinergiaEntity base, String openPropertyName) {
        SinergiaEntity request = entity("derived");
        request.setId(null);
        request.setParentId(base.getId());
        request.setOpenPropertyName(openPropertyName);
        return request;
    }

    @Test
    void creationWithBaseCopiesTheBaseChoiceWhenTheRequestDoesNotSpecifyOne() {
        SinergiaEntity base = baseWithChoice("code", column("code"), column("subject"));
        SinergiaEntity created = service.create(derivedRequest(base, null), "tenant", "admin");
        assertEquals("code", created.getOpenPropertyName());
        assertEquals("code", documents.get(created.getId()).getOpenPropertyName());
    }

    @Test
    void creationWithBaseKeepsAnExplicitChoiceOrExplicitNone() {
        SinergiaEntity base = baseWithChoice("code", column("code"), column("subject"));
        assertEquals("subject", service.create(derivedRequest(base, "subject"), "tenant", "admin")
                .getOpenPropertyName());
        SinergiaEntity none = derivedRequest(base, "");
        none.setEntityName("derived_without_choice");
        assertNull(service.create(none, "tenant", "admin").getOpenPropertyName());
    }

    @Test
    void creationWithBaseDoesNotCopyAStaleBaseChoice() {
        SinergiaEntity base = baseWithChoice("hidden", field("hidden"), column("code"));
        SinergiaEntity created = service.create(derivedRequest(base, null), "tenant", "admin");
        assertNull(created.getOpenPropertyName());
    }

    @Test
    void baseChangeKeepsTheLocalChoiceAndNeverImportsTheNewBaseChoice() {
        SinergiaEntity base = baseWithChoice("code", column("code"));
        SinergiaEntity withChoice = entity("PA", column("local"));
        withChoice.setOpenPropertyName("local");
        store(withChoice);
        withChoice.setParentId(base.getId());
        withChoice.setOpenPropertyName(null); // chiamante che non conosce il campo
        assertEquals("local", service.update(withChoice, "tenant", "admin").getOpenPropertyName());

        SinergiaEntity withoutChoice = store(entity("PB", column("other")));
        withoutChoice.setParentId(base.getId());
        assertNull(service.update(withoutChoice, "tenant", "admin").getOpenPropertyName());
    }

    @Test
    void baseChangeCanChooseAFieldAddedByTheNewBaseInTheSameRequest() {
        SinergiaEntity base = baseWithChoice(null, column("code"));
        SinergiaEntity request = store(entity("PA", column("local")));
        request.setParentId(base.getId());
        request.setOpenPropertyName("code");
        assertEquals("code", service.update(request, "tenant", "admin").getOpenPropertyName());
    }

    @Test
    void removingTheBaseKeepsAChoiceOnAPreviouslyInheritedField() {
        SinergiaEntity base = baseWithChoice(null, column("code"));
        SinergiaEntity request = store(entity("PA", column("local")));
        request.setParentId(base.getId());
        request.setOpenPropertyName("code");
        request = service.update(request, "tenant", "admin");
        request.setParentId(null);
        request = service.update(request, "tenant", "admin");
        assertNull(request.getParentId());
        assertEquals("code", request.getOpenPropertyName());
    }

    @Test
    void creationNormalizesTheColumnOrderOnThePersistedFields() {
        SinergiaEntity request = entity("ordered", column("code"), column("subject"), field("note"));
        request.setOpenPropertyName("code");
        request.setTableColumnOrder(new ArrayList<>(Arrays.asList("subject", "missing", "note", "code",
                "folders", "subject", null, "modificationUser")));
        SinergiaEntity created = service.create(request, "tenant", "admin");
        assertEquals(List.of("subject", "modificationUser"), created.getTableColumnOrder());
        assertEquals(List.of("subject", "modificationUser"), documents.get(created.getId()).getTableColumnOrder());
    }

    @Test
    void creationWithBaseCopiesTheBaseOrderThenKeepsItLocal() {
        SinergiaEntity base = entity("base", column("code"), column("subject"), column("date"));
        base.setTableColumnOrder(new ArrayList<>(List.of("date", "code")));
        store(base);
        SinergiaEntity created = service.create(derivedRequest(base, null), "tenant", "admin");
        assertEquals(List.of("date", "code"), created.getTableColumnOrder());

        SinergiaEntity explicit = derivedRequest(base, null);
        explicit.setEntityName("derived_explicit");
        explicit.setTableColumnOrder(new ArrayList<>(List.of("subject")));
        assertEquals(List.of("subject"), service.create(explicit, "tenant", "admin").getTableColumnOrder());

        SinergiaEntity natural = derivedRequest(base, null);
        natural.setEntityName("derived_natural");
        natural.setTableColumnOrder(new ArrayList<>());
        assertNull(service.create(natural, "tenant", "admin").getTableColumnOrder());
    }

    @Test
    void updateWithoutOrderPreservesItAndAnEmptyListResetsIt() {
        SinergiaEntity entity = entity("PA", column("code"), column("subject"));
        entity.setTableColumnOrder(new ArrayList<>(List.of("subject", "code")));
        store(entity);
        entity.setTableColumnOrder(null); // chiamante che non conosce il campo
        SinergiaEntity updated = service.update(entity, "tenant", "admin");
        assertEquals(List.of("subject", "code"), updated.getTableColumnOrder());

        updated.setTableColumnOrder(new ArrayList<>());
        assertNull(service.update(updated, "tenant", "admin").getTableColumnOrder());
    }

    @Test
    void updateDropsTheOpenFieldAndColumnsThatAreNoLongerListColumns() {
        SinergiaEntity entity = entity("PA", column("code"), column("subject"), column("date"));
        entity.setTableColumnOrder(new ArrayList<>(List.of("date", "subject", "code")));
        store(entity);
        entity.setOpenPropertyName("code");
        entity.getProperties().stream().filter(p -> p.getPropertyName().equals("subject"))
                .forEach(p -> p.setTableColumn(false));
        entity.setTableColumnOrder(null);
        assertEquals(List.of("date"), service.update(entity, "tenant", "admin").getTableColumnOrder());
    }

    @Test
    void baseChangeKeepsTheLocalOrder() {
        SinergiaEntity base = entity("base", column("code"));
        base.setTableColumnOrder(new ArrayList<>(List.of("code")));
        store(base);
        SinergiaEntity local = entity("PA", column("a"), column("b"));
        local.setTableColumnOrder(new ArrayList<>(List.of("b", "a")));
        store(local);
        local.setParentId(base.getId());
        local.setTableColumnOrder(null);
        assertEquals(List.of("b", "a"), service.update(local, "tenant", "admin").getTableColumnOrder());
    }

    @Test
    void collisionFailsBeforePersistenceRelationshipsOrSync() {
        SinergiaEntity base = store(entity("base", field("code")));
        SinergiaEntity request = store(entity("PA", field("code")));
        request.setParentId(base.getId());
        assertThrows(BusinessRuleViolationException.class, () -> service.update(request, "tenant", "admin"));
        verify(mongo, never()).save(any(), anyString(), anyString());
        verifyNoInteractions(events, propertyRelations, hierarchy);
    }

    @Test
    void removingBaseRetainsFieldsButRemovesAncestorMembership() {
        SinergiaEntity base = store(entity("base", field("code")));
        SinergiaEntity request = store(entity("PA", field("local")));
        request.setParentId(base.getId());
        request = service.update(request, "tenant", "admin");
        request.setParentId(null);
        request = service.update(request, "tenant", "admin");
        assertNull(request.getParentId());
        assertEquals(2, request.getProperties().size());
        assertFalse(descendants(base).contains(request.getId()));
    }

    @Test
    void retainsLocalLayoutsAndPermissionsButDoesNotImportBaseGrants() {
        SinergiaEntity base = store(entity("base", field("base-field")));
        SinergiaPermission baseGrant = new SinergiaPermission();
        baseGrant.setId(new ObjectId());
        base.setPermissions(new ArrayList<>(List.of(baseGrant)));
        documents.put(base.getId(), mapper.domainObj2OutputObject(base));
        SinergiaEntity local = entity("PA", field("local"));
        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(new ObjectId());
        layout.setName("local-layout");
        layout.setEntityId(local.getId());
        local.setLayouts(new ArrayList<>(List.of(layout)));
        local.setDefaultLayoutId(layout.getId());
        SinergiaPermission localGrant = new SinergiaPermission();
        localGrant.setId(new ObjectId());
        localGrant.setName("local-grant");
        localGrant.setEntityId(local.getId());
        local.setPermissions(new ArrayList<>(List.of(localGrant)));
        local.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.NOTE);
        store(local);
        SinergiaEntity request = entity("PA");
        request.setId(local.getId());
        request.setParentId(base.getId());
        // Come l'Admin, la richiesta rimanda il layout già associato: null significherebbe «Nessuno».
        request.setDefaultLayoutId(layout.getId());
        request.setPermissions(new ArrayList<>());
        request.setLayouts(new ArrayList<>());
        request.setTemplateHtml(null);
        request.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        Layout2Entity layoutRelation = new Layout2Entity(new ObjectId(), layout.getId(),
                new ArrayList<>(List.of(local.getId())));
        Permission2Entity permissionRelation = new Permission2Entity(new ObjectId(), localGrant.getId(),
                new ArrayList<>(List.of(local.getId())));
        when(layoutRelations.findByLayoutId(layout.getId(), "tenant")).thenReturn(layoutRelation);
        when(permissionRelations.findByPermissionId(localGrant.getId(), "tenant")).thenReturn(permissionRelation);
        request = service.update(request, "tenant", "admin");
        assertEquals(layout.getId(), request.getDefaultLayoutId());
        assertEquals(layout.getId(), request.getLayouts().get(0).getId());
        assertEquals(localGrant.getId(), request.getPermissions().get(0).getId());
        assertEquals(1, request.getPermissions().size());
        assertEquals(SinergiaEntity.SinergiaEntityTemplate.NOTE, request.getTemplateHtml());
        assertEquals(request.getId(), request.getLayouts().get(0).getEntityId());
        assertEquals(request.getId(), request.getPermissions().get(0).getEntityId());
        verify(layoutRelations).removeChildFromLayout(layoutRelation.getId(), local.getId(), "tenant", "admin");
        verify(layoutRelations).addChildToLayout(layoutRelation.getId(), request.getId(), "tenant", "admin");
        verify(permissionRelations).removeEntityFromPermission(permissionRelation.getId(), local.getId(), "tenant", "admin");
        verify(permissionRelations).addEntityToPermission(permissionRelation.getId(), request.getId(), "tenant", "admin");
        org.mockito.ArgumentCaptor<RegisterSinergiaEntityEvent> event =
                org.mockito.ArgumentCaptor.forClass(RegisterSinergiaEntityEvent.class);
        verify(events).publishAndPersist(event.capture());
        assertEquals(request.getId().toHexString(), event.getValue().getEntityId());
        String payload = new String(event.getValue().getCloudEvent().getData().toBytes(),
                java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(payload.contains("base-field"));
        // The only storage touched by the update is the definition collection, never items.
        verify(mongo, never()).save(any(), anyString(), argThat(collection -> !"SinergiaEntityModel".equals(collection)));
    }
}
