package it.csa.sinergia.engine.domain.event.listener;

import it.csa.sinergia.engine.application.outputport.EventStoreOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaEntityEvent;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.service.SinergiaEntityService;
import it.csa.sinergia.engine.domain.utils.ConstEvent;
import it.csa.sinergia.engine.infrastructure.event.EventHandlerAdapter;
import it.csa.sinergia.engine.infrastructure.mapper.EventMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.EventDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import it.csa.sinergia.engine.infrastructure.rest.adapter.RestTemplateService;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SinergiaEntityListenerSyncFailureTest {

    @Mock
    private RestTemplateService restTemplateService;
    @Mock
    private EventStoreOutputPort eventStore;
    @Mock
    private MongoDbOutputPort<SinergiaEntityDocument> entityMongo;
    @Mock
    private SinergiaEntityDocumentMapper entityMapper;
    @Mock
    private ConstEvent constEvent;
    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @Test
    void savedEntityEventIsMarkedAsFailedWhenEntityServiceRejectsIt() {
        ObjectId entityId = new ObjectId("000000000000000000000001");
        SinergiaEntity incomingEntity = new SinergiaEntity();
        incomingEntity.setId(entityId);
        incomingEntity.setEntityName("Fascicolo");
        incomingEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        SinergiaEntityDocument savedEntityDocument = new SinergiaEntityDocument();
        savedEntityDocument.setId(entityId);
        when(entityMongo.findById(eq(entityId), eq("tenant"), any(), eq(SinergiaEntityDocument.class)))
                .thenReturn(Optional.of(savedEntityDocument));
        when(entityMongo.save(any(), eq("tenant"), any())).thenReturn(savedEntityDocument);
        when(entityMapper.domainObj2OutputObject(any())).thenReturn(savedEntityDocument);
        when(entityMapper.outputObj2DomainObj(any())).thenReturn(incomingEntity);

        SinergiaEntityService entityService = new SinergiaEntityService(
                new EventHandlerAdapter(eventStore, applicationEventPublisher, new EventMapper()),
                entityMongo, null, null, null, null, null, null, null, null, null, null, null);
        ReflectionTestUtils.setField(entityService, "sinergiaEntityDocumentMapper", entityMapper);

        // The entity save succeeds first, then the event is stored as PENDING before
        // the asynchronous publisher hands it to the listener.
        SinergiaEntity savedEntity = entityService.simpleUpdate(incomingEntity, "tenant", "admin");
        assertThat(savedEntity).isNotNull();
        verify(entityMongo).save(any(), eq("tenant"), any());
        ArgumentCaptor<RegisterSinergiaEntityEvent> eventCaptor =
                ArgumentCaptor.forClass(RegisterSinergiaEntityEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        RegisterSinergiaEntityEvent event = eventCaptor.getValue();
        ArgumentCaptor<EventDocument> persistedEventCaptor = ArgumentCaptor.forClass(EventDocument.class);
        verify(eventStore).persistEvent(persistedEventCaptor.capture(), eq("tenant"));
        assertThat(persistedEventCaptor.getValue().getStatus())
                .isEqualTo(EventDocument.EventStatus.PENDING);
        assertThat(persistedEventCaptor.getValue().getEntityId()).isEqualTo(entityId.toHexString());
        assertThat(new String(event.getCloudEvent().getData().toBytes(), StandardCharsets.UTF_8))
                .contains("\"syncEntityId\":\"" + entityId.toHexString() + "\"");
        InOrder publishOrder = inOrder(eventStore, applicationEventPublisher);
        publishOrder.verify(eventStore).persistEvent(any(EventDocument.class), eq("tenant"));
        publishOrder.verify(applicationEventPublisher).publishEvent(event);

        when(constEvent.getUrlEntitySinergiaEntity()).thenReturn("http://entity/sinergia-entity/sync/entity/");
        when(restTemplateService.put(any(), anyMap(), any(), eq(Object.class)))
                .thenThrow(new IllegalStateException("entity service unavailable"));

        SinergiaEntityListener listener = new SinergiaEntityListener(restTemplateService, eventStore, constEvent);
        assertThrows(TechnicalException.class, () -> listener.onAsyncApplicationEvent(event));

        // The entity save has already produced and persisted this event before the
        // asynchronous listener calls zoon-entity; only the delivery status changes.
        verify(eventStore).updateEventAsInError(
                eq(event.getCloudEvent().getId()), eq("tenant"), eq("entity service unavailable"));
    }
}