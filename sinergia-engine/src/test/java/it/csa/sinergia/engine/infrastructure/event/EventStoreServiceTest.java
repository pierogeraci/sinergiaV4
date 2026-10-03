package it.csa.sinergia.engine.infrastructure.event;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.service.EventStoreService;

import it.csa.sinergia.engine.infrastructure.persistence.entity.EventDocument;

import lombok.extern.slf4j.Slf4j;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.lifecycle.Startables;

import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class EventStoreServiceTest  extends TestContainersManagerLight {

    private static final String DATABASE_NAME = "testdb";

    @Autowired
    private EventStoreService eventStoreService;

    @Test
    public void persistEvent_and_findEventByCloudEventId_shouldWork() {
        // Arrange
        EventDocument doc = new EventDocument();
        String eventId = UUID.randomUUID().toString();
        doc.setCloudEventId(eventId);
        doc.setCreationUser("user-store");
        doc.setCreationDate(new Date());
        doc.setStatus(EventDocument.EventStatus.PENDING);

        // Act
        eventStoreService.persistEvent(doc, DATABASE_NAME);

        // Assert
        Optional<EventDocument> found = eventStoreService.findEventByCloudEventId(eventId, DATABASE_NAME);
        assertTrue(found.isPresent());
        assertEquals(eventId, found.get().getCloudEventId());
        assertEquals("user-store", found.get().getCreationUser());
        assertEquals(EventDocument.EventStatus.PENDING, found.get().getStatus());
    }

    @Test
    void findEventByCloudEventId_shouldReturnEmptyIfNotExists() {
        // Act
        Optional<EventDocument> notFound = eventStoreService.findEventByCloudEventId("not-existent-id", DATABASE_NAME);
        // Assert
        assertTrue(notFound.isEmpty());
    }

    @Test
    void updateEventAsProcessed_shouldUpdateStatusAndUser() {
        // Arrange
        EventDocument doc = new EventDocument();
        String eventId = UUID.randomUUID().toString();
        doc.setCloudEventId(eventId);
        doc.setCreationUser("user-store");
        doc.setCreationDate(new Date());
        doc.setStatus(EventDocument.EventStatus.PENDING);

        eventStoreService.persistEvent(doc, DATABASE_NAME);

        // Act
        eventStoreService.updateEventAsProcessed(eventId, DATABASE_NAME);

        // Assert
        Optional<EventDocument> updated = eventStoreService.findEventByCloudEventId(eventId, DATABASE_NAME);
        assertTrue(updated.isPresent());
        assertEquals(EventDocument.EventStatus.PROCESSED, updated.get().getStatus());
        assertNotEquals(EventDocument.EventStatus.PENDING, updated.get().getStatus());
        assertNotEquals(EventDocument.EventStatus.ERROR, updated.get().getStatus());

        assertEquals("EventStoreAdapter", updated.get().getModificationUser());
        assertNotNull(updated.get().getModificationDate());
    }

    @Test
    void updateEventAsInError_shouldUpdateStatusAndUser() {
        // Arrange
        EventDocument doc = new EventDocument();
        String eventId = UUID.randomUUID().toString();
        doc.setCloudEventId(eventId);
        doc.setCreationUser("user-store");
        doc.setCreationDate(new Date());
        doc.setStatus(EventDocument.EventStatus.PENDING);

        eventStoreService.persistEvent(doc, DATABASE_NAME);

        // Act
        eventStoreService.updateEventAsInError(eventId, DATABASE_NAME);

        // Assert
        Optional<EventDocument> updated = eventStoreService.findEventByCloudEventId(eventId, DATABASE_NAME);
        assertTrue(updated.isPresent());
        assertEquals(EventDocument.EventStatus.ERROR, updated.get().getStatus());
        assertNotEquals(EventDocument.EventStatus.PENDING, updated.get().getStatus());
        assertNotEquals(EventDocument.EventStatus.PROCESSED, updated.get().getStatus());
        assertEquals("EventStoreAdapter", updated.get().getModificationUser());
        assertNotNull(updated.get().getModificationDate());
    }

    @Test
    void updateEventAsProcessed_shouldThrowIfEventNotFound() {
        // Act + Assert
        ResourceNotFoundBusinessException ex = assertThrows(ResourceNotFoundBusinessException.class, () ->
                eventStoreService.updateEventAsProcessed("not-existent-id", DATABASE_NAME)
        );
        assertTrue(ex.getMessage().contains("Event not found"));
    }

    @Test
    void updateEventAsInError_shouldThrowIfEventNotFound() {
        // Act + Assert
        ResourceNotFoundBusinessException ex = assertThrows(ResourceNotFoundBusinessException.class, () ->
                eventStoreService.updateEventAsInError("not-existent-id", DATABASE_NAME)
        );
        assertTrue(ex.getMessage().contains("Event not found"));
    }
}
