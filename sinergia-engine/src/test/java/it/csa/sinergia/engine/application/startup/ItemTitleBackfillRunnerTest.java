package it.csa.sinergia.engine.application.startup;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Verifica la bonifica del titolo sugli item già esistenti, in particolare che la scansione
 * superi gli item il cui titolo non è ricavabile invece di fermarsi al primo blocco.
 */
class ItemTitleBackfillRunnerTest {

    private static final String TENANT_ID = "master";
    private static final String COLLECTION_NAME = "DocumentoInstances";
    private static final int BATCH_SIZE = 1_000;

    private SinergiaEntityUseCase sinergiaEntityUseCase;
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private ItemTitleBackfillRunner runner;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        sinergiaEntityUseCase = mock(SinergiaEntityUseCase.class);
        mongoDbOutputPort = mock(MongoDbOutputPort.class);
        runner = new ItemTitleBackfillRunner(sinergiaEntityUseCase, mongoDbOutputPort);
        ReflectionTestUtils.setField(runner, "tenantId", TENANT_ID);
        when(sinergiaEntityUseCase.findAllSinergiaEntityModel(TENANT_ID)).thenReturn(new ArrayList<>(List.of(entity())));
    }

    private SinergiaEntity entity() {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setEntityName("Documento");
        sinergiaEntity.setTenantId(TENANT_ID);
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName("titolo");
        property.setSearchable(true);
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        sinergiaEntity.setProperties(new ArrayList<>(List.of(property)));
        return sinergiaEntity;
    }

    private ItemDocument itemWithoutResolvableTitle() {
        ItemDocument document = new ItemDocument();
        document.getData().put("descrizione", "nessun titolo ricavabile");
        return document;
    }

    private ItemDocument itemWithTitolo(String titolo) {
        ItemDocument document = new ItemDocument();
        document.getData().put("titolo", titolo);
        return document;
    }

    private SearchResults<ItemDocument> page(List<ItemDocument> items) {
        SearchResults<ItemDocument> results = new SearchResults<>();
        results.setItems(items);
        return results;
    }

    @Test
    @DisplayName("Primo blocco senza titolo ricavabile: la scansione prosegue e bonifica gli item successivi")
    void should_scan_past_items_whose_title_cannot_be_resolved() {
        List<ItemDocument> firstPage = new ArrayList<>();
        for (int i = 0; i < BATCH_SIZE; i++) {
            firstPage.add(itemWithoutResolvableTitle());
        }
        List<ItemDocument> secondPage = List.of(itemWithTitolo("Contratto 2026"), itemWithTitolo("Fattura 2026"));

        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID), eq(COLLECTION_NAME), eq(ItemDocument.class)))
                .thenAnswer(invocation -> {
                    SearchCriteria criteria = invocation.getArgument(0);
                    return switch (criteria.getPageNumber()) {
                        case 0 -> page(firstPage);
                        case 1 -> page(secondPage);
                        default -> page(List.of());
                    };
                });

        runner.onApplicationReady();

        // il backfill gira in un thread daemon: si attende il completamento delle scritture
        ArgumentCaptor<ItemDocument> saved = ArgumentCaptor.forClass(ItemDocument.class);
        verify(mongoDbOutputPort, timeout(5_000).times(2)).save(saved.capture(), eq(TENANT_ID), eq(COLLECTION_NAME));
        assertThat(saved.getAllValues())
                .extracting(document -> document.getData().get("title"))
                .containsExactly("Contratto 2026", "Fattura 2026");
    }

    @Test
    @DisplayName("Nessun item da bonificare: nessuna scrittura")
    void should_not_write_anything_when_there_is_nothing_to_backfill() {
        when(mongoDbOutputPort.search(any(SearchCriteria.class), anyString(), anyString(), eq(ItemDocument.class)))
                .thenReturn(page(List.of()));

        runner.onApplicationReady();

        verify(mongoDbOutputPort, timeout(5_000))
                .search(any(SearchCriteria.class), eq(TENANT_ID), eq(COLLECTION_NAME), eq(ItemDocument.class));
        verify(mongoDbOutputPort, never()).save(any(), anyString(), anyString());
    }
}
