package it.csa.sinergia.engine.application.startup;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.FIELD_ZOON_PARENT_ID;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.FIELD_ZOON_ANCESTORS;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.FIELD_ZOON_LINKED_FOLDER_IDS;

/**
 * Crea, ad ogni riavvio, gli indici Mongo che rendono interrogabile la gerarchia a cartelle
 * ({@code sinergiaParentId} per i figli diretti, {@code sinergiaAncestors} per il sottoalbero,
 * {@code sinergiaLinkedFolderIds} per i collegamenti a cartelle aggiuntive) su ogni
 * collection {@code <entityName>Instances} delle entità applicative (esclude le entità di
 * sistema, come già fa la tendina "Tipo di contenuto" — vedi {@code SinergiaEntityService.getContents}).
 *
 * <p>Idempotente: {@code ensureAscendingIndex} non duplica un indice già esistente con la stessa
 * definizione, quindi può girare ad ogni avvio senza effetti collaterali. Gira in un thread
 * separato per non bloccare l'avvio del servizio, con retry per dare tempo a MongoDB/sinergia-entity
 * di essere disponibili, sullo stesso schema di {@link EntitySyncStartupRunner}.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ItemHierarchyIndexStartupRunner {

    private static final int MAX_RETRY = 10;
    private static final long RETRY_DELAY_MS = 6_000L;

    static final String ENTITY_MODEL_COLLECTION = "SinergiaEntityModel";
    static final String ENTITY_MODEL_INDEX_NAME = "latestVersion_endDate_idx";

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;

    @Value("${KEYCLOAK_REALM:master}")
    private String tenantId;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        Thread indexThread = new Thread(this::ensureIndexesOnAllEntities, "item-hierarchy-index-startup");
        indexThread.setDaemon(true);
        indexThread.start();
    }

    private void ensureIndexesOnAllEntities() {
        log.info("ItemHierarchyIndexStartupRunner: avvio creazione indici gerarchia a cartelle (tenant={}).", tenantId);

        ensureEntityModelIndex();

        List<SinergiaEntity> entities = loadEntitiesWithRetry();
        if (entities.isEmpty()) {
            log.info("ItemHierarchyIndexStartupRunner: nessuna entità trovata su MongoDB. Creazione indici non necessaria.");
            return;
        }

        int successCount = 0;
        int failCount = 0;
        for (SinergiaEntity entity : entities) {
            if (entity.isSystemEntity()) {
                continue;
            }
            String collectionName = entity.getEntityName() + INSTANCES;
            try {
                mongoDbOutputPort.ensureAscendingIndex(FIELD_ZOON_PARENT_ID, tenantId, collectionName);
                mongoDbOutputPort.ensureAscendingIndex(FIELD_ZOON_ANCESTORS, tenantId, collectionName);
                mongoDbOutputPort.ensureAscendingIndex(FIELD_ZOON_LINKED_FOLDER_IDS, tenantId, collectionName);
                successCount++;
            } catch (Exception e) {
                failCount++;
                log.warn("ItemHierarchyIndexStartupRunner: creazione indici fallita per '{}': {}.",
                        collectionName, e.getMessage());
            }
        }

        log.info("ItemHierarchyIndexStartupRunner: completato. Collection indicizzate={}, Fallimenti={}.",
                successCount, failCount);
    }

    /**
     * Indice sulle definizioni correnti delle entità: ogni navigazione le legge filtrando per
     * ultima versione e data di fine, e senza indice la collection (con tutte le versioni
     * storiche) viene scandita per intero a ogni chiamata.
     */
    private void ensureEntityModelIndex() {
        try {
            mongoDbOutputPort.ensureCompoundAscendingIndex(List.of("latestVersion", "endDate"),
                    ENTITY_MODEL_INDEX_NAME, tenantId, ENTITY_MODEL_COLLECTION);
        } catch (Exception e) {
            log.warn("ItemHierarchyIndexStartupRunner: creazione indice '{}' su '{}' fallita: {}.",
                    ENTITY_MODEL_INDEX_NAME, ENTITY_MODEL_COLLECTION, e.getMessage());
        }
    }

    private List<SinergiaEntity> loadEntitiesWithRetry() {
        for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
            try {
                List<SinergiaEntity> entities = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
                log.info("ItemHierarchyIndexStartupRunner: caricamento entità riuscito al tentativo {}.", attempt);
                return entities != null ? entities : new ArrayList<>();
            } catch (Exception e) {
                log.warn("ItemHierarchyIndexStartupRunner: tentativo {}/{} fallito ({}). Attendo {}ms...",
                        attempt, MAX_RETRY, e.getMessage(), RETRY_DELAY_MS);
                if (attempt < MAX_RETRY) {
                    sleep(RETRY_DELAY_MS);
                }
            }
        }
        log.error("ItemHierarchyIndexStartupRunner: impossibile caricare le entità dopo {} tentativi. Creazione indici annullata.", MAX_RETRY);
        return new ArrayList<>();
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
