package it.csa.sinergia.engine.infrastructure.config.mongodb;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Contatore di scritture per collection, alimentato da {@link ChangeTrackingMongoTemplate} per
 * ogni scrittura che passa dal MongoTemplate dell'engine (save, insert, update, upsert, remove,
 * findAndModify, drop, bulk), di qualunque tenant.
 *
 * <p>Serve alle cache brevi derivate da una collection: chi legge annota la generazione prima
 * della query e scarta il valore se nel frattempo la generazione è cambiata. Il contatore viene
 * incrementato a scrittura conclusa, quindi una lettura iniziata prima e finita dopo una
 * scrittura risulta comunque superata.</p>
 */
public class CollectionWriteTracker {

    private final Map<String, AtomicLong> generations = new ConcurrentHashMap<>();

    public long generation(String collectionName) {
        AtomicLong counter = generations.get(collectionName);
        return counter != null ? counter.get() : 0L;
    }

    public void markWritten(String collectionName) {
        if (collectionName == null) {
            return;
        }
        bump(collectionName);
        // Dentro una transazione la scrittura diventa visibile solo al commit: una lettura fatta
        // nel frattempo vedrebbe i dati vecchi con la generazione già nuova. Si incrementa quindi
        // di nuovo a transazione conclusa, così quella lettura risulta superata.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    bump(collectionName);
                }
            });
        }
    }

    private void bump(String collectionName) {
        generations.computeIfAbsent(collectionName, name -> new AtomicLong()).incrementAndGet();
    }
}
