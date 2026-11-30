package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.EntityHierarchyInfo;
import it.csa.sinergia.engine.infrastructure.config.mongodb.CollectionWriteTracker;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * La mappa cartella/non cartella delle entità è in cache, ma ogni scrittura sulle definizioni
 * (entità aggiunta, salvata, sincronizzata o cancellata dall'Admin) deve renderla superata subito.
 */
class HierarchyEntityInfoCacheTest {

    private static final String COLLECTION = "SinergiaEntityModel";

    private MongoDbOutputPort<SinergiaEntityDocument> port;
    private CollectionWriteTracker tracker;
    private SinergiaEntityService service;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        port = mock(MongoDbOutputPort.class);
        tracker = new CollectionWriteTracker();
        service = new SinergiaEntityService(null, port, null, null, null, null, null, null, null, null, null, null, null);
        ReflectionTestUtils.setField(service, "collectionWriteTracker", tracker);
    }

    @AfterEach
    void clearSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private void definitions(Document... documents) {
        when(port.findProjected(anyMap(), anyList(), anyString(), eq("master"), eq(COLLECTION)))
                .thenReturn(List.of(documents));
    }

    private static Document entity(String name, boolean folder) {
        return new Document("entityName", name).append("sinergiaFolder", folder).append("systemEntity", false);
    }

    @Test
    void repeatedReadsUseTheCache() {
        definitions(entity("pratica", true));

        service.findHierarchyEntityInfo("master");
        service.findHierarchyEntityInfo("master");

        verify(port, times(1)).findProjected(anyMap(), anyList(), anyString(), any(), any());
    }

    @Test
    void writeOnDefinitionsInvalidatesImmediately() {
        definitions(entity("pratica", true));
        assertThat(service.findHierarchyEntityInfo("master")).extracting(EntityHierarchyInfo::entityName)
                .containsExactly("pratica");

        // entità cartella aggiunta dall'Admin
        definitions(entity("pratica", true), entity("fascicolo", true));
        tracker.markWritten(COLLECTION);

        assertThat(service.findHierarchyEntityInfo("master")).extracting(EntityHierarchyInfo::entityName)
                .containsExactly("pratica", "fascicolo");
    }

    @Test
    void writesOnOtherCollectionsKeepTheCache() {
        definitions(entity("pratica", true));
        service.findHierarchyEntityInfo("master");

        tracker.markWritten("pratica");
        service.findHierarchyEntityInfo("master");

        verify(port, times(1)).findProjected(anyMap(), anyList(), anyString(), any(), any());
    }

    @Test
    void readDuringTransactionIsDiscardedAfterCommit() {
        TransactionSynchronizationManager.initSynchronization();
        definitions(entity("pratica", true));
        // scrittura dentro una transazione non ancora confermata
        tracker.markWritten(COLLECTION);
        // un'altra lettura vede ancora i dati vecchi e li mette in cache
        service.findHierarchyEntityInfo("master");

        definitions(entity("pratica", true), entity("fascicolo", true));
        for (TransactionSynchronization synchronization : TransactionSynchronizationManager.getSynchronizations()) {
            synchronization.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
        }

        assertThat(service.findHierarchyEntityInfo("master")).extracting(EntityHierarchyInfo::entityName)
                .containsExactly("pratica", "fascicolo");
    }
}
