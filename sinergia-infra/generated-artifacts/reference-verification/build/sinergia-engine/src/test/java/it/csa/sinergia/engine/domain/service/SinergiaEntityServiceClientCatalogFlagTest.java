package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.Property2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.Property2Entity;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.FoldersColumnConfig;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Aggiornamento di un'entità quando la richiesta non contiene il flag di catalogo.
 *
 * <p>Il campo è nullable proprio per distinguere "non inviato" da "false": un chiamante che non
 * conosce il campo (script di seed, client non aggiornato, integrazione esterna) non deve
 * riportare nel catalogo un'entità che l'amministratore aveva nascosto. Il default "visibile"
 * vale solo per chi il valore non ce l'ha mai avuto, non per chi lo omette in aggiornamento.</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SinergiaEntityServiceClientCatalogFlagTest {

    private static final String TENANT_ID = "tenant";
    private static final String CURRENT_USER = "admin";
    private static final ObjectId ENTITY_ID = new ObjectId("000000000000000000000001");

    @Mock
    private EventHandler eventOutputPort;
    @Mock
    private MongoDbOutputPort<SinergiaEntityDocument> mongoDbOutputPort;
    @Mock
    private SinergiaEntityDocumentMapper sinergiaEntityDocumentMapper;

    @Mock
    private Property2EntityUseCase property2EntityUseCase;

    private SinergiaEntityService sinergiaEntityService;

    @BeforeEach
    void setUp() {
        sinergiaEntityService = new SinergiaEntityService(
                eventOutputPort,
                mongoDbOutputPort,
                null,
                null,
                property2EntityUseCase,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null);
        ReflectionTestUtils.setField(sinergiaEntityService, "sinergiaEntityDocumentMapper", sinergiaEntityDocumentMapper);

        SinergiaEntityDocument persisted = new SinergiaEntityDocument();
        persisted.setId(ENTITY_ID);
        // L'amministratore aveva escluso l'entità dal catalogo: il valore è già su Mongo.
        persisted.setShowInClientCatalog(false);
        persisted.setOpenPropertyName("subject");
        persisted.setFoldersColumnConfig(new FoldersColumnConfig(true, false));

        // Le proprietà dell'entità sono già legate alla versione aggiornata in place.
        when(property2EntityUseCase.findByPropertyId(any(), anyString())).thenAnswer(invocation ->
                new Property2Entity(new ObjectId(), invocation.getArgument(0), new ArrayList<>(List.of(ENTITY_ID))));
        when(mongoDbOutputPort.findById(any(), anyString(), anyString(), any()))
                .thenReturn(Optional.of(persisted));
        when(sinergiaEntityDocumentMapper.domainObj2OutputObject(any())).thenReturn(persisted);
        when(sinergiaEntityDocumentMapper.outputObj2DomainObj(any())).thenReturn(new SinergiaEntity());
        when(mongoDbOutputPort.save(any(), anyString(), anyString())).thenReturn(persisted);
    }

    /** Entità in arrivo dalla richiesta: le collezioni restano nulle, non ci sono associazioni da riallineare. */
    private SinergiaEntity incomingDraft() {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setId(ENTITY_ID);
        sinergiaEntity.setEntityName("Fascicolo");
        sinergiaEntity.setLabelSingle(new Multilingual("Fascicolo", "Fascicolo"));
        sinergiaEntity.setLabelMulti(new Multilingual("Fascicoli", "Fascicoli"));
        sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        // La scelta per Apri è validata: i campi indicati devono esistere ed essere idonei.
        sinergiaEntity.setProperties(new ArrayList<>(List.of(column("subject"), column("title"))));
        return sinergiaEntity;
    }

    static SinergiaProperty column(String name) {
        SinergiaProperty property = new SinergiaProperty();
        property.setId(new ObjectId());
        property.setPropertyName(name);
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setTableColumn(true);
        return property;
    }

    @Test
    @DisplayName("Aggiornamento senza il flag: resta il valore già salvato, l'entità non torna nel catalogo")
    void updateWithoutFlagKeepsPersistedValue() {
        SinergiaEntity incoming = incomingDraft();
        assertThat(incoming.getShowInClientCatalog()).isNull();

        sinergiaEntityService.update(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getShowInClientCatalog()).isFalse();
    }

    @Test
    @DisplayName("Anche chiamando direttamente l'aggiornamento in place il valore salvato non viene perso")
    void simpleUpdateWithoutFlagKeepsPersistedValue() {
        SinergiaEntity incoming = incomingDraft();

        sinergiaEntityService.simpleUpdate(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getShowInClientCatalog()).isFalse();
    }

    @Test
    @DisplayName("Un valore esplicito nella richiesta vince sempre su quello salvato")
    void explicitValueOverridesPersistedValue() {
        SinergiaEntity incoming = incomingDraft();
        incoming.setShowInClientCatalog(true);

        sinergiaEntityService.update(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getShowInClientCatalog()).isTrue();
    }

    @Test
    void updateWithoutOpenPropertyPreservesPersistedChoice() {
        SinergiaEntity incoming = incomingDraft();
        // Anche un chiamante che invia entrambi i flag deve conservare la scelta.
        incoming.setShowInClientCatalog(true);
        incoming.setShowAuditColumns(false);

        sinergiaEntityService.update(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getOpenPropertyName()).isEqualTo("subject");
    }

    @Test
    void simpleUpdateWithoutOpenPropertyPreservesPersistedChoice() {
        SinergiaEntity incoming = incomingDraft();

        sinergiaEntityService.simpleUpdate(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getOpenPropertyName()).isEqualTo("subject");
    }

    @Test
    void explicitOpenPropertyReplacesPersistedChoice() {
        SinergiaEntity incoming = incomingDraft();
        incoming.setOpenPropertyName("title");

        sinergiaEntityService.update(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getOpenPropertyName()).isEqualTo("title");
    }

    @Test
    void emptyOpenPropertyClearsPersistedChoice() {
        SinergiaEntity incoming = incomingDraft();
        incoming.setOpenPropertyName("");

        sinergiaEntityService.update(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getOpenPropertyName()).isNull();
    }

    @Test
    void simpleUpdateCanExplicitlyClearOpenProperty() {
        SinergiaEntity incoming = incomingDraft();
        incoming.setOpenPropertyName("");

        sinergiaEntityService.simpleUpdate(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getOpenPropertyName()).isNull();
    }

    @Test
    void createNullKeepsExistingArgumentValidation() {
        assertThrows(IllegalArgumentException.class,
                () -> sinergiaEntityService.create(null, TENANT_ID, CURRENT_USER));
    }

    @Test
    void omittedFoldersConfigIsPreservedEvenWhenAllPreviousOptionsAreExplicit() {
        SinergiaEntity incoming = incomingDraft();
        incoming.setShowInClientCatalog(true);
        incoming.setShowAuditColumns(false);
        incoming.setOpenPropertyName("subject");
        sinergiaEntityService.update(incoming, TENANT_ID, CURRENT_USER);
        assertThat(incoming.getFoldersColumnConfig()).isEqualTo(new FoldersColumnConfig(true, false));
    }

    @Test
    void simpleUpdatePreservesOmittedFoldersConfiguration() {
        SinergiaEntity incoming = incomingDraft();
        sinergiaEntityService.simpleUpdate(incoming, TENANT_ID, CURRENT_USER);
        assertThat(incoming.getFoldersColumnConfig()).isEqualTo(new FoldersColumnConfig(true, false));
    }

    @Test
    void foldersCanBeExplicitlyHiddenAndMadeHideable() {
        SinergiaEntity incoming = incomingDraft();
        incoming.setFoldersColumnConfig(new FoldersColumnConfig(false, true));
        sinergiaEntityService.update(incoming, TENANT_ID, CURRENT_USER);
        assertThat(incoming.getFoldersColumnConfig()).isEqualTo(new FoldersColumnConfig(false, true));
    }

    @Test
    void partialFoldersUpdateKeepsTheOtherStoredOption() {
        SinergiaEntity incoming = incomingDraft();
        incoming.setFoldersColumnConfig(new FoldersColumnConfig(null, true));
        sinergiaEntityService.simpleUpdate(incoming, TENANT_ID, CURRENT_USER);
        assertThat(incoming.getFoldersColumnConfig()).isEqualTo(new FoldersColumnConfig(true, true));
    }

    @Test
    void invalidFoldersConfigurationCannotCauseDatabaseWrites() {
        SinergiaEntity incoming = incomingDraft();
        incoming.setFoldersColumnConfig(new FoldersColumnConfig(false, false));
        assertThrows(BusinessRuleViolationException.class,
                () -> sinergiaEntityService.update(incoming, TENANT_ID, CURRENT_USER));
        verify(mongoDbOutputPort, never()).save(any(), anyString(), anyString());
        verify(mongoDbOutputPort, never()).update(any(), anyString(), anyString());
    }

    @Test
    void legacyDocumentGetsDefaultConfigurationOnUpdate() {
        SinergiaEntityDocument legacy = new SinergiaEntityDocument();
        legacy.setId(ENTITY_ID);
        when(mongoDbOutputPort.findById(any(), anyString(), anyString(), any())).thenReturn(Optional.of(legacy));
        SinergiaEntity incoming = incomingDraft();
        incoming.setOpenPropertyName("");
        sinergiaEntityService.simpleUpdate(incoming, TENANT_ID, CURRENT_USER);
        assertThat(incoming.getFoldersColumnConfig()).isEqualTo(new FoldersColumnConfig(false, true));
    }

    @Test
    void newVersionRetainsResolvedMetadataWithoutChangingPreviousVersion() {
        SinergiaEntityDocument previous = new SinergiaEntityDocument();
        previous.setId(ENTITY_ID);
        previous.setVersion(4);
        previous.setFoldersColumnConfig(new FoldersColumnConfig(true, false));
        when(mongoDbOutputPort.findById(any(), anyString(), anyString(), any())).thenReturn(Optional.of(previous));
        when(sinergiaEntityDocumentMapper.domainObj2OutputObject(any())).thenAnswer(call -> {
            SinergiaEntity value = call.getArgument(0);
            SinergiaEntityDocument mapped = new SinergiaEntityDocument();
            mapped.setFoldersColumnConfig(value.getFoldersColumnConfig());
            return mapped;
        });
        SinergiaEntity incoming = incomingDraft();
        ReflectionTestUtils.invokeMethod(sinergiaEntityService, "preservePersistedClientCatalogFlag", incoming, TENANT_ID);
        SinergiaEntityDocument next = ReflectionTestUtils.invokeMethod(sinergiaEntityService,
                "prepareNewVersionDocument", incoming, TENANT_ID, CURRENT_USER);
        assertThat(next.getId()).isNotEqualTo(ENTITY_ID);
        assertThat(next.getVersion()).isEqualTo(5);
        assertThat(next.getFoldersColumnConfig()).isEqualTo(previous.getFoldersColumnConfig());
        assertThat(previous.getId()).isEqualTo(ENTITY_ID);
        assertThat(previous.getVersion()).isEqualTo(4);
    }
}
