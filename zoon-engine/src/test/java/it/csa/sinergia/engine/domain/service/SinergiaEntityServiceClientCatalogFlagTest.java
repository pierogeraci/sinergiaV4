package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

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
    private SinergiaEntityDocumentMapper zoonEntityDocumentMapper;

    private SinergiaEntityService zoonEntityService;

    @BeforeEach
    void setUp() {
        zoonEntityService = new SinergiaEntityService(
                eventOutputPort,
                mongoDbOutputPort,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null);
        ReflectionTestUtils.setField(zoonEntityService, "zoonEntityDocumentMapper", zoonEntityDocumentMapper);

        SinergiaEntityDocument persisted = new SinergiaEntityDocument();
        persisted.setId(ENTITY_ID);
        // L'amministratore aveva escluso l'entità dal catalogo: il valore è già su Mongo.
        persisted.setShowInClientCatalog(false);

        when(mongoDbOutputPort.findById(any(), anyString(), anyString(), any()))
                .thenReturn(Optional.of(persisted));
        when(zoonEntityDocumentMapper.domainObj2OutputObject(any())).thenReturn(persisted);
        when(zoonEntityDocumentMapper.outputObj2DomainObj(any())).thenReturn(new SinergiaEntity());
        when(mongoDbOutputPort.save(any(), anyString(), anyString())).thenReturn(persisted);
    }

    /** Entità in arrivo dalla richiesta: le collezioni restano nulle, non ci sono associazioni da riallineare. */
    private SinergiaEntity incomingDraft() {
        SinergiaEntity zoonEntity = new SinergiaEntity();
        zoonEntity.setId(ENTITY_ID);
        zoonEntity.setEntityName("Fascicolo");
        zoonEntity.setLabelSingle(new Multilingual("Fascicolo", "Fascicolo"));
        zoonEntity.setLabelMulti(new Multilingual("Fascicoli", "Fascicoli"));
        zoonEntity.setTemplateHtml(SinergiaEntity.ZoonEntityTemplate.ENTITY);
        zoonEntity.setStatus(SinergiaEntity.ZoonEntityStatus.DRAFT);
        return zoonEntity;
    }

    @Test
    @DisplayName("Aggiornamento senza il flag: resta il valore già salvato, l'entità non torna nel catalogo")
    void updateWithoutFlagKeepsPersistedValue() {
        SinergiaEntity incoming = incomingDraft();
        assertThat(incoming.getShowInClientCatalog()).isNull();

        zoonEntityService.update(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getShowInClientCatalog()).isFalse();
    }

    @Test
    @DisplayName("Anche chiamando direttamente l'aggiornamento in place il valore salvato non viene perso")
    void simpleUpdateWithoutFlagKeepsPersistedValue() {
        SinergiaEntity incoming = incomingDraft();

        zoonEntityService.simpleUpdate(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getShowInClientCatalog()).isFalse();
    }

    @Test
    @DisplayName("Un valore esplicito nella richiesta vince sempre su quello salvato")
    void explicitValueOverridesPersistedValue() {
        SinergiaEntity incoming = incomingDraft();
        incoming.setShowInClientCatalog(true);

        zoonEntityService.update(incoming, TENANT_ID, CURRENT_USER);

        assertThat(incoming.getShowInClientCatalog()).isTrue();
    }
}
