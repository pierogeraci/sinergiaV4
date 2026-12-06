package it.csa.sinergia.engine.infrastructure.persistence;


import com.mongodb.BasicDBObject;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.search.*;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantContext;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaPageableMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.BaseSinergiaDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mapping.context.MappingContext;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.*;
import org.springframework.data.mongodb.core.mapping.MongoPersistentEntity;
import org.springframework.data.mongodb.core.mapping.MongoPersistentProperty;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.DATA;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_LOCKED;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_LOCK_OWNER_PROFILE_ID;


@Slf4j
@Component
public class MongoDbAdapter<T> implements MongoDbOutputPort<T> {

    private final MongoTemplate mongoTemplate;
    private final SearchCriteriaMapper searchCriteriaMapper;
    private final SearchCriteriaPageableMapper searchCriteriaPageableMapper;

    public MongoDbAdapter(MongoTemplate mongoTemplate, SearchCriteriaMapper searchCriteriaMapper, SearchCriteriaPageableMapper searchCriteriaPageableMapper) {
        this.mongoTemplate = mongoTemplate;
        this.searchCriteriaMapper = searchCriteriaMapper;
        this.searchCriteriaPageableMapper = searchCriteriaPageableMapper;
    }

    private <R> R inDb(String db, Supplier<R> action) {
        if (org.apache.tika.utils.StringUtils.isBlank(db)) {
            throw new IllegalArgumentException(BusinessExceptionErrorCode.DATABASE_NAME_NULL_ERROR_CODE);
        }
        String prev = TenantContext.getDatabase();
        TenantContext.setDatabase(db);
        try {
            return action.get();
        } finally {
            if (prev == null) TenantContext.clear();
            else TenantContext.setDatabase(prev);
        }
    }

    private void inDbVoid(String db, Runnable action) {
        inDb(db, () -> {
            action.run();
            return null;
        });
    }

    @Override
    public void ensureAscendingIndex(String fieldName, String databaseName, String collectionName) {
        inDbVoid(databaseName, () -> mongoTemplate.indexOps(collectionName)
                .ensureIndex(new org.springframework.data.mongodb.core.index.Index()
                        .on(fieldName, Sort.Direction.ASC)
                        .named(fieldName + "_idx")));
    }

    @Override
    public void ensureCompoundAscendingIndex(List<String> fieldNames, String indexName, String databaseName,
                                             String collectionName) {
        if (fieldNames == null || fieldNames.isEmpty() || StringUtils.isEmpty(indexName)) {
            throw new IllegalArgumentException("Index fields and name are required");
        }
        inDbVoid(databaseName, () -> {
            org.springframework.data.mongodb.core.index.Index index =
                    new org.springframework.data.mongodb.core.index.Index().named(indexName);
            fieldNames.forEach(field -> index.on(field, Sort.Direction.ASC));
            mongoTemplate.indexOps(collectionName).ensureIndex(index);
        });
    }

    @Override
    public List<Document> findProjected(Map<String, Object> equalsFilters, List<String> fields,
                                        String sortDescField, String databaseName, String collectionName) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        Query query = new Query(Criteria.where("endDate").is(null));
        if (equalsFilters != null) {
            equalsFilters.forEach((field, value) -> query.addCriteria(Criteria.where(field).is(value)));
        }
        if (fields != null) {
            fields.forEach(field -> query.fields().include(field));
        }
        if (sortDescField != null) {
            query.with(Sort.by(Sort.Direction.DESC, sortDescField));
        }
        return inDb(databaseName, () -> mongoTemplate.find(query, Document.class, collectionName));
    }

    /** Collection per singola aggregazione: ognuna aggiunge uno stadio $unionWith. */
    static final int COLLECTIONS_PER_DISCOVERY = 100;

    @Override
    public List<String> findCollectionsWithMatch(Document filter, List<String> collectionNames, String databaseName) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (filter == null || collectionNames == null) {
            throw new IllegalArgumentException("Filter and collection names are required");
        }
        Document match = new Document(filter);
        match.put("endDate", null);
        Set<String> found = new HashSet<>();
        List<String> distinct = new ArrayList<>(new LinkedHashSet<>(collectionNames));
        for (int start = 0; start < distinct.size(); start += COLLECTIONS_PER_DISCOVERY) {
            List<String> chunk = distinct.subList(start, Math.min(distinct.size(), start + COLLECTIONS_PER_DISCOVERY));
            // Ogni collection contribuisce al più un documento con il proprio nome: l'esistenza
            // di una corrispondenza, non i dati. La prima collection è la sorgente della pipeline.
            List<Document> pipeline = new ArrayList<>(probeStages(match, chunk.get(0)));
            for (String collectionName : chunk.subList(1, chunk.size())) {
                pipeline.add(new Document("$unionWith", new Document("coll", collectionName)
                        .append("pipeline", probeStages(match, collectionName))));
            }
            inDbVoid(databaseName, () -> mongoTemplate.getCollection(chunk.get(0)).aggregate(pipeline)
                    .forEach(document -> found.add(document.getString("c"))));
        }
        return distinct.stream().filter(found::contains).toList();
    }

    private static List<Document> probeStages(Document match, String collectionName) {
        return List.of(new Document("$match", match), new Document("$limit", 1),
                new Document("$project", new Document("_id", 0)
                        .append("c", new Document("$literal", collectionName))));
    }

    @Override
    public T save(T entity, String databaseName, String collectionName) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        return inDb(databaseName, () -> {
            T saved = mongoTemplate.save(entity, collectionName);
            log.info("Entity saved successfully in collection: {}", collectionName);
            return saved;
        });
    }

    @Override
    public UpdateResult upsert(T entity, String databaseName, String collectionName) {
        Object id = ((BaseSinergiaDocument) entity).getId();

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }

        if (id != null) {
            // 1) Controllo se c'è già un documento con questo _id
            Query findById = Query.query(Criteria.where("_id").is(id));
            Document existing = inDb(databaseName, () -> mongoTemplate.findOne(findById, Document.class, collectionName));
            if (existing != null && existing.getDate("endDate") != null) {
                // se è già "logically deleted", abortisco
                throw new BusinessRuleViolationException("Cannot upsert: document is already logically deleted", DOCUMENT_ALREADY_DELETED_ERROR_CODE);
            }
        }

        // 3) Serializzo l'entity in un Document per costruire l'Update
        Document doc = new Document();
        mongoTemplate.getConverter().write(entity, doc);

        Update update = new Update();
        doc.forEach(update::set);

        // 4) Eseguo l'upsert
        UpdateResult result = inDb(databaseName, () -> mongoTemplate.upsert(new Query(Criteria.where("_id").is(id)), update, collectionName));
        if (result.getModifiedCount() > 0) {
            log.info("Entity updated successfully in collection: {}", collectionName);
        } else if (result.getUpsertedId() != null) {
            log.info("Entity upserted successfully in collection: {}", collectionName);
        }

        return result;
    }

    @Override
    public UpdateResult update(T entity, String databaseName, String collectionName) {

        Object id = ((BaseSinergiaDocument) entity).getId();

        if (id == null) {
            throw new IllegalArgumentException(ENTITY_INVALID_ID_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }


        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(id),
                        Criteria.where("endDate").is(null)
                )
        );

        Document doc = new Document();
        mongoTemplate.getConverter().write(entity, doc);

        // Crea l'update con tutti i campi dell'entity
        Update update = new Update();
        doc.forEach(update::set);

        // Esegui l'upsert
        UpdateResult updateResult = inDb(databaseName, () -> mongoTemplate.updateFirst(query, update, collectionName));

        if (updateResult.getModifiedCount() > 0) {
            log.info("Entity updated successfully in collection: {}", collectionName);
        }

        if (updateResult.getMatchedCount() == 0 && updateResult.getUpsertedId() == null) {
            log.warn("No entity found to update with id: {} in collection: {}", id, collectionName);
        }

        return updateResult;
    }



    public Optional<T> findByChildId(ObjectId id, String fieldParentChildren, String fieldChildren, String databaseName, String collectionName, Class<T> documentEntityClass) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }

        UnwindOperation unwindChildren = Aggregation.unwind(fieldParentChildren);
        MatchOperation matchChildId = Aggregation.match(Criteria.where(fieldParentChildren.concat(".").concat(fieldChildren)).is(id));
        ProjectionOperation projectChildOnly = Aggregation.project()
                .and(fieldParentChildren.concat(".").concat(fieldChildren)).as("id")
                .and(fieldParentChildren.concat("").concat(fieldParentChildren)).as(fieldParentChildren);

        Aggregation aggregation = Aggregation.newAggregation(unwindChildren, matchChildId, projectChildOnly);


        AggregationResults<T> results = inDb(databaseName, () -> mongoTemplate.aggregate(aggregation, collectionName, documentEntityClass));

        T doc = results.getMappedResults().stream().findFirst().orElse(null);
        if (doc == null) {
            log.warn("No document found with id: {} in collection: {}", id, collectionName);
            return Optional.empty();
        }
        log.info("Document found with id: {} in collection: {}", id, collectionName);
        return Optional.of(doc);
    }

    @Override
    public Optional<T> findById(ObjectId id, String databaseName, String collectionName, Class<T> documentEntityClass) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }


        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(id),
                        Criteria.where("endDate").is(null)
                )
        );

        T doc = inDb(databaseName, () -> mongoTemplate.findOne(query, documentEntityClass, collectionName));

        if (doc == null) {
            log.warn("No document found with id: {} in collection: {}", id, collectionName);
            return Optional.empty();
        }
        log.info("Document found with id: {} in collection: {}", id, collectionName);
        return Optional.of(doc);
    }



    public Optional<T> findByIdNotDeleted(ObjectId id, String databaseName, String collectionName, Class<T> documentEntityClass) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }


        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(id)
                )
        );

        T doc = inDb(databaseName, () -> mongoTemplate.findOne(query, documentEntityClass, collectionName));

        if (doc == null) {
            log.warn("No document found with id: {} in collection: {}", id, collectionName);
            return Optional.empty();
        }
        log.info("Document found with id: {} in collection: {}", id, collectionName);
        return Optional.of(doc);
    }

    @Override
    public Optional<T> findDocumentByFieldEqualsTo(String fieldName, Object fieldValue, String databaseName, String collectionName, Class<T> documentEntityClass) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }

        // Crea la query per l'_id
        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where(fieldName).is(fieldValue),
                        Criteria.where("endDate").is(null)
                )
        );


        T doc = inDb(databaseName, () -> mongoTemplate.findOne(query, documentEntityClass, collectionName));

        if (doc == null) {
            log.warn("No document found with {}: {} in collection: {}", fieldName, fieldValue, collectionName);
            return Optional.empty();
        }
        log.info("Document found with {}: {} in collection: {}", fieldName, fieldValue, collectionName);
        return Optional.of(doc);
    }

    @Override
    public Optional<T> findDocumentByFieldEqualsToNotDeleted(String fieldName, Object fieldValue, String databaseName, String collectionName, Class<T> documentEntityClass) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }

        // Crea la query per l'_id
        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where(fieldName).is(fieldValue)
                )
        );


        T doc = inDb(databaseName, () -> mongoTemplate.findOne(query, documentEntityClass, collectionName));

        if (doc == null) {
            log.warn("No document found with {}: {} in collection: {}", fieldName, fieldValue, collectionName);
            return Optional.empty();
        }
        log.info("Document found with {}: {} in collection: {}", fieldName, fieldValue, collectionName);
        return Optional.of(doc);
    }

    @Override
    public Optional<T> findDocumentByMultiFieldEqualsTo(String firstFieldName, Object firsFieldValue, String secondFieldName, Object secondFieldValue, String databaseName, String collectionName, Class<T> documentEntityClass) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(firstFieldName) || StringUtils.isEmpty(secondFieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }

        // Crea la query per l'_id
        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where(firstFieldName).is(firsFieldValue),
                        Criteria.where(secondFieldName).is(secondFieldValue),
                        Criteria.where("endDate").is(null)
                )
        );


        T doc = inDb(databaseName, () -> mongoTemplate.findOne(query, documentEntityClass, collectionName));

        if (doc == null) {
            log.warn("No document found with {}: {} and {}: {} in collection: {}", firstFieldName, firsFieldValue, secondFieldName, secondFieldValue, collectionName);
            return Optional.empty();
        }
        log.info("Document found with {}: {} and {}: {} in collection: {}", firstFieldName, firsFieldValue, secondFieldName, secondFieldValue, collectionName);
        return Optional.of(doc);
    }

    @Override
    public List<T> findDocumentListByFieldEqualsToProjected(String fieldName, Object fieldValue, String databaseName, String collectionName, Class<T> documentEntityClass, String... includedFields) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        Query query = new Query(new Criteria().andOperator(
                Criteria.where(fieldName).is(fieldValue),
                Criteria.where("endDate").is(null)));
        query.fields().include(includedFields);
        List<T> docs = inDb(databaseName, () -> mongoTemplate.find(query, documentEntityClass, collectionName));
        return docs == null ? new ArrayList<>() : docs;
    }

    @Override
    public List<T> findAllVersionsByFieldsEqualTo(Map<String, Object> fieldValues, String databaseName, String collectionName, Class<T> documentEntityClass, String... includedFields) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (fieldValues == null || fieldValues.isEmpty()) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        Query query = new Query();
        fieldValues.forEach((field, value) -> query.addCriteria(Criteria.where(field).is(value)));
        if (includedFields != null && includedFields.length > 0) {
            query.fields().include(includedFields);
        }
        List<T> docs = inDb(databaseName, () -> mongoTemplate.find(query, documentEntityClass, collectionName));
        return docs == null ? new ArrayList<>() : docs;
    }

    @Override
    public List<T> findDocumentListByFieldEqualsTo(String fieldName, Object fieldValue, String databaseName, String collectionName, Class<T> documentEntityClass) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }

        Query query = new Query(new Criteria().andOperator(
                Criteria.where(fieldName).is(fieldValue),
                Criteria.where("endDate").is(null)));


        List<T> doc = inDb(databaseName, () -> mongoTemplate.find(query, documentEntityClass, collectionName));

        if (doc == null) {
            log.warn("No document found with {}: {} in collection: {}", fieldName, fieldValue, collectionName);
            return new ArrayList<>();
        }

        log.info("Document found with {}: {} in collection: {}", fieldName, fieldValue, collectionName);
        return doc;
    }

    /**
     * Aggiorna un documento solo se un suo campo ha ancora il valore atteso.
     * Usato per acquisire in modo atomico un evento ERROR prima di ritentarlo,
     * evitando che due richieste concorrenti lo pubblichino entrambe.
     */
    public boolean updateFieldsIfFieldEqualsTo(ObjectId id, String conditionField, Object expectedValue,
                                                Map<String, Object> fieldsToUpdate, String databaseName,
                                                String collectionName) {
        if (id == null || StringUtils.isEmpty(conditionField)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName) || StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }

        Query query = new Query(new Criteria().andOperator(
                Criteria.where("_id").is(id),
                Criteria.where(conditionField).is(expectedValue),
                Criteria.where("endDate").is(null)
        ));
        Update update = new Update();
        fieldsToUpdate.forEach(update::set);
        UpdateResult result = inDb(databaseName,
                () -> mongoTemplate.updateFirst(query, update, collectionName));
        return result.getModifiedCount() > 0;
    }

    @Override
    public boolean deleteBulkByIds(List<ObjectId> ids, String idField, String databaseName, String collectionName) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }


        Query query = new Query(Criteria.where(idField).in(ids));
        return !inDb(databaseName, () -> mongoTemplate.findAllAndRemove(query, collectionName).isEmpty());

    }

    @Override
    public boolean logicalDelete(ObjectId id, String databaseName, String collectionName, String username) {

        if (id == null || id.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }

        Date now = Date.from(Instant.now());
        Update update = new Update()
                .set("endDate", now)
                .set("modificationUser", username)
                .set("modificationDate", now)
                .set("cancellationUser", username)
                .set("cancellationDate", now);


        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(id),
                        Criteria.where("endDate").is(null)
                )
        );

        UpdateResult result = inDb(databaseName, () -> mongoTemplate.updateFirst(query, update, collectionName));

        if (result.getModifiedCount() > 0) {
            log.info("Entity logically deleted with id: {} in collection: {}", id, collectionName);
            return true;
        } else {
            log.warn("No entity found to logically delete with id: {} in collection: {}", id, collectionName);
            return false;
        }
    }

    public boolean deleteByField(ObjectId id, String databaseName, String collectionName, String fieldName) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (id == null || id.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }


        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where(fieldName).is(id)

                )
        );

        long deletedCount = inDb(databaseName, () -> mongoTemplate.remove(query, collectionName).getDeletedCount());

        if (deletedCount > 0) {
            log.info("Entity physically deleted with id: {} in collection: {}", id, collectionName);
            return true;
        } else {
            log.warn("No entity deleted with id: {} in collection: {}. Possibly already logically closed.", id, collectionName);
            return false;
        }
    }

    /**
     * Rimuove da tutti i documenti della collezione specificata
     * gli elementi dell'array "users" che contengono un certo keycloakId.
     *
     * @param databaseName   nome del database
     * @param collectionName nome della collezione
     * @param keycloakId     valore del keycloakId da eliminare
     * @return true se almeno un documento è stato modificato
     */
    public boolean deleteUsersByKeycloakId(String databaseName, String collectionName, String keycloakId) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException("DATABASE_NAME_NULL_ERROR_CODE");
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException("COLLECTION_NAME_NULL_ERROR_CODE");
        }
        if (StringUtils.isEmpty(keycloakId)) {
            throw new IllegalArgumentException("KEYCLOAK_ID_NULL_ERROR_CODE");
        }

        // Nessun filtro → update su tutti i documenti
        Query query = new Query();

        // Operazione $pull per rimuovere oggetti dall’array users
        Update update = new Update().pull("users", new Document("keycloakId", keycloakId));

        // Esegue l'operazione sul database
        UpdateResult result = inDb(databaseName, () ->mongoTemplate.updateMulti(query, update, collectionName));

        if (result.getModifiedCount() > 0) {
            log.info("Rimossi {} elementi con keycloakId={} dall'array 'users' nella collection '{}'",
                    result.getModifiedCount(), keycloakId, collectionName);
            return true;
        } else {
            log.warn("Nessun elemento con keycloakId={} trovato nella collection '{}'", keycloakId, collectionName);
            return false;
        }
    }

    @Override
    public boolean deleteById(ObjectId id, String databaseName, String collectionName) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (id == null || id.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }


        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(id),
                        Criteria.where("endDate").is(null)
                )
        );

        long deletedCount = inDb(databaseName, () -> mongoTemplate.remove(query, collectionName).getDeletedCount());

        if (deletedCount > 0) {
            log.info("Entity physically deleted with id: {} in collection: {}", id, collectionName);
            return true;
        } else {
            log.warn("No entity deleted with id: {} in collection: {}. Possibly already logically closed.", id, collectionName);
            return false;
        }
    }

    @Override
    public SearchResults<T> search(SearchCriteria searchCriteria, String databaseName, String collectionName, Class<T> entityClass) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }

        List<SearchFilter> fs = new ArrayList<>(Optional.ofNullable(searchCriteria.getFilters()).orElse(List.of()));
        fs.add(new SearchFilter("endDate", SearchOperationType.EQ, SearchLogicalCondition.AND, null));
        searchCriteria.setFilters(fs);

        Pageable pageable = searchCriteriaPageableMapper.domainObj2OutputObject(searchCriteria);

        Query searchQuery = searchCriteriaMapper.domainObj2OutputObject(searchCriteria);
        Query countQuery  = searchCriteriaMapper.domainObj2OutputObject(searchCriteria);

        // Paging (ed eventuale sort dentro al Pageable)
        searchQuery.with(pageable);

        List<T> items = inDb(databaseName, () -> mongoTemplate.find(searchQuery, entityClass, collectionName));
        // Cursor lookups only need a bounded batch, not a full count for every subtype.
        long totalElements = searchCriteria.isCountResults()
                ? inDb(databaseName, () -> mongoTemplate.count(countQuery, entityClass, collectionName)) : -1;

        int totalPages = searchCriteria.isCountResults()
                ? (int) Math.ceil((double) totalElements / pageable.getPageSize()) : -1;
        SearchResults<T> result = new SearchResults<>();
        result.setItems(items);
        result.setTotalElements(totalElements);
        result.setTotalPages(totalPages);
        result.setPageSize(pageable.getPageSize());
        result.setPageNumber(pageable.getPageNumber());

        return result;
    }

    @Override
    public List<T> searchProjected(SearchCriteria searchCriteria, String databaseName, String collectionName,
                                  Class<T> entityClass, String... includedFields) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (searchCriteria == null) {
            throw new IllegalArgumentException("Search criteria cannot be null");
        }

        SearchCriteria projectedCriteria = searchCriteria.clone();
        List<SearchFilter> filters = new ArrayList<>(
                Optional.ofNullable(projectedCriteria.getFilters()).orElse(List.of()));
        filters.add(new SearchFilter("endDate", SearchOperationType.EQ, SearchLogicalCondition.AND, null));
        projectedCriteria.setFilters(filters);
        projectedCriteria.setCountResults(false);

        Pageable pageable = searchCriteriaPageableMapper.domainObj2OutputObject(projectedCriteria);
        Query query = searchCriteriaMapper.domainObj2OutputObject(projectedCriteria).with(pageable);
        for (String field : includedFields) {
            query.fields().include(field);
        }
        return inDb(databaseName, () -> mongoTemplate.find(query, entityClass, collectionName));
    }

    @Override
    public List<ItemVisibilityCount> countItemVisibilityGroups(SearchCriteria criteria, String databaseName,
                                                              String collectionName) {
        return aggregateVisibilityGroups(criteria, databaseName, collectionName, null).stream()
                .map(GroupedItemVisibilityCount::visibility).toList();
    }

    @Override
    public List<GroupedItemVisibilityCount> countItemVisibilityGroupsBy(SearchCriteria criteria, String databaseName,
                                                                        String collectionName, String groupField) {
        if (StringUtils.isBlank(groupField)) {
            throw new IllegalArgumentException("Group field is required");
        }
        return aggregateVisibilityGroups(criteria, databaseName, collectionName, groupField);
    }

    private List<GroupedItemVisibilityCount> aggregateVisibilityGroups(SearchCriteria criteria, String databaseName,
                                                                       String collectionName, String groupField) {
        if (StringUtils.isBlank(databaseName) || StringUtils.isBlank(collectionName) || criteria == null) {
            throw new IllegalArgumentException("Database, collection and search criteria are required");
        }
        SearchCriteria countCriteria = criteria.clone();
        // Deliberately identical to search/searchProjected, including legacy AND/OR semantics.
        countCriteria.getFilters().add(
                new SearchFilter("endDate", SearchOperationType.EQ, SearchLogicalCondition.AND, null));
        Query query = searchCriteriaMapper.domainObj2OutputObject(countCriteria);
        // find(..., ItemDocument.class, ...) also applies QueryMapper (e.g. string IDs to
        // ObjectId). Raw aggregation $match must use that same typed conversion.
        Document mappedQuery = new org.springframework.data.mongodb.core.convert.QueryMapper(
                mongoTemplate.getConverter()).getMappedObject(query.getQueryObject(),
                mongoTemplate.getConverter().getMappingContext().getPersistentEntity(
                        it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument.class));
        Document signature = new Document("entityName", new Document("$ifNull", java.util.Arrays.asList(
                "$data.entityName", null)))
                .append("workflowFree", new Document("$eq", java.util.Arrays.asList(
                        new Document("$ifNull", java.util.Arrays.asList("$taskSummary", null)), null)))
                .append("policyId", new Document("$ifNull", java.util.Arrays.asList(
                        "$taskSummary.zoonWorkflowNode.policyId", null)))
                .append("policyName", new Document("$ifNull", java.util.Arrays.asList(
                        "$taskSummary.zoonWorkflowNode.policyName", null)))
                .append("policyKey", new Document("$ifNull", java.util.Arrays.asList(
                        "$taskSummary.zoonWorkflowNode.policyKey", null)));
        if (groupField != null) {
            signature.append("groupValue", new Document("$ifNull", java.util.Arrays.asList("$" + groupField, null)));
        }
        Aggregation aggregation = Aggregation.newAggregation(
                context -> new Document("$match", mappedQuery),
                context -> new Document("$group", new Document("_id", signature)
                        .append("count", new Document("$sum", 1))))
                .withOptions(AggregationOptions.builder().allowDiskUse(true).build());
        return inDb(databaseName, () -> mongoTemplate.aggregate(aggregation, collectionName, Document.class)
                .getMappedResults().stream().map(row -> {
                    Document key = row.get("_id", Document.class);
                    return new GroupedItemVisibilityCount(key.get("groupValue"),
                            new ItemVisibilityCount(key.getString("entityName"), key.getBoolean("workflowFree"),
                                    key.getObjectId("policyId"), key.getString("policyName"), key.getString("policyKey"),
                                    ((Number) row.get("count")).longValue()));
                }).toList());
    }

    @Override
    public List<T> searchByCriteria(SearchCriteria searchCriteria, String databaseName, String collectionName, Class<T> entityClass) {

        if (searchCriteria == null) {
            throw new IllegalArgumentException(SEARCH_CRITERIA_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }

        List<SearchFilter> fs = new ArrayList<>(Optional.ofNullable(searchCriteria.getFilters()).orElse(List.of()));
        fs.add(new SearchFilter("endDate", SearchOperationType.EQ, SearchLogicalCondition.AND, null));
        searchCriteria.setFilters(fs);

        Query query = searchCriteriaMapper.domainObj2OutputObject(searchCriteria);

        // Ordinamento opzionale se presente in SearchCriteria
        if (searchCriteria.getSortOrder() != null &&
                StringUtils.isNotBlank(searchCriteria.getSortOrder().getFieldName())) {

            SearchSortOrder s = searchCriteria.getSortOrder();
            Sort sort = (s.getDirection() == SearchSortDirection.ASC)
                    ? Sort.by(s.getFieldName()).ascending()
                    : Sort.by(s.getFieldName()).descending();
            // Unique tiebreaker: offset paging over equal sort values must not repeat or skip records.
            if (!"_id".equals(s.getFieldName()) && !"id".equals(s.getFieldName()))
                sort = sort.and(Sort.by("_id").ascending());
            query.with(sort);
        }

        List<T> results = inDb(databaseName, () -> mongoTemplate.find(query, entityClass, collectionName));

        log.info("searchByCriteria → collection {}, criteri {}, risultati {}",
                collectionName, searchCriteria.getFilters(), results.size());

        return results;
    }

    @Override
    public UpdateResult addIdToField(ObjectId id, ObjectId newId, String fieldName, String databaseName, String collectionName, String username) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (id == null || id.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }


        Update update = new Update().addToSet(fieldName, newId);

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(id)

                )
        );

        UpdateResult result = inDb(databaseName, () -> mongoTemplate.updateFirst(query, update, collectionName));

        if (result.getModifiedCount() > 0) {
            log.info("Id {} added to array field {} in collection {}", id, fieldName, collectionName);
        } else {
            log.warn("No document found with id: {} to add to array field: {} in collection: {}", id, fieldName, collectionName);
        }

        return result;
    }

    @Override
    public long removeIdsFromFieldInAllDocuments(java.util.Collection<ObjectId> ids, String fieldName, String databaseName, String collectionName) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        List<ObjectId> values = new ArrayList<>(ids);
        Query query = new Query(Criteria.where(fieldName).in(values));
        Update update = new Update().pullAll(fieldName, values.toArray());
        return inDb(databaseName, () -> mongoTemplate.updateMulti(query, update, collectionName)).getModifiedCount();
    }

    @Override
    public UpdateResult removeIdFromField(ObjectId id, ObjectId oldId, String fieldName, String databaseName, String collectionName, String username) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (id == null || id.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }


        Update update = new Update().pull(fieldName, oldId);

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(id),
                        Criteria.where("endDate").is(null)
                )
        );

        UpdateResult result = inDb(databaseName, () -> mongoTemplate.updateFirst(query, update, collectionName));

        if (result.getModifiedCount() > 0) {
            log.info("Id {} removed from array field {} in collection {}", id, fieldName, collectionName);
        } else {
            log.warn("No document found with id: {} to remove from array field: {} in collection: {}", id, fieldName, collectionName);
        }

        return result;
    }

    @Override
    public UpdateResult replaceFieldValue(ObjectId id, String fieldName, ObjectId oldId, ObjectId newId, String databaseName, String collectionName, String username) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (id == null || id.toHexString().isEmpty()) {
            throw new IllegalArgumentException(DOCUMENT_ID_NULL_ERROR_CODE);
        }
        if (oldId == null || oldId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OLD_ID_NULL_ERROR_CODE);
        }
        if (newId == null || newId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(NEW_ID_NULL_ERROR_CODE);
        }

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(id),
                        Criteria.where(fieldName).is(oldId),
                        Criteria.where("endDate").is(null)
                )
        );

        Update update = new Update().set(fieldName, newId).set("modificationUser", username).set("modificationDate", Date.from(Instant.now()));

        UpdateResult result = inDb(databaseName, () -> mongoTemplate.updateFirst(query, update, collectionName));

        if (result.getModifiedCount() > 0) {
            log.info("Field {} with oldId {} replaced with newId {} in collection {}", fieldName, oldId, newId, collectionName);
        } else {
            log.warn("No document found with id: {} and field: {} to replace oldId: {} with newId: {} in collection: {}", id, fieldName, oldId, newId, collectionName);
        }

        return result;
    }

    @Override
    public UpdateResult replaceFieldValue(ObjectId id, String fieldName, Object newFieldValue, ObjectId optionalOldFieldId, String optionalOldFieldIdName, String databaseName, String collectionName, String username) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (id == null || id.toHexString().isEmpty()) {
            throw new IllegalArgumentException(DOCUMENT_ID_NULL_ERROR_CODE);
        }

        if (newFieldValue == null) {
            throw new IllegalArgumentException(NEW_FIELD_VALUE_NULL_ERROR_CODE);
        }

        Query query = null;
        if (optionalOldFieldId != null && optionalOldFieldIdName != null) {
            query = new Query(
                    new Criteria().andOperator(
                            Criteria.where("_id").is(id),
                            Criteria.where(optionalOldFieldIdName).is(optionalOldFieldId),
                            Criteria.where("endDate").is(null)
                    )
            );
        } else {
            query = new Query(
                    new Criteria().andOperator(
                            Criteria.where("_id").is(id),
                            Criteria.where("endDate").is(null)
                    )
            );
        }

        Update update = new Update().set(fieldName, newFieldValue);
        Query lambdaQuery = query;
        UpdateResult result = inDb(databaseName, () -> mongoTemplate.updateFirst(lambdaQuery, update, collectionName));

        if (result.getModifiedCount() > 0) {
            log.info("Field {} with oldId {} replaced with newId {} in collection {}", id, fieldName, newFieldValue, collectionName);
        } else {
            log.warn("No document found with id: {} and field: {} to replace oldId: {} with newId: {} in collection: {}", id, fieldName, newFieldValue, collectionName);
        }

        return result;
    }

    /**
     * Atomically updates the lock state and its owner on an item document.
     * A lock can only be acquired when the item is unlocked (or when a legacy
     * locked item has no owner); an unlock can only be performed by the owner
     * (or on a legacy lock without owner).
     */
    public UpdateResult updateAssetLock(
            ObjectId id,
            boolean locked,
            String profileId,
            String databaseName,
            String collectionName) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (id == null || id.toHexString().isEmpty()) {
            throw new IllegalArgumentException(DOCUMENT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(profileId)) {
            throw new IllegalArgumentException(PROFILE_ID_NULL_ERROR_CODE);
        }

        Criteria ownerMissing = new Criteria().orOperator(
                Criteria.where(DATA + PROPERTY_LOCK_OWNER_PROFILE_ID).exists(false),
                Criteria.where(DATA + PROPERTY_LOCK_OWNER_PROFILE_ID).is(null),
                Criteria.where(DATA + PROPERTY_LOCK_OWNER_PROFILE_ID).is(""));

        Criteria stateCriteria;
        Update update = new Update().set(DATA + PROPERTY_LOCKED, locked);
        if (locked) {
            stateCriteria = new Criteria().orOperator(
                    Criteria.where(DATA + PROPERTY_LOCKED).ne(true),
                    ownerMissing);
            update.set(DATA + PROPERTY_LOCK_OWNER_PROFILE_ID, profileId);
        } else {
            stateCriteria = new Criteria().andOperator(
                    Criteria.where(DATA + PROPERTY_LOCKED).is(true),
                    new Criteria().orOperator(
                            Criteria.where(DATA + PROPERTY_LOCK_OWNER_PROFILE_ID).is(profileId),
                            ownerMissing));
            update.unset(DATA + PROPERTY_LOCK_OWNER_PROFILE_ID);
        }

        Query query = new Query(new Criteria().andOperator(
                Criteria.where("_id").is(id),
                Criteria.where("endDate").is(null),
                stateCriteria));

        UpdateResult result = inDb(
                databaseName,
                () -> mongoTemplate.updateFirst(query, update, collectionName));
        if (result.getModifiedCount() == 0) {
            log.warn("Asset lock update rejected for item {} in collection {}", id, collectionName);
        }
        return result;
    }

    /**
     * Rende principale un documento embedded: lo porta in testa alla propria lista e porta in testa
     * il contenitore che lo ospita. Il principale è per convenzione il primo documento dell'item,
     * quindi la scelta resta nel record senza introdurre campi nuovi.
     *
     * @return true se l'ordine è stato riscritto, false se il documento non è fra gli asset dell'item
     */
    @SuppressWarnings("unchecked")
    public boolean moveAssetFirst(ObjectId id, String assetId, String databaseName, String collectionName) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (id == null || StringUtils.isEmpty(assetId)) {
            throw new IllegalArgumentException(DOCUMENT_ID_NULL_ERROR_CODE);
        }
        Query query = new Query(new Criteria().andOperator(Criteria.where("_id").is(id), Criteria.where("endDate").is(null)));
        return Boolean.TRUE.equals(inDb(databaseName, () -> {
            Document document = mongoTemplate.findOne(query, Document.class, collectionName);
            Object data = document == null ? null : document.get("data");
            Object rawAssets = data instanceof Map<?, ?> dataMap ? dataMap.get("sinergiaFileAsset") : null;
            if (!(rawAssets instanceof Map<?, ?> assets)) {
                return false;
            }
            String targetBucket = null;
            int targetIndex = -1;
            for (Map.Entry<?, ?> bucket : assets.entrySet()) {
                if (!(bucket.getValue() instanceof Map<?, ?> bucketMap) || !(bucketMap.get("assetList") instanceof List<?> list)) {
                    continue;
                }
                for (int i = 0; i < list.size(); i++) {
                    if (list.get(i) instanceof Map<?, ?> row
                            && (assetId.equals(String.valueOf(row.get("jcrUUID"))) || assetId.equals(String.valueOf(row.get("itemId"))))) {
                        targetBucket = String.valueOf(bucket.getKey());
                        targetIndex = i;
                        break;
                    }
                }
                if (targetBucket != null) {
                    break;
                }
            }
            if (targetBucket == null) {
                return false;
            }
            Map<String, Object> reordered = new java.util.LinkedHashMap<>();
            Map<String, Object> chosen = new java.util.LinkedHashMap<>((Map<String, Object>) assets.get(targetBucket));
            List<Object> chosenList = new ArrayList<>((List<Object>) chosen.get("assetList"));
            chosenList.add(0, chosenList.remove(targetIndex));
            chosen.put("assetList", chosenList);
            reordered.put(targetBucket, chosen);
            for (Map.Entry<?, ?> bucket : assets.entrySet()) {
                if (!String.valueOf(bucket.getKey()).equals(targetBucket)) {
                    reordered.put(String.valueOf(bucket.getKey()), bucket.getValue());
                }
            }
            mongoTemplate.updateFirst(query, new Update().set(DATA + "sinergiaFileAsset", reordered), collectionName);
            return true;
        }));
    }

    @Override
    public List<T> findAll(String databaseName, String collectionName, Class<T> entityClass) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }


        Query query = new Query(Criteria.where("endDate").is(null));

        return inDb(databaseName, () -> mongoTemplate.find(query, entityClass, collectionName));
    }

    public List<T> findAllNotDeleted(String databaseName, String collectionName, Class<T> entityClass) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }

        // Una query nulla è rifiutata da MongoTemplate; i documenti cancellati logicamente
        // hanno endDate valorizzata e non vanno restituiti.
        Query query = new Query(Criteria.where("endDate").is(null));

        return inDb(databaseName, () -> mongoTemplate.find(query, entityClass, collectionName));
    }

    
    
    
    
    public List<T> findByChild(String childName,String childValue, String databaseName, String collectionName, Class<T> entityClass) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where(childName).is(childValue)
                )
        );

        List<T> results = inDb(databaseName, () -> mongoTemplate.find(query, entityClass, collectionName));
        if (results.isEmpty()) {
            log.warn("No documents found with ids {} in collection: {}", results, collectionName);
        } else {
            log.info("Found {} documents with given ids in collection: {}", results.size(), collectionName);
        }

        return results;
    }

    @Override
    public Optional<List<T>> findAllIdsByChildId(ObjectId childId, String fieldName, String databaseName, String collectionName, Class<T> entityClass) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (childId == null || childId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(CHILD_ID_NULL_ERROR_CODE);
        }

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where(fieldName).is(childId),
                        Criteria.where("endDate").is(null)
                )
        );


        List<T> ids = inDb(databaseName, () -> mongoTemplate.find(query, entityClass, collectionName));
        if (ids.isEmpty()) {
            log.warn("No documents found with {}: {} in collection: {}", fieldName, childId, collectionName);
            return Optional.empty();
        }
        log.info("Documents found with {}: {} in collection: {}", fieldName, childId, collectionName);
        return Optional.of(ids);
    }

    @Override
    public List<T> searchByAttributeInArray(String arrayField, String attributeName, Object attributeValue, Object collectionId,String databaseName, String collectionName, Class<T> entityClass) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(arrayField)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(attributeName)) {
            throw new IllegalArgumentException("ATTRIBUTE_NAME_NULL_ERROR_CODE");
        }
        if (attributeValue == null) {
            throw new IllegalArgumentException("ATTRIBUTE_VALUE_NULL_ERROR_CODE");
        }

        String searchPath = arrayField + "." + attributeName;

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where(searchPath).is(attributeValue),
                        Criteria.where("_id").is( collectionId)

                )
        );
        

        List<T> results = inDb(databaseName, () -> mongoTemplate.find(query, entityClass, collectionName));

        if (results.isEmpty()) {
            log.warn("No documents found with {} = {} in array {} in collection: {}",
                    attributeName, attributeValue, arrayField, collectionName);
        } else {
            log.info("Found {} documents with {} = {} in array {} in collection: {}",
                    results.size(), attributeName, attributeValue, arrayField, collectionName);
        }

        return results;
    }

    public List<T> findByIds(List<ObjectId> ids, String databaseName, String collectionName, Class<T> entityClass) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (ids == null) {
            throw new IllegalArgumentException(ID_LIST_NULL_ERROR_CODE);
        }

        Query query = new Query(Criteria.where("_id").in(ids));
        query.addCriteria(Criteria.where("endDate").is(null));


        List<T> results = inDb(databaseName, () -> mongoTemplate.find(query, entityClass, collectionName));
        if (results.isEmpty()) {
            log.warn("No documents found with ids {} in collection: {}", ids, collectionName);
        } else {
            log.info("Found {} documents with given ids in collection: {}", results.size(), collectionName);
        }

        return results;
    }


    @Override
    public void dropCollection(String databaseName, String collectionName) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }


        inDbVoid(databaseName, () -> mongoTemplate.dropCollection(collectionName));

        log.info("Collection {} dropped successfully from database {}", collectionName, databaseName);
    }

    @Override
    public UpdateResult updateSubItemById(
            ObjectId documentId,
            String arrayField,
            String subItemIdField,
            ObjectId subItemId,
            String fieldToUpdate,
            Object newValue,
            String databaseName,
            String collectionName
    ) {
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException("DATABASE_NAME_NULL_ERROR_CODE");
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException("COLLECTION_NAME_NULL_ERROR_CODE");
        }
        if (StringUtils.isEmpty(arrayField) || StringUtils.isEmpty(subItemIdField) || StringUtils.isEmpty(fieldToUpdate)) {
            throw new IllegalArgumentException("FIELD_NAME_NULL_ERROR_CODE");
        }
        if (documentId == null || documentId.toHexString().isEmpty()) {
            throw new IllegalArgumentException("DOCUMENT_ID_NULL_ERROR_CODE");
        }
        if (subItemId == null || subItemId.toHexString().isEmpty()) {
            throw new IllegalArgumentException("SUBITEM_ID_NULL_ERROR_CODE");
        }


        // Costruisce il path per il campo da aggiornare, ad esempio: "profileList.$[element].roleId"
        String updateFieldPath = arrayField + ".$[element]." + fieldToUpdate;

        // Query per il documento principale
        Query query = new Query(Criteria.where("_id").is(documentId));

        // Update con arrayFilter
        Update update = new Update()
                .set(updateFieldPath, newValue)
                .filterArray(Criteria.where("element." + subItemIdField).is(subItemId));

        UpdateResult result = inDb(databaseName, () -> mongoTemplate.updateFirst(query, update, collectionName));

        if (result.getModifiedCount() > 0) {
            log.info("Updated field '{}' in sub-item with id {} in array '{}' of document {}", fieldToUpdate, subItemId, arrayField, documentId);
        } else {
            log.warn("No matching sub-item with id {} found in array '{}' of document {}", subItemId, arrayField, documentId);
        }

        return result;
    }


    public <E> UpdateResult addChildDocumentToList(ObjectId id,
                                                   E embeddedDoc,
                                                   Class<T> rootEntityClass,
                                                   String fieldName,
                                                   String databaseName,
                                                   String collectionName,
                                                   String username) {

        // 1) validazioni di base
        if (id == null || id.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (embeddedDoc == null) {
            throw new IllegalArgumentException(EMBEDDED_CHILD_NULL_ERROR_CODE);
        }


        MappingContext<?, ?> ctx = mongoTemplate.getConverter().getMappingContext();
        MongoPersistentEntity<?> rootEntity =
                (MongoPersistentEntity<?>) ctx.getRequiredPersistentEntity(rootEntityClass);
        MongoPersistentProperty prop = rootEntity.getPersistentProperty(fieldName);
        if (prop == null || !prop.isCollectionLike()) {
            throw new IllegalArgumentException(
                    String.format("Il campo '%s' non esiste o non è una Collection in %s",
                            fieldName, rootEntityClass.getSimpleName()));
        }


        // 3) controllo che il tipo dell'elemento sia compatibile
        Class<?> actualElementType = prop.getActualType();
        if (!actualElementType.isAssignableFrom(embeddedDoc.getClass())) {
            throw new IllegalArgumentException(
                    String.format("Il campo '%s' su %s contiene %s ma stai passando %s",
                            fieldName,
                            rootEntityClass.getSimpleName(),
                            actualElementType.getSimpleName(),
                            embeddedDoc.getClass().getSimpleName()));
        }

        // 4) costruisco query + update
        Query query = Query.query(
                Criteria.where("_id").is(id)
                        .and("endDate").is(null)
        );
        Update update = new Update()
                .set("modificationUser", username)
                .set("modificationDate", Date.from(Instant.now()));

        // se è un embedded document, serializzalo; altrimenti usa direttamente il valore
        if (embeddedDoc instanceof BaseSinergiaDocument) {
            Document embedded = new Document();
            mongoTemplate.getConverter().write(embeddedDoc, embedded);
            update.addToSet(fieldName, embedded);
        } else {
            update.addToSet(fieldName, embeddedDoc);
        }

        // 5) eseguo l'update
        UpdateResult result = inDb(databaseName, () -> mongoTemplate.updateFirst(query, update, collectionName));

        if (result.getModifiedCount() > 0) {
            log.info("Elemento aggiunto con successo a '{}' del documento {} in {}.{}",
                    fieldName, id, databaseName, collectionName);
        } else {
            log.warn("Nessuna modifica apportata: elemento già presente o documento non trovato.");
        }
        return result;
    }

    public <E> UpdateResult removeChildDocumentFromList(ObjectId id,
                                                        E childEl,
                                                        String fieldName,
                                                        String databaseName,
                                                        String collectionName,
                                                        Class<T> rootEntityClass,
                                                        String username) {

        if (id == null || id.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(collectionName)) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (childEl == null) {
            throw new IllegalArgumentException(EMBEDDED_CHILD_NULL_ERROR_CODE);
        }
        UpdateResult result;

        validateFieldIsList(rootEntityClass, fieldName, mongoTemplate);

        if (childEl instanceof ObjectId objectId) {
            if (objectId.toHexString().isEmpty()) {
                throw new IllegalArgumentException(CHILD_ID_NULL_ERROR_CODE);
            }

            Query query = new Query(new Criteria().andOperator(
                    Criteria.where("_id").is(id),
                    Criteria.where(fieldName + "._id").is(childEl),
                    Criteria.where("endDate").is(null)
            ));
            Update update = new Update()
                    .pull(fieldName, new Document("_id", childEl))    // rimuove l'elemento
                    .set("modificationUser", username)
                    .set("modificationDate", Date.from(Instant.now()));
            result = inDb(databaseName, () -> mongoTemplate.updateFirst(query, update, collectionName));
        } else if (childEl instanceof String string) {

            ObjectId childId = new ObjectId(string);
            Query query = new Query(new Criteria().andOperator(
                    Criteria.where("_id").is(id),
                    Criteria.where(fieldName).is(childId),
                    Criteria.where("endDate").is(null)
            ));
            Update update = new Update()
                    .pull(fieldName, childId)    // rimuove l'elemento
                    .set("modificationUser", username)
                    .set("modificationDate", Date.from(Instant.now()));
            result = inDb(databaseName, () -> mongoTemplate.updateFirst(query, update, collectionName));
        } else {
            Query query = new Query(new Criteria().andOperator(
                    Criteria.where("_id").is(id),
                    Criteria.where(fieldName).is(childEl),
                    Criteria.where("endDate").is(null)
            ));
            Update update = new Update()
                    .pull(fieldName, childEl)    // rimuove l'elemento
                    .set("modificationUser", username)
                    .set("modificationDate", Date.from(Instant.now()));
            result = inDb(databaseName, () -> mongoTemplate.updateFirst(query, update, collectionName));
        }
        if (result.getModifiedCount() > 0) {
            log.info("Sub-documento con id {} rimosso dal campo {} del documento root {} (collezione {})",
                    childEl, fieldName, id, collectionName);
        } else {
            log.warn("Nessun documento aggiornato: il root {} potrebbe non esistere, essere già chiuso "
                    + "o non contenere childId {} nel campo {}.", id, childEl, fieldName);
            throw new ResourceNotFoundBusinessException("Nessun documento trovato con id: " + id + " o il childId: " + childEl + " non esiste nel campo: " + fieldName, RESOURCE_NOT_FOUND_ERROR_CODE);
        }
        return result;
    }
    
    private <R> void validateFieldIsList(Class<R> rootEntityClass,
                                         String fieldName,
                                         MongoTemplate mongoTemplate) {

        MappingContext<?, ?> ctx = mongoTemplate.getConverter().getMappingContext();
        MongoPersistentEntity<?> rootEntity =
                (MongoPersistentEntity<?>) ctx.getRequiredPersistentEntity(rootEntityClass);

        MongoPersistentProperty prop = rootEntity.getPersistentProperty(fieldName);
        if (prop == null) {
            throw new IllegalArgumentException(
                    String.format("Field '%s' non esiste in %s",
                            fieldName, rootEntityClass.getSimpleName()));
        }
        if (!prop.isCollectionLike()) {
            throw new IllegalArgumentException(
                    String.format("Field '%s' non è una Collection in %s",
                            fieldName, rootEntityClass.getSimpleName()));
        }
    }

    /**
     * Aggiorna il campo {@code resources} dell'asset embedded identificato da {@code assetJcrUUID}
     * all'interno di {@code data.sinergiaFileAsset.<entityName>.assetList}.
     * <p>
     * Poiché la chiave dell'entità asset (es. "documentoAsset") non è nota a priori, viene usata
     * un'aggregazione con {@code $objectToArray} per trovarla, seguita da un aggiornamento con
     * {@code arrayFilters} che modifica soltanto l'elemento dell'array con il jcrUUID corrispondente.
     *
     * @param assetJcrUUID   jcrUUID dell'asset da aggiornare
     * @param newResources   nuova mappa resources (nome file, dimensione, versione, ID GridFS…)
     * @param databaseName   nome del database (tenant)
     * @param collectionName nome della collezione Mongo del documento genitore
     * @return               UpdateResult del driver MongoDB, o {@code null} se l'asset non è stato trovato
     */
    public UpdateResult updateEmbeddedAssetResources(String assetJcrUUID, Object newResources,
                                                     String databaseName, String collectionName) {
        // --- Step 1: find the parent document and the assetEntityName ---
        // $addFields adds _zfaArr = $objectToArray of data.sinergiaFileAsset so we can unwind
        // all entries regardless of their key name.
        AggregationOperation toArray = ctx -> new Document("$addFields",
                new Document("_zfaArr", new Document("$objectToArray", "$data.sinergiaFileAsset")));
        AggregationOperation unwindArr    = Aggregation.unwind("_zfaArr");
        AggregationOperation unwindAssets = Aggregation.unwind("_zfaArr.v.assetList");
        AggregationOperation matchAsset   = Aggregation.match(
                Criteria.where("_zfaArr.v.assetList.jcrUUID").is(assetJcrUUID));
        AggregationOperation project      = Aggregation.project("_id")
                .and("_zfaArr.k").as("assetEntityName");
        Aggregation agg = Aggregation.newAggregation(toArray, unwindArr, unwindAssets, matchAsset, project);

        List<Document> hits = inDb(databaseName,
                () -> mongoTemplate.aggregate(agg, collectionName, Document.class).getMappedResults());
        if (hits.isEmpty()) {
            log.warn("updateEmbeddedAssetResources: nessun documento padre trovato per assetJcrUUID={} in {}", assetJcrUUID, collectionName);
            return null;
        }

        ObjectId parentId       = hits.get(0).getObjectId("_id");
        String assetEntityName  = hits.get(0).getString("assetEntityName");

        // --- Step 2: update only that array element using arrayFilters ---
        String fieldPath = "data.sinergiaFileAsset." + assetEntityName + ".assetList.$[elem].resources";
        Document resourcesDoc = (newResources instanceof Document d)
                ? d
                : new Document((java.util.Map<String, Object>) newResources);

        UpdateOptions opts = new UpdateOptions().arrayFilters(
                List.of(new Document("elem.jcrUUID", assetJcrUUID)));

        UpdateResult result = inDb(databaseName, () -> {
            MongoCollection<Document> coll = mongoTemplate.getCollection(collectionName);
            return coll.updateOne(
                    Filters.eq("_id", parentId),
                    Updates.set(fieldPath, resourcesDoc),
                    opts);
        });

        if (result.getModifiedCount() > 0) {
            log.info("updateEmbeddedAssetResources: resources aggiornato per assetJcrUUID={} (parent={}, entity={})",
                    assetJcrUUID, parentId.toHexString(), assetEntityName);
        } else {
            log.warn("updateEmbeddedAssetResources: nessuna modifica per assetJcrUUID={} (parent={}, entity={})",
                    assetJcrUUID, parentId.toHexString(), assetEntityName);
        }
        return result;
    }

}
