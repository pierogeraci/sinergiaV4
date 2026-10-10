package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaEntityHierarchyList;
import it.csa.sinergia.engine.domain.model.SinergiaLayout;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Layout associato all'entità nei percorsi di creazione e di cambio del tipo base. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SinergiaEntityServiceDefaultLayoutTest {

    private static final String TENANT_ID = "tenant";
    private static final String USER = "admin";
    private static final ObjectId ENTITY_ID = new ObjectId("000000000000000000000001");
    private static final ObjectId OLD_BASE_ID = new ObjectId("000000000000000000000002");

    @Mock
    private EventHandler eventOutputPort;
    @Mock
    private MongoDbOutputPort<SinergiaEntityDocument> mongoDbOutputPort;
    @Mock
    private SinergiaEntityDocumentMapper documentMapper;
    @Mock
    private SinergiaEntityHierarchyListUseCase hierarchyUseCase;

    private SinergiaEntityService service;

    @BeforeEach
    void setUp() {
        service = new SinergiaEntityService(eventOutputPort, mongoDbOutputPort, hierarchyUseCase,
                mock(SinergiaApplicationRoleUseCase.class), mock(Property2EntityUseCase.class),
                mock(Job2EntityUseCase.class), mock(Action2EntityUseCase.class),
                mock(Permission2EntityUseCase.class), mock(Content2EntityUseCase.class),
                mock(Job2ApplicationRoleUseCase.class), mock(Workflow2EntityUseCase.class),
                mock(Policy2EntityUseCase.class), mock(Layout2EntityUseCase.class, RETURNS_DEEP_STUBS));
        ReflectionTestUtils.setField(service, "sinergiaEntityDocumentMapper", documentMapper);
    }

    private static SinergiaLayout layout() {
        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(new ObjectId());
        layout.setName("layout-" + layout.getId());
        layout.setAccordions(new ArrayList<>());
        return layout;
    }

    private static SinergiaEntity draft(SinergiaLayout... layouts) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setId(ENTITY_ID);
        entity.setEntityName("pratica");
        entity.setLabelSingle(new Multilingual("Pratica", "Case"));
        entity.setLabelMulti(new Multilingual("Pratiche", "Cases"));
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        entity.setLayouts(new ArrayList<>(List.of(layouts)));
        return entity;
    }

    @Test
    @DisplayName("Creazione: un layout associato che non appartiene all'entità viene rifiutato prima di scrivere")
    void createRejectsForeignDefaultLayout() {
        SinergiaEntity incoming = draft(layout());
        incoming.setDefaultLayoutId(new ObjectId());

        assertThatThrownBy(() -> service.create(incoming, TENANT_ID, USER))
                .isInstanceOf(BusinessRuleViolationException.class);
        verify(mongoDbOutputPort, never()).save(any(), anyString(), anyString());
    }

    @Test
    @DisplayName("Cambio del tipo base con «Nessuno»: la scelta resta vuota, non torna quella salvata")
    void baseChangeKeepsExplicitNone() {
        SinergiaLayout first = layout();
        SinergiaLayout second = layout();

        SinergiaEntity persisted = draft(first, second);
        persisted.setParentId(OLD_BASE_ID);
        persisted.setDefaultLayoutId(second.getId());
        SinergiaEntityDocument persistedDocument = new SinergiaEntityDocument();
        persistedDocument.setId(ENTITY_ID);
        persistedDocument.setDefaultLayoutId(second.getId());

        when(mongoDbOutputPort.findById(eq(ENTITY_ID), anyString(), anyString(), any()))
                .thenReturn(Optional.of(persistedDocument));
        when(documentMapper.outputObj2DomainObj(any())).thenReturn(persisted);
        when(documentMapper.domainObj2OutputObject(any())).thenReturn(persistedDocument);
        when(mongoDbOutputPort.save(any(), anyString(), anyString())).thenReturn(persistedDocument);
        SinergiaEntityHierarchyList hierarchy = new SinergiaEntityHierarchyList();
        hierarchy.setId(new ObjectId());
        hierarchy.setEntityId(ENTITY_ID);
        hierarchy.setChildrenIds(new ArrayList<>());
        when(hierarchyUseCase.findByEntityId(any(), anyString())).thenReturn(hierarchy);
        when(hierarchyUseCase.findByChildId(any(), anyString())).thenReturn(List.of());

        // L'utente rimuove il tipo base e sceglie «Nessuno – usa il primo disponibile».
        SinergiaEntity incoming = draft(first, second);
        incoming.setParentId(null);
        incoming.setDefaultLayoutId(null);

        service.simpleUpdate(incoming, TENANT_ID, USER);

        assertThat(incoming.getDefaultLayoutId()).isNull();
    }
}
