package it.csa.sinergia.engine.application.outputport;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface MongoDbOutputPort<T> {

    /**
     * Exact candidate counts by entity identity, workflow presence and node policy ID/name.
     * Applies the list's Mongo filter but ignores pagination; authorization remains in the service.
     */
    List<it.csa.sinergia.engine.domain.model.search.ItemVisibilityCount> countItemVisibilityGroups(
            SearchCriteria criteria, String databaseName, String collectionName);

    /**
     * Same groups as {@link #countItemVisibilityGroups}, additionally split by the value of
     * {@code groupField} (missing field = null). One aggregation for many groups, e.g. parents.
     */
    List<it.csa.sinergia.engine.domain.model.search.GroupedItemVisibilityCount> countItemVisibilityGroupsBy(
            SearchCriteria criteria, String databaseName, String collectionName, String groupField);

    T save(T document, String databaseName, String collectionName);

    UpdateResult upsert(T document, String databaseName, String collectionName);

    UpdateResult update(T entity, String databaseName, String collectionName);

    Optional<T> findById(ObjectId id, String databaseName, String collectionName, Class<T> clazz);

    List<T> findByChild(String childName,String childValue, String databaseName, String collectionName, Class<T> entityClass) ;

    List<T> searchByAttributeInArray(String arrayField, String attributeName, Object attributeValue, Object collectionId,String databaseName, String collectionName, Class<T> entityClass);

    Optional<T> findByIdNotDeleted(ObjectId id, String databaseName, String collectionName, Class<T> clazz);

    Optional<T> findDocumentByFieldEqualsToNotDeleted(String fieldName, Object fieldValue, String databaseName, String collectionName, Class<T> documentEntityClass);

    Optional<T> findDocumentByFieldEqualsTo(String fieldName, Object fieldValue, String databaseName, String collectionName, Class<T> documentEntityClass);

    Optional<T> findDocumentByMultiFieldEqualsTo(String firstFieldName, Object firsFieldValue, String secondFieldName, Object secondFieldValue, String databaseName, String collectionName, Class<T> documentEntityClass);

    List<T> findDocumentListByFieldEqualsTo(String fieldName, Object fieldValue, String databaseName, String collectionName, Class<T> documentEntityClass);

    /** Come findDocumentListByFieldEqualsTo, ma legge solo i campi indicati (oltre a _id). */
    List<T> findDocumentListByFieldEqualsToProjected(String fieldName, Object fieldValue, String databaseName, String collectionName, Class<T> documentEntityClass, String... includedFields);

    /**
     * Documenti con tutti i campi indicati uguali ai valori, comprese le versioni chiuse
     * (endDate valorizzata): serve a leggere lo storico delle configurazioni.
     */
    List<T> findAllVersionsByFieldsEqualTo(Map<String, Object> fieldValues, String databaseName, String collectionName, Class<T> documentEntityClass, String... includedFields);

    boolean deleteBulkByIds(List<ObjectId> ids, String idField, String databaseName, String collectionName);

    boolean logicalDelete(ObjectId id, String databaseName, String collectionName, String username);

    boolean deleteById(ObjectId id, String databaseName, String collectionName);

    SearchResults<T> search(SearchCriteria searchCriteria, String databaseName, String collectionName, Class<T> entityClass);

    List<T> searchProjected(SearchCriteria searchCriteria, String databaseName, String collectionName,
            Class<T> entityClass, String... includedFields);

    UpdateResult replaceFieldValue(ObjectId id, String fieldName, Object newFieldValue, ObjectId optionalOldFieldId, String optionalOldFieldIdName, String databaseName, String collectionName, String username);

    List<T> findAllNotDeleted(String databaseName, String collectionName, Class<T> entityClass);

    List<T> findAll(String databaseName, String collectionName, Class<T> entityClass);

    List<T> searchByCriteria(SearchCriteria searchCriteria, String databaseName, String collectionName, Class<T> entityClass);

    UpdateResult addIdToField(ObjectId id, ObjectId newId, String fieldName, String databaseName, String collectionName, String username);

    UpdateResult removeIdFromField(ObjectId id, ObjectId oldId, String fieldName, String databaseName, String collectionName, String username);

    /**
     * Toglie gli id indicati dal campo lista di tutti i documenti della collection che li
     * contengono, con un solo aggiornamento multiplo. Nessun filtro di accesso né di stato.
     *
     * @return numero di documenti modificati
     */
    long removeIdsFromFieldInAllDocuments(java.util.Collection<ObjectId> ids, String fieldName, String databaseName, String collectionName);

    UpdateResult replaceFieldValue(ObjectId id, String fieldName, ObjectId oldId, ObjectId newId, String databaseName, String collectionName, String username);

    Optional<List<T>> findAllIdsByChildId(ObjectId childId, String fieldName, String databaseName, String collectionName, Class<T> entityClass);

    List<T> findByIds(List<ObjectId> ids, String databaseName, String collectionName, Class<T> entityClass);

    void dropCollection(String databaseName, String collectionName);

    <E> UpdateResult addChildDocumentToList(ObjectId id, E embeddedDoc, Class<T> rootEntityClass, String fieldName, String databaseName, String collectionName, String username);

    <E> UpdateResult removeChildDocumentFromList(ObjectId id, E childEl, String fieldName, String databaseName, String collectionName, Class<T> rootEntityClass, String username);

    UpdateResult updateSubItemById(ObjectId documentId, String arrayField, String subItemIdField, ObjectId subItemId, String fieldToUpdate, Object newValue, String databaseName, String collectionName);

    /**
     * Crea (se assente) un indice ascendente su un singolo campo. Idempotente: MongoDB non
     * duplica un indice già esistente con la stessa definizione. Usato per gli indici di
     * navigazione della gerarchia a cartelle (sinergiaParentId, sinergiaAncestors).
     */
    void ensureAscendingIndex(String fieldName, String databaseName, String collectionName);

    /**
     * Crea (se assente) un indice ascendente composto, con nome esplicito. Idempotente.
     * Se esiste già un indice con lo stesso nome ma chiavi diverse l'operazione fallisce.
     */
    void ensureCompoundAscendingIndex(List<String> fieldNames, String indexName, String databaseName,
                                      String collectionName);

    /**
     * Legge solo i campi indicati dei documenti non cancellati logicamente ({@code endDate} nulla)
     * che soddisfano i filtri di uguaglianza, ordinati per {@code sortDescField} decrescente
     * (nessun ordine se nullo). Restituisce documenti grezzi, senza mapping al dominio.
     */
    List<org.bson.Document> findProjected(java.util.Map<String, Object> equalsFilters, List<String> fields,
                                          String sortDescField, String databaseName, String collectionName);

    /**
     * Fra le collection indicate, quelle che contengono almeno un documento non cancellato
     * logicamente ({@code endDate} nulla) che soddisfa {@code filter}, nell'ordine ricevuto.
     * Una sola richiesta a Mongo per blocco di collection invece di una per collection;
     * le collection inesistenti non compaiono.
     */
    default List<String> findCollectionsWithMatch(org.bson.Document filter, List<String> collectionNames,
                                                  String databaseName) {
        throw new UnsupportedOperationException("findCollectionsWithMatch");
    }
}
