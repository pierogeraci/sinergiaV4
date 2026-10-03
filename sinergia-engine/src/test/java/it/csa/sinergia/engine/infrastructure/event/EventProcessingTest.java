package it.csa.sinergia.engine.infrastructure.event;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.domain.event.TestRegisterUserEvent;
import it.csa.sinergia.engine.domain.model.User;
import it.csa.sinergia.engine.domain.service.EventStoreService;
import it.csa.sinergia.engine.infrastructure.persistence.entity.EventDocument;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.time.Duration;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Slf4j
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Import(TestEventListenerConfig.class)
public class EventProcessingTest extends TestContainersManagerLight {

    private static final String DATABASE_NAME = "testdb";

    @Autowired
    private EventHandlerAdapter eventHandlerAdapter;

    @Autowired
    private EventStoreService eventStoreService;

    @Autowired
    private TestEventListenerConfig.ExampleSyncListener syncListener;

    @Autowired
    private TestEventListenerConfig.ExampleAsyncListener asyncListener;

    private TestRegisterUserEvent buildEvent() {

        User user = buildUser();
        return new TestRegisterUserEvent(this, user, "test", "TestRegisterUserEvent", "zoon", "test-user");}

    private User buildUser() {
        User user = new User();
        user.setId(UUID.randomUUID().toString());
        user.setName("Test User");
        user.setSecondName("Second Name");
        user.setEmail("test@hndigee.it");
        user.setRegistrationDate(new Date());
        return user;
    }



    @Test
    void publishEvent_shouldNotifyAllListeners() {
        // Arrange
        TestRegisterUserEvent event = buildEvent();

        // Act
        eventHandlerAdapter.publishEvent(event);

        // Assert
        assertTrue(syncListener.hasReceived(event));
        Awaitility.await().atMost(Duration.ofSeconds(2)).until(() -> asyncListener.hasReceived(event));
    }

    @Test
    void publishAndPersist_shouldPersistAndNotifyListeners() {
        // Arrange
        TestRegisterUserEvent event = buildEvent();

        // Act
        eventHandlerAdapter.publishAndPersist(event);

        // Assert: evento salvato su Mongo
        Optional<EventDocument> persisted = eventStoreService.findEventByCloudEventId(event.getCloudEvent().getId(), event.getTenantId());
        assertTrue(persisted.isPresent(), "L'evento deve essere persistito su MongoDB");
        assertEquals(event.getUsername(), persisted.get().getCreationUser());

        // Assert: listener sincrono
        assertTrue(syncListener.hasReceived(event), "Il listener sincrono deve ricevere l'evento");

        // Assert: listener asincrono
        Awaitility.await().atMost(Duration.ofSeconds(2)).until(() -> asyncListener.hasReceived(event));
    }

    @Test
    void publishAndPersist_shouldHandleMultipleEvents() {
        for (int i = 0; i < 5; i++) {
            TestRegisterUserEvent event = buildEvent();

            eventHandlerAdapter.publishAndPersist(event);

            Optional<EventDocument> persisted = eventStoreService.findEventByCloudEventId(event.getCloudEvent().getId(), event.getTenantId());
            assertTrue(persisted.isPresent());

            assertTrue(syncListener.hasReceived(event));
            Awaitility.await().atMost(Duration.ofSeconds(2)).until(() -> asyncListener.hasReceived(event));
            syncListener.reset();
            asyncListener.reset();
        }
    }
}
