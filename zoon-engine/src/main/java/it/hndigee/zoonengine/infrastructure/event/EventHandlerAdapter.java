package it.hndigee.zoonengine.infrastructure.event;

import it.hndigee.zoonengine.application.outputport.EventHandler;
import it.hndigee.zoonengine.application.outputport.EventStoreOutputPort;
import it.hndigee.zoonengine.domain.event.ZoonEvent;
import it.hndigee.zoonengine.infrastructure.mapper.EventMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.EventDocument;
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
    public void publishEvent(ZoonEvent event) {
        events.publishEvent(event);
    }

    @Override
    public void publishAndPersist(ZoonEvent event) {

        EventDocument eventDocument = eventMapper.domainObj2OutputObject(event);
        eventDocument.setCreationDate(new Date());
        eventDocument.setCreationUser(event.getUsername());
        eventDocument.setStatus(EventDocument.EventStatus.PENDING);

        eventStoreAdapter.persistEvent(eventDocument, event.getTenantId());
        events.publishEvent(event);
    }

}
