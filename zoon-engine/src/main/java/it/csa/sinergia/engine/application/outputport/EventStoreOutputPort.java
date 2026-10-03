package it.csa.sinergia.engine.application.outputport;


import it.csa.sinergia.engine.infrastructure.persistence.entity.EventDocument;
import org.bson.types.ObjectId;

import java.util.Optional;
import java.util.Map;

public interface EventStoreOutputPort {

    void persistEvent(EventDocument event, String databaseName);

    Optional<EventDocument> findEventByCloudEventId(String eventId, String databaseName);

    Optional<EventDocument> findLatestZoonEntityEvent(ObjectId entityId, String entityName, String databaseName);

    Map<String, EventDocument> findLatestZoonEntityEvents(Map<String, String> entityNamesById, String databaseName);

    Optional<EventDocument> claimZoonEntityEventForRetry(String eventId, String entityId, String databaseName);

    void updateEventAsProcessed(String eventId, String databaseName);

    void updateEventAsInError(String eventId, String databaseName);

    void updateEventAsInError(String eventId, String databaseName, String errorMessage);
}
