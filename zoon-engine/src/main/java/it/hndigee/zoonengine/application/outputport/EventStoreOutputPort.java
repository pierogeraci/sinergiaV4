package it.hndigee.zoonengine.application.outputport;


import it.hndigee.zoonengine.infrastructure.persistence.entity.EventDocument;

import java.util.Optional;

public interface EventStoreOutputPort {

    void persistEvent(EventDocument event, String databaseName);

    Optional<EventDocument> findEventByCloudEventId(String eventId, String databaseName);

    void updateEventAsProcessed(String eventId, String databaseName);

    void updateEventAsInError(String eventId, String databaseName);
}
