package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.EntityOpenProperty;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Il campo per Apri è validato dal server sulle proprietà che saranno persistite, e le
 * modifiche alle proprietà che lo invaliderebbero sono respinte prima di qualunque scrittura.
 */
class EntityOpenPropertyValidationTest {

    private static final String TENANT = "tenant";
    private static final String USER = "admin";

    static SinergiaProperty column(String name) {
        SinergiaProperty property = new SinergiaProperty();
        property.setId(new ObjectId());
        property.setPropertyName(name);
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.TEXTBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.NONE);
        property.setTableColumn(true);
        return property;
    }

    static SinergiaProperty copy(SinergiaProperty source) {
        SinergiaProperty property = column(source.getPropertyName());
        property.setId(source.getId());
        property.setType(source.getType());
        property.setTableColumn(source.isTableColumn());
        return property;
    }

    private static String errorCode(Runnable action) {
        try {
            action.run();
        } catch (BusinessRuleViolationException ex) {
            return ex.getErrorCode();
        }
        throw new AssertionError("BusinessRuleViolationException attesa");
    }

    @Nested
    class Rules {

        @Test
        void acceptsOnlyFirstLevelSingleValuedScalarColumns() {
            for (SinergiaProperty.ZoonPropertyType type : List.of(SinergiaProperty.ZoonPropertyType.STRING,
                    SinergiaProperty.ZoonPropertyType.LONG, SinergiaProperty.ZoonPropertyType.DOUBLE,
                    SinergiaProperty.ZoonPropertyType.BOOLEAN, SinergiaProperty.ZoonPropertyType.DATE)) {
                SinergiaProperty property = column("field");
                property.setType(type);
                assertThat(EntityOpenProperty.isEligible(property)).as(type.name()).isTrue();
            }

            SinergiaProperty notColumn = column("field");
            notColumn.setTableColumn(false);
            SinergiaProperty multiple = column("field");
            multiple.setMultiple(true);
            SinergiaProperty multipleLookup = column("field");
            multipleLookup.setMultipleLookup(true);
            SinergiaProperty lookup = column("field");
            lookup.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
            SinergiaProperty nested = column("field");
            nested.setStructuredId(new ObjectId());
            SinergiaProperty system = column("creationDate");
            SinergiaProperty untyped = column("field");
            untyped.setType(null);

            for (SinergiaProperty property : List.of(notColumn, multiple, multipleLookup, lookup, nested, system, untyped)) {
                assertThat(EntityOpenProperty.isEligible(property)).isFalse();
            }
        }

        @Test
        void validatesTheChoiceAgainstThePropertiesToPersist() {
            SinergiaProperty subject = column("subject");
            SinergiaProperty hidden = column("hidden");
            hidden.setTableColumn(false);
            SinergiaProperty nested = column("rowNote");
            nested.setStructuredId(new ObjectId());
            List<SinergiaProperty> properties = List.of(subject, hidden, nested);

            EntityOpenProperty.validate(null, properties, "Documento");
            EntityOpenProperty.validate("subject", properties, "Documento");
            assertThat(errorCode(() -> EntityOpenProperty.validate("missing", properties, "Documento")))
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_FOUND_ERROR_CODE);
            assertThat(errorCode(() -> EntityOpenProperty.validate("rowNote", properties, "Documento")))
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_FOUND_ERROR_CODE);
            assertThat(errorCode(() -> EntityOpenProperty.validate("hidden", properties, "Documento")))
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_ELIGIBLE_ERROR_CODE);
            assertThat(errorCode(() -> EntityOpenProperty.validate("subject", null, "Documento")))
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_FOUND_ERROR_CODE);
        }
    }

    @Nested
    @SuppressWarnings("unchecked")
    class EntityWrites {

        private final ObjectId entityId = new ObjectId();
        private final MongoDbOutputPort<SinergiaEntityDocument> mongo = mock(MongoDbOutputPort.class);
        private final EventHandler events = mock(EventHandler.class);
        private final SinergiaEntityHierarchyListUseCase hierarchy = mock(SinergiaEntityHierarchyListUseCase.class);
        private final SinergiaEntityDocumentMapper mapper = mock(SinergiaEntityDocumentMapper.class);
        private final Property2EntityUseCase property2Entity = mock(Property2EntityUseCase.class);
        private final SinergiaEntityService service = new SinergiaEntityService(events, mongo, hierarchy,
                null, property2Entity, null, null, null, null, null, null, null, null);

        EntityWrites() {
            ReflectionTestUtils.setField(service, "sinergiaEntityDocumentMapper", mapper);
            SinergiaEntityDocument persisted = new SinergiaEntityDocument();
            persisted.setId(entityId);
            when(mongo.findById(any(), anyString(), anyString(), any())).thenReturn(Optional.of(persisted));
            when(mongo.findDocumentByFieldEqualsTo(anyString(), any(), anyString(), anyString(), any()))
                    .thenReturn(Optional.empty());
            when(property2Entity.findByPropertyId(any(), anyString())).thenAnswer(invocation ->
                    new Property2Entity(new ObjectId(), invocation.getArgument(0), new ArrayList<>(List.of(entityId))));
            SinergiaEntity persistedDomain = entity("subject", "hidden");
            when(mapper.outputObj2DomainObj(any())).thenReturn(persistedDomain);
        }

        private SinergiaEntity entity(String... names) {
            SinergiaEntity entity = new SinergiaEntity();
            entity.setId(entityId);
            entity.setEntityName("Documento");
            entity.setLabelSingle(new Multilingual("Documento", "Document"));
            entity.setLabelMulti(new Multilingual("Documenti", "Documents"));
            entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
            entity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
            ArrayList<SinergiaProperty> properties = new ArrayList<>();
            for (String name : names) {
                SinergiaProperty property = column(name);
                property.setTableColumn(!name.equals("hidden"));
                properties.add(property);
            }
            entity.setProperties(properties);
            return entity;
        }

        @Test
        void inPlaceUpdateRejectsUnknownOrIneligibleChoiceWithoutWriting() {
            SinergiaEntity unknown = entity("subject");
            unknown.setOpenPropertyName("missing");
            assertThat(errorCode(() -> service.simpleUpdate(unknown, TENANT, USER)))
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_FOUND_ERROR_CODE);

            SinergiaEntity ineligible = entity("subject", "hidden");
            ineligible.setOpenPropertyName("hidden");
            assertThat(errorCode(() -> service.update(ineligible, TENANT, USER)))
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_ELIGIBLE_ERROR_CODE);

            verify(mongo, never()).save(any(), anyString(), anyString());
            verify(mongo, never()).update(any(), anyString(), anyString());
            verifyNoInteractions(events);
        }

        @Test
        void versionedUpdateRejectsInvalidChoiceBeforeClosingTheCurrentVersion() {
            SinergiaEntity published = entity("subject");
            published.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
            published.setOpenPropertyName("missing");

            assertThat(errorCode(() -> service.update(published, TENANT, USER)))
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_FOUND_ERROR_CODE);
            verify(mongo, never()).save(any(), anyString(), anyString());
            verify(mongo, never()).update(any(), anyString(), anyString());
            verifyNoInteractions(events, hierarchy);
        }

        @Test
        void inPlaceUpdateAcceptsAnEligibleChoice() {
            SinergiaEntityDocument saved = new SinergiaEntityDocument();
            saved.setId(entityId);
            when(mapper.domainObj2OutputObject(any())).thenReturn(saved);
            when(mongo.save(any(), anyString(), anyString())).thenReturn(saved);
            SinergiaEntity valid = entity("subject");
            valid.setOpenPropertyName("subject");

            service.simpleUpdate(valid, TENANT, USER);

            verify(mongo).save(any(), anyString(), anyString());
        }

        @Test
        void creationWithBaseValidatesAgainstInheritedPropertiesBeforeWriting() {
            ObjectId baseId = new ObjectId();
            SinergiaEntity derived = entity();
            derived.setId(null);
            derived.setParentId(baseId);
            derived.setOpenPropertyName("hidden");

            assertThat(errorCode(() -> service.create(derived, TENANT, USER)))
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_ELIGIBLE_ERROR_CODE);
            verifyNoInteractions(hierarchy, events);
            verify(mongo, never()).save(any(), anyString(), anyString());

            SinergiaEntity standalone = entity("title");
            standalone.setId(null);
            standalone.setOpenPropertyName("subject");
            assertThat(errorCode(() -> service.create(standalone, TENANT, USER)))
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_NOT_FOUND_ERROR_CODE);
            verifyNoInteractions(hierarchy, events);
        }
    }

    @Nested
    class PropertyChanges {

        private final ObjectId entityId = new ObjectId();
        private final ObjectId childId = new ObjectId();
        private final SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        private final SinergiaEntityHierarchyListUseCase hierarchy = mock(SinergiaEntityHierarchyListUseCase.class);
        private final Property2EntityUseCase property2Entity = mock(Property2EntityUseCase.class);
        private final Component2PermissionUseCase component2Permission = mock(Component2PermissionUseCase.class);
        private final Component2LayoutUseCase component2Layout = mock(Component2LayoutUseCase.class);
        private final Permission2EntityUseCase permission2Entity = mock(Permission2EntityUseCase.class);
        private final Property2StructuredUseCase property2Structured = mock(Property2StructuredUseCase.class);
        private final EventHandler events = mock(EventHandler.class);
        private final SinergiaPropertyService service = new SinergiaPropertyService(entities, hierarchy,
                property2Entity, component2Permission, component2Layout, permission2Entity, property2Structured,
                mock(Permission2JobUseCase.class), mock(Layout2EntityUseCase.class),
                mock(SinergiaPermissionUseCase.class), mock(SinergiaStructuredPropertyUseCase.class), events);

        private final SinergiaProperty subject = column("subject");
        private final SinergiaEntity parent = owner(entityId, "Documento");
        private final SinergiaEntity child = owner(childId, "Contratto");

        PropertyChanges() {
            when(entities.findById(eq(entityId), anyString())).thenReturn(parent);
            when(entities.findById(eq(childId), anyString())).thenReturn(child);
            when(property2Entity.findByPropertyId(eq(subject.getId()), anyString()))
                    .thenReturn(new Property2Entity(new ObjectId(), subject.getId(), new ArrayList<>(List.of(entityId, childId))));
            when(hierarchy.findByEntityId(eq(entityId), anyString()))
                    .thenReturn(new SinergiaEntityHierarchyList(new ObjectId(), entityId, new ArrayList<>(List.of(childId))));
        }

        private SinergiaEntity owner(ObjectId id, String name) {
            SinergiaEntity entity = new SinergiaEntity();
            entity.setId(id);
            entity.setEntityName(name);
            entity.setProperties(new ArrayList<>(List.of(copy(subject))));
            entity.setPermissions(new ArrayList<>());
            return entity;
        }

        private void assertNoWrites() {
            verify(entities, never()).update(any(), anyString(), anyString());
            verify(entities, never()).simpleUpdate(any(), anyString(), anyString());
            verify(property2Entity, never()).save(any(), anyString(), anyString());
            verify(property2Entity, never()).deleteById(any(), anyString(), anyString());
            verify(property2Entity, never()).removeEntityFromProperty(any(), any(), anyString(), anyString());
            verify(component2Permission, never()).save(any(), anyString(), anyString());
            verify(component2Layout, never()).save(any(), anyString(), anyString());
            verify(property2Structured, never()).save(any(), anyString(), anyString());
            verifyNoInteractions(events);
        }

        @Test
        void makingTheSelectedFieldIneligibleIsRejectedBeforeAnyWrite() {
            parent.setOpenPropertyName("subject");
            SinergiaProperty change = copy(subject);
            change.setTableColumn(false);

            assertThatThrownBy(() -> service.update(change, entityId, TENANT, USER))
                    .isInstanceOf(BusinessRuleViolationException.class)
                    .hasMessageContaining("Documento")
                    .extracting(ex -> ((BusinessRuleViolationException) ex).getErrorCode())
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_IN_USE_ERROR_CODE);
            assertNoWrites();
        }

        @Test
        void aDerivedEntityChoiceAlsoBlocksTheChange() {
            child.setOpenPropertyName("subject");
            SinergiaProperty change = copy(subject);
            change.setTableColumn(false);

            assertThatThrownBy(() -> service.update(change, entityId, TENANT, USER))
                    .hasMessageContaining("Contratto");
            assertNoWrites();
        }

        @Test
        void deletingTheSelectedFieldIsRejectedBeforeAnyWrite() {
            child.setOpenPropertyName("subject");

            assertThat(errorCode(() -> service.deleteById(subject.getId(), entityId, TENANT, USER)))
                    .isEqualTo(BUSINESS_RULE_VIOLATION_OPEN_PROPERTY_IN_USE_ERROR_CODE);
            assertNoWrites();
            verifyNoInteractions(component2Permission);
        }

        @Test
        void renamingTheSelectedFieldCarriesTheChoiceInTheSameEntityVersion() {
            parent.setOpenPropertyName("subject");
            child.setOpenPropertyName("subject");
            when(hierarchy.findByEntityId(eq(entityId), anyString()))
                    .thenReturn(new SinergiaEntityHierarchyList(new ObjectId(), entityId, new ArrayList<>()));
            when(property2Structured.findByPropertyId(any(), anyString()))
                    .thenReturn(new Property2Structured(new ObjectId(), subject.getId(), new ArrayList<>()));
            when(component2Permission.findByComponentId(any(), anyString()))
                    .thenReturn(new Component2Permission(new ObjectId(), subject.getId(), new ArrayList<>()));
            when(component2Layout.findByComponentId(any(), anyString()))
                    .thenReturn(new Component2Layout(new ObjectId(), subject.getId(), new ArrayList<>()));
            List<String> choicesAtUpdate = new ArrayList<>();
            when(entities.update(any(), anyString(), anyString())).thenAnswer(invocation -> {
                SinergiaEntity updated = invocation.getArgument(0);
                choicesAtUpdate.add(updated.getOpenPropertyName());
                return updated;
            });
            SinergiaProperty renamed = copy(subject);
            renamed.setPropertyName("oggetto");

            service.update(renamed, entityId, TENANT, USER);

            assertThat(choicesAtUpdate).containsExactly("oggetto");
            assertThat(parent.getOpenPropertyName()).isEqualTo("oggetto");
            // Un'entità fuori dalla gerarchia aggiornata conserva la propria scelta.
            assertThat(child.getOpenPropertyName()).isEqualTo("subject");
        }

        @Test
        void renamingAFieldCarriesItsPositionInTheColumnOrder() {
            parent.setTableColumnOrder(new ArrayList<>(List.of("date", "subject", "code")));
            when(hierarchy.findByEntityId(eq(entityId), anyString()))
                    .thenReturn(new SinergiaEntityHierarchyList(new ObjectId(), entityId, new ArrayList<>()));
            when(property2Structured.findByPropertyId(any(), anyString()))
                    .thenReturn(new Property2Structured(new ObjectId(), subject.getId(), new ArrayList<>()));
            when(component2Permission.findByComponentId(any(), anyString()))
                    .thenReturn(new Component2Permission(new ObjectId(), subject.getId(), new ArrayList<>()));
            when(component2Layout.findByComponentId(any(), anyString()))
                    .thenReturn(new Component2Layout(new ObjectId(), subject.getId(), new ArrayList<>()));
            List<List<String>> ordersAtUpdate = new ArrayList<>();
            when(entities.update(any(), anyString(), anyString())).thenAnswer(invocation -> {
                SinergiaEntity updated = invocation.getArgument(0);
                ordersAtUpdate.add(updated.getTableColumnOrder());
                return updated;
            });
            SinergiaProperty renamed = copy(subject);
            renamed.setPropertyName("oggetto");

            service.update(renamed, entityId, TENANT, USER);

            assertThat(ordersAtUpdate).containsExactly(List.of("date", "oggetto", "code"));
        }

        @Test
        void unselectedFieldsCanStillBecomeIneligible() {
            parent.setOpenPropertyName("other");
            parent.getProperties().add(column("other"));
            when(property2Structured.findByPropertyId(any(), anyString()))
                    .thenReturn(new Property2Structured(new ObjectId(), subject.getId(), new ArrayList<>()));
            when(component2Permission.findByComponentId(any(), anyString()))
                    .thenReturn(new Component2Permission(new ObjectId(), subject.getId(), new ArrayList<>()));
            when(component2Layout.findByComponentId(any(), anyString()))
                    .thenReturn(new Component2Layout(new ObjectId(), subject.getId(), new ArrayList<>()));
            when(entities.update(any(), anyString(), anyString())).thenAnswer(invocation -> invocation.getArgument(0));
            SinergiaProperty change = copy(subject);
            change.setTableColumn(false);

            service.update(change, entityId, TENANT, USER);

            verify(entities, times(2)).update(any(), anyString(), anyString());
            assertThat(parent.getOpenPropertyName()).isEqualTo("other");
        }
    }
}
