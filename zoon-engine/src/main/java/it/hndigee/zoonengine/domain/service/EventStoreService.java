package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.outputport.EventStoreOutputPort;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import it.hndigee.zoonengine.infrastructure.persistence.MongoDbAdapter;
import it.hndigee.zoonengine.infrastructure.persistence.entity.EventDocument;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Optional;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.*;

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

            Optional<EventDocument> optionalEvent = findEventByCloudEventId(eventId, databaseName);

            if (optionalEvent.isEmpty()) {
                throw new ResourceNotFoundBusinessException("Event not found with ID: " + eventId, RESOURCE_ZOON_EVENT_NOT_FOUND_ERROR_CODE);
            }

            EventDocument event = optionalEvent.get();
            event.setModificationDate(new Date());
            event.setModificationUser(MODIFICATION_USER);
            event.setStatus(EventDocument.EventStatus.ERROR);
            mongoDbAdapter.update(event, databaseName, COLLECTION_NAME);

    }
}
