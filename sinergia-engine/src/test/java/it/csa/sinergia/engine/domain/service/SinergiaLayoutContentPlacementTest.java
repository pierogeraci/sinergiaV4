package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.Component2LayoutUseCase;
import it.csa.sinergia.engine.application.inputport.Layout2EntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityHierarchyListUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Component2Layout;
import it.csa.sinergia.engine.domain.model.Layout2Entity;
import it.csa.sinergia.engine.domain.model.SinergiaAccordion;
import it.csa.sinergia.engine.domain.model.SinergiaAccordionComponent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaEntityHierarchyList;
import it.csa.sinergia.engine.domain.model.SinergiaLayout;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Un contenuto collocato in una sezione non ha (ancora) la relazione componente→layout:
 * salvare o eliminare il layout non deve fallire dopo aver già versionato l'entità,
 * qualunque sia il dispositivo su cui il contenuto è collocato.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SinergiaLayoutContentPlacementTest {

    private static final String TENANT = "master";
    private static final String USER = "admin";
    private static final ObjectId ENTITY_ID = new ObjectId("000000000000000000000001");
    private static final ObjectId NEW_ENTITY_ID = new ObjectId("000000000000000000000002");
    private static final ObjectId LAYOUT_ID = new ObjectId("000000000000000000000003");
    private static final ObjectId CONTENT_ID = new ObjectId("000000000000000000000004");

    @Mock private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Mock private SinergiaEntityHierarchyListUseCase hierarchyUseCase;
    @Mock private Layout2EntityUseCase layout2EntityUseCase;
    @Mock private Component2LayoutUseCase component2LayoutUseCase;
    @Mock private EventHandler eventHandler;

    private SinergiaLayoutService service;
    private final Map<ObjectId, Component2Layout> relations = new HashMap<>();

    @BeforeEach
    void setUp() {
        service = new SinergiaLayoutService(sinergiaEntityUseCase, hierarchyUseCase, layout2EntityUseCase,
                component2LayoutUseCase, eventHandler);

        SinergiaEntityHierarchyList hierarchy = new SinergiaEntityHierarchyList();
        hierarchy.setEntityId(ENTITY_ID);
        hierarchy.setChildrenIds(new ArrayList<>());
        when(hierarchyUseCase.findByEntityId(any(), anyString())).thenReturn(hierarchy);

        Layout2Entity layout2Entity = new Layout2Entity(new ObjectId(), LAYOUT_ID, new ArrayList<>(List.of(ENTITY_ID)));
        when(layout2EntityUseCase.findByLayoutId(any(), anyString())).thenReturn(layout2Entity);

        SinergiaEntity updated = new SinergiaEntity();
        updated.setId(NEW_ENTITY_ID);
        when(sinergiaEntityUseCase.update(any(), anyString(), anyString())).thenReturn(updated);

        // Relazioni componente→layout in memoria: il contenuto parte senza.
        when(component2LayoutUseCase.findByComponentId(any(), anyString())).thenAnswer(inv -> {
            Component2Layout found = relations.get(inv.<ObjectId>getArgument(0));
            if (found == null) {
                throw new ResourceNotFoundBusinessException("missing", "RESOURCE_ZOON_PROPERTY2PERMISSION_NOT_FOUND");
            }
            return found;
        });
        when(component2LayoutUseCase.save(any(), anyString(), anyString())).thenAnswer(inv -> {
            Component2Layout saved = inv.getArgument(0);
            relations.put(saved.getComponentId(), saved);
            return saved;
        });
        when(component2LayoutUseCase.addLayoutToComponent(any(), any(), anyString(), anyString())).thenAnswer(inv -> {
            ObjectId relationId = inv.getArgument(0);
            relations.values().stream().filter(r -> r.getId().equals(relationId))
                    .forEach(r -> r.getChildrenIds().add(inv.getArgument(1)));
            return null;
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"mobile", "tablet", "laptop", "desktop"})
    void update_contentPlacedWithoutRelation_createsRelationInsteadOfFailing(String device) {
        givenEntityWithLayout(layoutWithContentOn(device));

        SinergiaLayout saved = service.update(layoutWithContentOn(device), ENTITY_ID, TENANT, USER, true);

        assertThat(saved.getEntityId()).isEqualTo(NEW_ENTITY_ID);
        assertThat(relations.get(CONTENT_ID)).isNotNull();
        assertThat(relations.get(CONTENT_ID).getChildrenIds()).containsExactly(saved.getId());
    }

    @Test
    void update_contentOnEveryDevice_createsASingleRelation() {
        SinergiaLayout everywhere = layoutWithContentOn("mobile", "tablet", "laptop", "desktop");
        givenEntityWithLayout(layoutWithContentOn("mobile", "tablet", "laptop", "desktop"));

        SinergiaLayout saved = service.update(everywhere, ENTITY_ID, TENANT, USER, true);

        ArgumentCaptor<Component2Layout> created = ArgumentCaptor.forClass(Component2Layout.class);
        verify(component2LayoutUseCase).save(created.capture(), eq(TENANT), eq(USER));
        assertThat(created.getValue().getComponentId()).isEqualTo(CONTENT_ID);
        assertThat(relations.get(CONTENT_ID).getChildrenIds()).containsExactly(saved.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"mobile", "tablet", "laptop", "desktop"})
    void delete_contentPlacedWithoutRelation_doesNotFail(String device) {
        givenEntityWithLayout(layoutWithContentOn(device));

        ObjectId newEntityId = service.deleteById(LAYOUT_ID, ENTITY_ID, TENANT, USER);

        assertThat(newEntityId).isEqualTo(NEW_ENTITY_ID);
        verify(component2LayoutUseCase, never()).removeLayoutFromComponent(any(), any(), anyString(), anyString());
    }

    private void givenEntityWithLayout(SinergiaLayout layout) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setId(ENTITY_ID);
        entity.setEntityName("project");
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        entity.setLayouts(new ArrayList<>(List.of(layout)));
        when(sinergiaEntityUseCase.findById(eq(ENTITY_ID), anyString())).thenReturn(entity);
    }

    private static SinergiaLayout layoutWithContentOn(String... devices) {
        SinergiaAccordion section = new SinergiaAccordion();
        section.setId(new ObjectId("000000000000000000000005"));
        section.setName("Avviso");
        section.setMobile(new ArrayList<>());
        section.setTablet(new ArrayList<>());
        section.setLaptop(new ArrayList<>());
        section.setDesktop(new ArrayList<>());
        for (String device : devices) {
            SinergiaAccordionComponent placed = new SinergiaAccordionComponent(new ObjectId(), CONTENT_ID, "notice",
                    0, 1, 12, true, false, false);
            switch (device) {
                case "mobile" -> section.getMobile().add(placed);
                case "tablet" -> section.getTablet().add(placed);
                case "laptop" -> section.getLaptop().add(placed);
                default -> section.getDesktop().add(placed);
            }
        }
        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(LAYOUT_ID);
        layout.setName("layoutProject");
        layout.setAccordions(new ArrayList<>(List.of(section)));
        return layout;
    }
}
