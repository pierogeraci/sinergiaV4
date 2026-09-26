package it.hndigee.zoonengine.domain.event.listener;

import it.hndigee.zoonengine.application.outputport.EventStoreOutputPort;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.event.RegisterZoonEntityEvent;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.service.ZoonEntityService;
import it.hndigee.zoonengine.domain.utils.ConstEvent;
import it.hndigee.zoonengine.infrastructure.event.EventHandlerAdapter;
import it.hndigee.zoonengine.infrastructure.mapper.EventMapper;
import it.hndigee.zoonengine.infrastructure.mapper.ZoonEntityDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.EventDocument;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonEntityDocument;
import it.hndigee.zoonengine.infrastructure.rest.adapter.RestTemplateService;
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
class ZoonEntityListenerSyncFailureTest {

    @Mock
    private RestTemplateService restTemplateService;
    @Mock
    private EventStoreOutputPort eventStore;
    @Mock
    private MongoDbOutputPort<ZoonEntityDocument> entityMongo;
    @Mock
    private ZoonEntityDocumentMapper entityMapper;
    @Mock
    private ConstEvent constEvent;
    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @Test
    void savedEntityEventIsMarkedAsFailedWhenEntityServiceRejectsIt() {
        ObjectId entityId = new ObjectId("000000000000000000000001");
        ZoonEntity incomingEntity = new ZoonEntity();
        incomingEntity.setId(entityId);
        incomingEntity.setEntityName("Fascicolo");
        incomingEntity.setStatus(ZoonEntity.ZoonEntityStatus.DRAFT);
        ZoonEntityDocument savedEntityDocument = new ZoonEntityDocument();
        savedEntityDocument.setId(entityId);
        when(entityMongo.findById(eq(entityId), eq("tenant"), any(), eq(ZoonEntityDocument.class)))
                .thenReturn(Optional.of(savedEntityDocument));
        when(entityMongo.save(any(), eq("tenant"), any())).thenReturn(savedEntityDocument);
        when(entityMapper.domainObj2OutputObject(any())).thenReturn(savedEntityDocument);
        when(entityMapper.outputObj2DomainObj(any())).thenReturn(incomingEntity);

        ZoonEntityService entityService = new ZoonEntityService(
                new EventHandlerAdapter(eventStore, applicationEventPublisher, new EventMapper()),
                entityMongo, null, null, null, null, null, null, null, null, null, null, null);
        ReflectionTestUtils.setField(entityService, "zoonEntityDocumentMapper", entityMapper);

        // The entity save succeeds first, then the event is stored as PENDING before
        // the asynchronous publisher hands it to the listener.
        ZoonEntity savedEntity = entityService.simpleUpdate(incomingEntity, "tenant", "admin");
        assertThat(savedEntity).isNotNull();
        verify(entityMongo).save(any(), eq("tenant"), any());
        ArgumentCaptor<RegisterZoonEntityEvent> eventCaptor =
                ArgumentCaptor.forClass(RegisterZoonEntityEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        RegisterZoonEntityEvent event = eventCaptor.getValue();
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

        when(constEvent.getUrlEntityZoonEntity()).thenReturn("http://entity/zoon-entity/sync/entity/");
        when(restTemplateService.put(any(), anyMap(), any(), eq(Object.class)))
                .thenThrow(new IllegalStateException("entity service unavailable"));

        ZoonEntityListener listener = new ZoonEntityListener(restTemplateService, eventStore, constEvent);
        assertThrows(TechnicalException.class, () -> listener.onAsyncApplicationEvent(event));

        // The entity save has already produced and persisted this event before the
        // asynchronous listener calls zoon-entity; only the delivery status changes.
        verify(eventStore).updateEventAsInError(
                eq(event.getCloudEvent().getId()), eq("tenant"), eq("entity service unavailable"));
    }
}