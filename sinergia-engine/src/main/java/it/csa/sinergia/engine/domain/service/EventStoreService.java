package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.outputport.EventStoreOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.EventDocument;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.fasterxml.jackson.databind.ObjectMapper;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

/**
 * Service per la persistenza e la gestione dello stato degli eventi (EventDocument).
 * Implementa l'output port EventStoreOutputPort utilizzando l'adapter MongoDbAdapter.
 *
 * Responsabilità principali:
 * - Persistere un evento nella collezione Mongo "Events";
 * - Ricercare un evento tramite il suo cloudEventId;
 * - Aggiornare lo stato di un evento a PROCESSED o ERROR valorizzando i metadati di modifica.
 */
@Component
public class EventStoreService implements EventStoreOutputPort {

    private final MongoDbAdapter<EventDocument> mongoDbAdapter;

    private static final String COLLECTION_NAME = "Events";
    private static final String EVENT_ID_FIELD = "cloudEventId";
    private static final String MODIFICATION_USER = "EventStoreAdapter";
    private static final String ZOON_ENTITY_CREATED = "SinergiaEntityCreated";
    private static final String ZOON_ENTITY_UPDATED = "SinergiaEntityUpdated";

    // Il payload completo degli eventi e molto grande: per lo stato bastano questi campi.
    private static final String[] SYNC_STATUS_FIELDS = {"entityId", "type", "status", "cloudEventId",
            "errorMessage", "creationDate", "modificationDate", "data.entityName"};

    private static final Comparator<EventDocument> EVENT_ORDER =
            Comparator.comparing(EventDocument::getCreationDate, Comparator.nullsFirst(Date::compareTo))
                    .thenComparing(EventDocument::getId,
                            Comparator.nullsFirst(org.bson.types.ObjectId::compareTo));

    @Override
    public Map<String, EventDocument> findLatestSinergiaEntityEvents(
            Map<String, String> entityNamesById, String databaseName) {
        if (entityNamesById.isEmpty()) {
            return Map.of();
        }
        try {
            Map<String, EventDocument> byId = new HashMap<>();
            Map<String, EventDocument> byName = new HashMap<>();
            ObjectMapper mapper = new ObjectMapper();
            for (String type : List.of(ZOON_ENTITY_CREATED, ZOON_ENTITY_UPDATED)) {
                // Il payload completo degli eventi e molto grande: leggere solo i campi di stato.
                List<EventDocument> events = mongoDbAdapter.findDocumentListByFieldEqualsToProjected(
                        "type", type, databaseName, COLLECTION_NAME, EventDocument.class,
                        SYNC_STATUS_FIELDS);
                for (EventDocument event : events) {
                    if (event.getEntityId() != null && entityNamesById.containsKey(event.getEntityId())) {
                        byId.merge(event.getEntityId(), event, (a, b) -> EVENT_ORDER.compare(a, b) >= 0 ? a : b);
                    }
                    String name = mapper.valueToTree(event.getData()).path("entityName").asText(null);
                    if (name != null && entityNamesById.containsValue(name)) {
                        byName.merge(name, event, (a, b) -> EVENT_ORDER.compare(a, b) >= 0 ? a : b);
                    }
                }
            }
            Map<String, EventDocument> result = new HashMap<>();
            entityNamesById.forEach((id, name) -> {
                EventDocument latest = byId.get(id);
                if (latest == null) {
                    latest = byName.get(name);
                }
                if (latest != null) {
                    result.put(id, latest);
                }
            });
            return result;
        } catch (Exception e) {
            throw new TechnicalException("Technical error while finding entity sync events: "
                    + e.getMessage(), ERROR_FINDING_ZOON_EVENT_ERROR_CODE, e);
        }
    }

    /**
     * Costruttore del service di Event Store.
     *
     * @param mongoDbAdapter adapter per le operazioni CRUD su MongoDB per gli EventDocument
     */
    public EventStoreService(MongoDbAdapter<EventDocument> mongoDbAdapter) {
        this.mongoDbAdapter = mongoDbAdapter;
    }

    /**
     * Salva un evento nella collezione degli eventi del database indicato.
     *
     * @param event        evento da persistere
     * @param databaseName nome del database MongoDB
     * @throws TechnicalException in caso di errori tecnici durante il salvataggio
     */
    @Override
    public void persistEvent(EventDocument event, String databaseName) {
        try{
            mongoDbAdapter.save(event, databaseName, COLLECTION_NAME);
        }catch (Exception e) {
            throw new TechnicalException("Technical error while persisting event: " + e.getMessage(),ERROR_PERSISTING_ZOON_EVENT_ERROR_CODE, e);
        }
    }

    /**
     * Cerca un evento tramite il suo cloudEventId nel database indicato.
     *
     * @param eventId      identificativo del CloudEvent
     * @param databaseName nome del database MongoDB
     * @return Optional contenente l'EventDocument se trovato, altrimenti vuoto
     * @throws TechnicalException in caso di errori tecnici durante la ricerca
     */
    @Override
    public Optional<EventDocument> findEventByCloudEventId(String eventId, String databaseName) {

        try {
            Optional<EventDocument> eventDocument = mongoDbAdapter.findDocumentByFieldEqualsTo(EVENT_ID_FIELD, eventId, databaseName, COLLECTION_NAME, EventDocument.class);
            return eventDocument.map(document -> (EventDocument) document);
        } catch (Exception e) {
            throw new TechnicalException("Technical error while finding event by ID: " + e.getMessage(), ERROR_FINDING_ZOON_EVENT_ERROR_CODE, e);
        }
    }

    @Override
    public Optional<EventDocument> findLatestSinergiaEntityEvent(
            org.bson.types.ObjectId entityId, String entityName, String databaseName) {
        try {
            List<EventDocument> events = mongoDbAdapter.findDocumentListByFieldEqualsToProjected(
                    "entityId", entityId.toHexString(), databaseName, COLLECTION_NAME, EventDocument.class,
                    SYNC_STATUS_FIELDS);
            events = events.stream()
                    .filter(this::isSinergiaEntitySyncEvent)
                    .toList();
            // Before entity IDs were recorded explicitly, ObjectId was serialized into
            // a lossy JSON object. A unique entity name is the safe legacy lookup.
            if (events.isEmpty() && entityName != null) {
                events = mongoDbAdapter.findDocumentListByFieldEqualsToProjected(
                        "data.entityName", entityName, databaseName, COLLECTION_NAME, EventDocument.class,
                        SYNC_STATUS_FIELDS);
                events = events.stream()
                        .filter(this::isSinergiaEntitySyncEvent)
                        .toList();
            }
            return events.stream()
                    .max(Comparator.comparing(EventDocument::getCreationDate,
                                    Comparator.nullsFirst(Date::compareTo))
                            .thenComparing(EventDocument::getId,
                                    Comparator.nullsFirst(org.bson.types.ObjectId::compareTo)));
        } catch (Exception e) {
            throw new TechnicalException("Technical error while finding latest entity sync event: "
                    + e.getMessage(), ERROR_FINDING_ZOON_EVENT_ERROR_CODE, e);
        }
    }

    private boolean isSinergiaEntitySyncEvent(EventDocument event) {
        return ZOON_ENTITY_CREATED.equals(event.getType()) || ZOON_ENTITY_UPDATED.equals(event.getType());
    }

    @Override
    public Optional<EventDocument> claimSinergiaEntityEventForRetry(
            String eventId, String entityId, String databaseName) {
        Optional<EventDocument> optionalEvent = findEventByCloudEventId(eventId, databaseName);
        if (optionalEvent.isEmpty()) {
            return Optional.empty();
        }

        EventDocument event = optionalEvent.get();
        if (event.getStatus() != EventDocument.EventStatus.ERROR
                || !(ZOON_ENTITY_CREATED.equals(event.getType()) || ZOON_ENTITY_UPDATED.equals(event.getType()))) {
            return Optional.empty();
        }

        Date now = new Date();
        Map<String, Object> fieldsToUpdate = new HashMap<>();
        fieldsToUpdate.put("status", EventDocument.EventStatus.PENDING.name());
        fieldsToUpdate.put("modificationDate", now);
        fieldsToUpdate.put("modificationUser", MODIFICATION_USER);
        fieldsToUpdate.put("errorMessage", null);
        fieldsToUpdate.put("entityId", entityId);
        boolean claimed = mongoDbAdapter.updateFieldsIfFieldEqualsTo(
                event.getId(),
                "status",
                EventDocument.EventStatus.ERROR.name(),
                fieldsToUpdate,
                databaseName,
                COLLECTION_NAME
        );
        if (!claimed) {
            return Optional.empty();
        }

        event.setStatus(EventDocument.EventStatus.PENDING);
        event.setModificationDate(now);
        event.setModificationUser(MODIFICATION_USER);
        event.setErrorMessage(null);
        return Optional.of(event);
    }

    /**
     * Aggiorna lo stato di un evento a PROCESSED impostando utente e data di modifica.
     *
     * @param eventId      identificativo del CloudEvent da aggiornare
     * @param databaseName nome del database MongoDB
     * @throws ResourceNotFoundBusinessException se l'evento non viene trovato
     */
    @Override
    public void updateEventAsProcessed(String eventId, String databaseName) {

        Optional<EventDocument> optionalEvent = findEventByCloudEventId(eventId, databaseName);

        if (optionalEvent.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Event not found with ID: " + eventId, RESOURCE_ZOON_EVENT_NOT_FOUND_ERROR_CODE);
        }

        EventDocument event = optionalEvent.get();
        event.setModificationDate(new Date());
        event.setModificationUser(MODIFICATION_USER);
        event.setStatus(EventDocument.EventStatus.PROCESSED);
        event.setErrorMessage(null);
        mongoDbAdapter.update(event, databaseName, COLLECTION_NAME);

    }

    /**
     * Aggiorna lo stato di un evento a ERROR impostando utente e data di modifica.
     *
     * @param eventId      identificativo del CloudEvent da aggiornare
     * @param databaseName nome del database MongoDB
     * @throws ResourceNotFoundBusinessException se l'evento non viene trovato
     */
    @Override
    public void updateEventAsInError(String eventId, String databaseName) {
        updateEventAsInError(eventId, databaseName, null);
    }

    @Override
    public void updateEventAsInError(String eventId, String databaseName, String errorMessage) {
            Optional<EventDocument> optionalEvent = findEventByCloudEventId(eventId, databaseName);

            if (optionalEvent.isEmpty()) {
                throw new ResourceNotFoundBusinessException("Event not found with ID: " + eventId, RESOURCE_ZOON_EVENT_NOT_FOUND_ERROR_CODE);
            }

            EventDocument event = optionalEvent.get();
            event.setModificationDate(new Date());
            event.setModificationUser(MODIFICATION_USER);
            event.setStatus(EventDocument.EventStatus.ERROR);
            event.setErrorMessage(errorMessage);
            mongoDbAdapter.update(event, databaseName, COLLECTION_NAME);

    }
}
