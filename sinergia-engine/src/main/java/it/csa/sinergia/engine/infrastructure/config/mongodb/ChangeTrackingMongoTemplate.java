package it.csa.sinergia.engine.infrastructure.config.mongodb;

import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.convert.MongoConverter;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.CollectionPreparer;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.FindAndReplaceOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.convert.MongoWriter;
import org.springframework.data.mongodb.core.query.Collation;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.UpdateDefinition;

import java.util.Collection;

/**
 * MongoTemplate che, a scrittura conclusa (anche se fallita), segnala la collection toccata a
 * {@link CollectionWriteTracker}. Intercettando i punti in cui passano tutte le scritture del
 * template, nessun servizio deve ricordarsi di invalidare le cache derivate: un salvataggio di
 * entità dall'Admin, una sincronizzazione, un cambio di stato o una cancellazione le rendono
 * superate senza codice aggiuntivo.
 */
public class ChangeTrackingMongoTemplate extends MongoTemplate {

    private final CollectionWriteTracker tracker;

    public ChangeTrackingMongoTemplate(MongoDatabaseFactory factory, MongoConverter converter,
                                       CollectionWriteTracker tracker) {
        super(factory, converter);
        this.tracker = tracker;
    }

    @Override
    protected <T> T doInsert(String collectionName, T objectToSave, MongoWriter<T> writer) {
        try {
            return super.doInsert(collectionName, objectToSave, writer);
        } finally {
            tracker.markWritten(collectionName);
        }
    }

    @Override
    protected <T> Collection<T> doInsertBatch(String collectionName, Collection<? extends T> batchToSave,
                                              MongoWriter<T> writer) {
        try {
            return super.doInsertBatch(collectionName, batchToSave, writer);
        } finally {
            tracker.markWritten(collectionName);
        }
    }

    @Override
    protected <T> T doSave(String collectionName, T objectToSave, MongoWriter<T> writer) {
        try {
            return super.doSave(collectionName, objectToSave, writer);
        } finally {
            tracker.markWritten(collectionName);
        }
    }

    @Override
    protected UpdateResult doUpdate(String collectionName, Query query, UpdateDefinition update,
                                    Class<?> entityClass, boolean upsert, boolean multi) {
        try {
            return super.doUpdate(collectionName, query, update, entityClass, upsert, multi);
        } finally {
            tracker.markWritten(collectionName);
        }
    }

    @Override
    protected <T> DeleteResult doRemove(String collectionName, Query query, Class<T> entityClass, boolean multi) {
        try {
            return super.doRemove(collectionName, query, entityClass, multi);
        } finally {
            tracker.markWritten(collectionName);
        }
    }

    @Override
    protected <T> T doFindAndRemove(CollectionPreparer collectionPreparer, String collectionName, Document query,
                                    Document fields, Document sort, Collation collation, Class<T> entityClass) {
        try {
            return super.doFindAndRemove(collectionPreparer, collectionName, query, fields, sort, collation, entityClass);
        } finally {
            tracker.markWritten(collectionName);
        }
    }

    @Override
    protected <T> T doFindAndModify(CollectionPreparer collectionPreparer, String collectionName, Document query,
                                    Document fields, Document sort, Class<T> entityClass, UpdateDefinition update,
                                    FindAndModifyOptions options) {
        try {
            return super.doFindAndModify(collectionPreparer, collectionName, query, fields, sort, entityClass, update, options);
        } finally {
            tracker.markWritten(collectionName);
        }
    }

    @Override
    protected <T> T doFindAndReplace(CollectionPreparer collectionPreparer, String collectionName, Document mappedQuery,
                                     Document mappedFields, Document mappedSort,
                                     com.mongodb.client.model.Collation collation, Class<?> entityType,
                                     Document replacement, FindAndReplaceOptions options, Class<T> resultType) {
        try {
            return super.doFindAndReplace(collectionPreparer, collectionName, mappedQuery, mappedFields, mappedSort,
                    collation, entityType, replacement, options, resultType);
        } finally {
            tracker.markWritten(collectionName);
        }
    }

    @Override
    public void dropCollection(String collectionName) {
        try {
            super.dropCollection(collectionName);
        } finally {
            tracker.markWritten(collectionName);
        }
    }

    /**
     * Le operazioni bulk si eseguono dopo la creazione: la collection è segnalata subito; una
     * lettura che cadesse fra creazione ed esecuzione resta coperta dalla scadenza delle cache.
     */
    @Override
    public BulkOperations bulkOps(BulkOperations.BulkMode mode, Class<?> entityType, String collectionName) {
        tracker.markWritten(collectionName);
        return super.bulkOps(mode, entityType, collectionName);
    }
}
