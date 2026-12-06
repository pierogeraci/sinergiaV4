package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.EventDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventStoreServiceSyncRetryTest {

    private static final String DATABASE = "tenant";
    private static final ObjectId ENTITY_ID = new ObjectId("000000000000000000000001");

    @Mock
    private MongoDbAdapter<EventDocument> mongoDbAdapter;

    @Test
    void loadsMenuStatusesInTwoQueriesAndPrefersCurrentVersionOverLegacyName() {
        EventDocument legacy = event("legacy", "SinergiaEntityCreated",
                EventDocument.EventStatus.ERROR, new Date(3_000));
        legacy.setEntityId(null);
        legacy.setData(Map.of("entityName", "Fascicolo"));
        EventDocument current = event("current", "SinergiaEntityUpdated",
                EventDocument.EventStatus.PENDING, new Date(2_000));
        current.setEntityId(ENTITY_ID.toHexString());
        current.setData(Map.of("entityName", "Fascicolo"));
        when(mongoDbAdapter.findDocumentListByFieldEqualsToProjected(
                eq("type"), eq("SinergiaEntityCreated"), eq(DATABASE), eq("Events"), eq(EventDocument.class), any(String[].class)))
                .thenReturn(List.of(legacy));
        when(mongoDbAdapter.findDocumentListByFieldEqualsToProjected(
                eq("type"), eq("SinergiaEntityUpdated"), eq(DATABASE), eq("Events"), eq(EventDocument.class), any(String[].class)))
                .thenReturn(List.of(current));

        Map<String, EventDocument> result = new EventStoreService(mongoDbAdapter)
                .findLatestSinergiaEntityEvents(Map.of(ENTITY_ID.toHexString(), "Fascicolo",
                        "000000000000000000000002", "Altra"), DATABASE);

        assertThat(result).containsOnlyKeys(ENTITY_ID.toHexString());
        assertThat(result.get(ENTITY_ID.toHexString())).isSameAs(current);
    }

    @Test
    void findsNewestEntitySyncEventRatherThanAnOlderError() {
        EventDocument oldEvent = event("old-event", "SinergiaEntityUpdated", EventDocument.EventStatus.ERROR,
                new Date(1_000));
        EventDocument latestEvent = event("latest-event", "SinergiaEntityUpdated", EventDocument.EventStatus.PROCESSED,
                new Date(2_000));
        EventDocument unrelatedEvent = event("other-event", "SinergiaRoleUpdated", EventDocument.EventStatus.ERROR,
                new Date(3_000));
        when(mongoDbAdapter.findDocumentListByFieldEqualsToProjected(
                eq("entityId"), eq(ENTITY_ID.toHexString()), eq(DATABASE), eq("Events"), eq(EventDocument.class), any(String[].class)))
                .thenReturn(List.of(oldEvent, latestEvent, unrelatedEvent));

        Optional<EventDocument> result = new EventStoreService(mongoDbAdapter)
                .findLatestSinergiaEntityEvent(ENTITY_ID, "Fascicolo", DATABASE);

        assertThat(result).contains(latestEvent);
    }

    @Test
    void findsLegacyEventsByEntityNameWhenTheyHaveNoExplicitId() {
        EventDocument legacyEvent = event(
                "legacy-event", "SinergiaEntityUpdated", EventDocument.EventStatus.ERROR, new Date(1_000));
        legacyEvent.setEntityId(null);
        EventDocument unrelatedStatusEvent = event(
                "status-event", "SinergiaEntityStatusUpdated", EventDocument.EventStatus.ERROR, new Date(2_000));
        when(mongoDbAdapter.findDocumentListByFieldEqualsToProjected(
                eq("entityId"), eq(ENTITY_ID.toHexString()), eq(DATABASE), eq("Events"), eq(EventDocument.class), any(String[].class)))
                .thenReturn(List.of(unrelatedStatusEvent));
        when(mongoDbAdapter.findDocumentListByFieldEqualsToProjected(
                eq("data.entityName"), eq("Fascicolo"), eq(DATABASE), eq("Events"), eq(EventDocument.class), any(String[].class)))
                .thenReturn(List.of(legacyEvent));

        Optional<EventDocument> result = new EventStoreService(mongoDbAdapter)
                .findLatestSinergiaEntityEvent(ENTITY_ID, "Fascicolo", DATABASE);

        assertThat(result).contains(legacyEvent);
    }

    @Test
    void breaksCreationDateTiesUsingTheMongoInsertionId() {
        Date sameCreationDate = new Date(2_000);
        EventDocument olderEvent = event(
                "older-event", "SinergiaEntityUpdated", EventDocument.EventStatus.ERROR, sameCreationDate);
        olderEvent.setId(new ObjectId("000000000000000000000001"));
        EventDocument latestEvent = event(
                "latest-event", "SinergiaEntityUpdated", EventDocument.EventStatus.PROCESSED, sameCreationDate);
        latestEvent.setId(new ObjectId("000000000000000000000002"));
        when(mongoDbAdapter.findDocumentListByFieldEqualsToProjected(
                eq("entityId"), eq(ENTITY_ID.toHexString()), eq(DATABASE), eq("Events"), eq(EventDocument.class), any(String[].class)))
                .thenReturn(List.of(olderEvent, latestEvent));

        Optional<EventDocument> result = new EventStoreService(mongoDbAdapter)
                .findLatestSinergiaEntityEvent(ENTITY_ID, "Fascicolo", DATABASE);

        assertThat(result).contains(latestEvent);
    }

    @Test
    void claimsOnlyAnErrorEventAndClearsItsPreviousError() {
        EventDocument failedEvent = event(
                "failed-event", "SinergiaEntityUpdated", EventDocument.EventStatus.ERROR, new Date(1_000));
        failedEvent.setId(new ObjectId());
        failedEvent.setErrorMessage("old error");
        when(mongoDbAdapter.findDocumentByFieldEqualsTo(
                "cloudEventId", "failed-event", DATABASE, "Events", EventDocument.class))
                .thenReturn(Optional.of(failedEvent));
        when(mongoDbAdapter.updateFieldsIfFieldEqualsTo(
                eq(failedEvent.getId()), eq("status"), eq("ERROR"), anyMap(),
                eq(DATABASE), eq("Events"))).thenReturn(true);

        Optional<EventDocument> claimed = new EventStoreService(mongoDbAdapter)
                .claimSinergiaEntityEventForRetry("failed-event", ENTITY_ID.toHexString(), DATABASE);

        assertThat(claimed).isPresent();
        assertThat(claimed.get().getStatus()).isEqualTo(EventDocument.EventStatus.PENDING);
        assertThat(claimed.get().getErrorMessage()).isNull();
        verify(mongoDbAdapter).updateFieldsIfFieldEqualsTo(
                eq(failedEvent.getId()), eq("status"), eq("ERROR"), anyMap(),
                eq(DATABASE), eq("Events"));
    }

    private EventDocument event(String id, String type, EventDocument.EventStatus status, Date created) {
        EventDocument event = new EventDocument();
        event.setCloudEventId(id);
        event.setType(type);
        event.setEntityId(ENTITY_ID.toHexString());
        event.setStatus(status);
        event.setCreationDate(created);
        event.setData(Map.of("id", ENTITY_ID.toHexString()));
        return event;
    }
}