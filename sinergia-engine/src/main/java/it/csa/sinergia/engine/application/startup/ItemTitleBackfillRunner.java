package it.csa.sinergia.engine.application.startup;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.domain.utils.ItemTitleResolver;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.DATA;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_TITLE;

/**
 * Valorizza {@code data.title} sugli item già salvati prima che il titolo venisse persistito.
 *
 * <p>Senza questo passaggio ordinamento e ricerca per titolo funzionerebbero solo sugli item
 * riscritti dopo l'aggiornamento: tutti gli altri resterebbero con il campo vuoto e quindi fuori
 * dai risultati filtrati per titolo.</p>
 *
 * <p>Il titolo viene ricavato dalle proprietà dell'entità. L'eventuale regola del titolo NON viene
 * eseguita qui: girerebbe fuori dal contesto di una richiesta, senza utente né workflow, e una
 * regola che si aspetta quei dati produrrebbe titoli diversi da quelli che l'utente otterrà al
 * primo salvataggio. Gli item di quelle entità prendono il titolo dalle proprietà finché non
 * vengono risalvati.</p>
 *
 * <p>Gira in un thread separato per non ritardare l'avvio del servizio. Ai riavvii successivi non
 * trova più nulla da aggiornare, quindi il costo è una query vuota per entità.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ItemTitleBackfillRunner {

    /**
     * Quanti item senza titolo caricare per volta: serve a non caricare in memoria un'intera
     * collection all'avvio.
     */
    private static final int BATCH_SIZE = 1_000;

    private static final int MAX_RETRY = 10;
    private static final long RETRY_DELAY_MS = 6_000L;

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;

    @Value("${KEYCLOAK_REALM:master}")
    private String tenantId;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        Thread backfillThread = new Thread(this::backfillAllEntities, "item-title-backfill");
        backfillThread.setDaemon(true);
        backfillThread.start();
    }

    private void backfillAllEntities() {
        List<SinergiaEntity> entities = loadEntitiesWithRetry();
        if (entities.isEmpty()) {
            return;
        }

        int totalUpdated = 0;
        for (SinergiaEntity entity : entities) {
            try {
                totalUpdated += backfillEntity(entity);
            } catch (Exception e) {
                log.warn("ItemTitleBackfillRunner: backfill fallito per '{}': {}", entity.getEntityName(), e.getMessage());
            }
        }
        if (totalUpdated > 0) {
            log.info("ItemTitleBackfillRunner: titolo valorizzato su {} item già esistenti (tenant={}).", totalUpdated, tenantId);
        }
    }

    private int backfillEntity(SinergiaEntity entity) {
        if (entity == null || entity.getEntityName() == null || entity.getEntityName().isBlank()) {
            return 0;
        }
        String collectionName = entity.getEntityName() + INSTANCES;
        int updated = 0;
        // Gli item aggiornati escono dal filtro, quelli senza titolo ricavabile ci restano:
        // la scansione deve saltarli, altrimenti si fermerebbe al primo blocco non bonificabile
        // e non arriverebbe mai agli item successivi.
        int skipped = 0;
        while (true) {
            List<ItemDocument> page = findItemsWithoutTitle(collectionName, skipped / BATCH_SIZE);
            int offsetInPage = skipped % BATCH_SIZE;
            if (page.size() <= offsetInPage) {
                break;
            }
            for (ItemDocument document : page.subList(offsetInPage, page.size())) {
                String title = ItemTitleResolver.resolveFromProperties(document.getData(), entity);
                if (title == null) {
                    // nessuna proprietà da cui ricavarlo: l'item resta senza titolo e verrà
                    // ripreso al primo salvataggio, quando la regola dell'entità può intervenire
                    skipped++;
                    continue;
                }
                document.getData().put(PROPERTY_TITLE, title);
                mongoDbOutputPort.save(document, tenantId, collectionName);
                updated++;
            }
            if (page.size() < BATCH_SIZE) {
                // pagina non piena: oltre non c'è altro da esaminare
                break;
            }
        }

        if (updated > 0) {
            log.info("ItemTitleBackfillRunner: '{}' → titolo valorizzato su {} item.", entity.getEntityName(), updated);
        }
        return updated;
    }

    private List<ItemDocument> findItemsWithoutTitle(String collectionName, int pageNumber) {
        SearchCriteria searchCriteria = new SearchCriteria();
        // EQ null intercetta sia il campo assente sia quello valorizzato a null
        searchCriteria.setFilters(new ArrayList<>(List.of(
                new SearchFilter(DATA + PROPERTY_TITLE, SearchOperationType.EQ, SearchLogicalCondition.AND, null))));
        searchCriteria.setPageNumber(pageNumber);
        searchCriteria.setPageSize(BATCH_SIZE);
        SearchResults<ItemDocument> results = mongoDbOutputPort.search(searchCriteria, tenantId, collectionName, ItemDocument.class);
        return results == null || results.getItems() == null ? List.of() : results.getItems();
    }

    /**
     * Carica le entità con retry: all'avvio MongoDB può non essere ancora raggiungibile e
     * rinunciare al primo errore lascerebbe gli item senza titolo fino al riavvio successivo.
     */
    private List<SinergiaEntity> loadEntitiesWithRetry() {
        for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
            try {
                List<SinergiaEntity> entities = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
                return entities != null ? entities : List.of();
            } catch (Exception e) {
                log.warn("ItemTitleBackfillRunner: tentativo {}/{} di caricare le entità fallito ({}). Attendo {}ms...",
                        attempt, MAX_RETRY, e.getMessage(), RETRY_DELAY_MS);
                if (attempt < MAX_RETRY) {
                    sleep(RETRY_DELAY_MS);
                }
            }
        }
        log.error("ItemTitleBackfillRunner: impossibile caricare le entità dopo {} tentativi (tenant={}). Backfill annullato.",
                MAX_RETRY, tenantId);
        return List.of();
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
