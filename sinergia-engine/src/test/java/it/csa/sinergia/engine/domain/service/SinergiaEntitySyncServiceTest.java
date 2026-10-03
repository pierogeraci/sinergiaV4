package it.csa.sinergia.engine.domain.service;

import io.cloudevents.CloudEvent;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.EventStoreOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaEntityEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.infrastructure.persistence.entity.EventDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.SinergiaEntitySyncStatusDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SinergiaEntitySyncServiceTest {

    private static final ObjectId ENTITY_ID = new ObjectId("000000000000000000000001");
    private static final String TENANT_ID = "tenant";
    private static final String EVENT_ID = "entity-sync-event";

    @Mock
    private EventStoreOutputPort eventStore;
    @Mock
    private EventHandler eventHandler;

    private SinergiaEntitySyncService service;

    @BeforeEach
    void setUp() {
        service = new SinergiaEntitySyncService(eventStore, eventHandler);
    }

    @Test
    void getStatusExposesFailureAndMessageForTheCurrentEntityVersion() {
        EventDocument failedEvent = entityEvent(EventDocument.EventStatus.ERROR);
        failedEvent.setErrorMessage("entity service unavailable");
        failedEvent.setModificationDate(new Date());
        when(eventStore.findLatestSinergiaEntityEvent(ENTITY_ID, "Fascicolo", TENANT_ID))
                .thenReturn(Optional.of(failedEvent));

        SinergiaEntitySyncStatusDTO status = service.getStatus(ENTITY_ID, "Fascicolo", TENANT_ID);

        assertThat(status.status()).isEqualTo("ERROR");
        assertThat(status.eventId()).isEqualTo(EVENT_ID);
        assertThat(status.errorMessage()).isEqualTo("entity service unavailable");
        assertThat(status.lastAttemptDate()).isEqualTo(failedEvent.getModificationDate());
    }

    @Test
    void retryRepublishesTheStoredEventWithoutCreatingAnotherEntityVersion() {
        EventDocument failedEvent = entityEvent(EventDocument.EventStatus.ERROR);
        EventDocument claimedEvent = entityEvent(EventDocument.EventStatus.PENDING);
        when(eventStore.findLatestSinergiaEntityEvent(ENTITY_ID, "Fascicolo", TENANT_ID))
                .thenReturn(Optional.of(failedEvent));
        when(eventStore.claimSinergiaEntityEventForRetry(EVENT_ID, ENTITY_ID.toHexString(), TENANT_ID))
                .thenReturn(Optional.of(claimedEvent));

        SinergiaEntitySyncStatusDTO status = service.retry(ENTITY_ID, "Fascicolo", TENANT_ID, "admin");

        ArgumentCaptor<RegisterSinergiaEntityEvent> eventCaptor =
                ArgumentCaptor.forClass(RegisterSinergiaEntityEvent.class);
        verify(eventHandler).publishEvent(eventCaptor.capture());
        CloudEvent replayedCloudEvent = eventCaptor.getValue().getCloudEvent();
        assertThat(replayedCloudEvent.getId()).isEqualTo(EVENT_ID);
        assertThat(replayedCloudEvent.getType()).isEqualTo("SinergiaEntityUpdated");
        assertThat(new String(replayedCloudEvent.getData().toBytes(), StandardCharsets.UTF_8))
                .contains(ENTITY_ID.toHexString());
        assertThat(eventCaptor.getValue().getEntityId()).isEqualTo(ENTITY_ID.toHexString());
        assertThat(status.status()).isEqualTo("PENDING");
        assertThat(status.eventId()).isEqualTo(EVENT_ID);
        verify(eventStore).claimSinergiaEntityEventForRetry(EVENT_ID, ENTITY_ID.toHexString(), TENANT_ID);
    }

    @Test
    void retryRejectsAnEventWhichIsNoLongerFailed() {
        EventDocument processedEvent = entityEvent(EventDocument.EventStatus.PROCESSED);
        when(eventStore.findLatestSinergiaEntityEvent(ENTITY_ID, "Fascicolo", TENANT_ID))
                .thenReturn(Optional.of(processedEvent));

        assertThrows(BusinessRuleViolationException.class,
                () -> service.retry(ENTITY_ID, "Fascicolo", TENANT_ID, "admin"));

        verify(eventStore, never()).claimSinergiaEntityEventForRetry(any(), any(), any());
        verify(eventHandler, never()).publishEvent(any());
    }

    private EventDocument entityEvent(EventDocument.EventStatus status) {
        EventDocument event = new EventDocument();
        event.setId(new ObjectId());
        event.setCloudEventId(EVENT_ID);
        event.setTenantId(TENANT_ID);
        event.setType("SinergiaEntityUpdated");
        event.setEntityId(ENTITY_ID.toHexString());
        event.setStatus(status);
        event.setCreationDate(new Date());
        event.setCreationUser("admin");
        event.setData(Map.of("id", ENTITY_ID.toHexString(), "entityName", "Fascicolo"));
        return event;
    }
}