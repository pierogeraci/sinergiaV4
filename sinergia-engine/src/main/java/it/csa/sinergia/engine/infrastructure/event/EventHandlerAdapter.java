package it.csa.sinergia.engine.infrastructure.event;

import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.EventStoreOutputPort;
import it.csa.sinergia.engine.domain.event.SinergiaEvent;
import it.csa.sinergia.engine.infrastructure.mapper.EventMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.EventDocument;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
public class EventHandlerAdapter implements EventHandler {

    private final EventStoreOutputPort eventStoreAdapter;
    private final ApplicationEventPublisher events;
    private final EventMapper eventMapper;

    public EventHandlerAdapter(EventStoreOutputPort eventStoreAdapter, ApplicationEventPublisher events, EventMapper eventMapper) {
        this.eventStoreAdapter = eventStoreAdapter;
        this.events = events;
        this.eventMapper = eventMapper;
    }

    @Override
    public void publishEvent(SinergiaEvent event) {
        events.publishEvent(event);
    }

    @Override
    public void publishAndPersist(SinergiaEvent event) {

        EventDocument eventDocument = eventMapper.domainObj2OutputObject(event);
        eventDocument.setCreationDate(new Date());
        eventDocument.setCreationUser(event.getUsername());
        eventDocument.setStatus(EventDocument.EventStatus.PENDING);

        eventStoreAdapter.persistEvent(eventDocument, event.getTenantId());
        events.publishEvent(event);
    }

}
