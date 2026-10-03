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
import org.springframework.beans.factory.annotation.Qualifier;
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
@Import(TestAsyncEventErrorConfig.class)
public class AsyncEventErrorTest extends TestContainersManagerLight {

    private static final String DATABASE_NAME = "testdb";
    @Container
    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:8.0").withExposedPorts(27017);

    static {
        Startables.deepStart(Stream.of(mongoDBContainer)).join();
    }

    @Autowired
    private EventHandlerAdapter eventHandlerAdapter;

    @Autowired
    private EventStoreService eventStoreService;

    @Autowired
    @Qualifier("exampleAsyncListenerErrorElaboration")
    private TestAsyncEventErrorConfig.ExampleAsyncListener exampleAsyncListenerErrorElaboration;

    @DynamicPropertySource
    static void containersProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.host", mongoDBContainer::getHost);
        registry.add("spring.data.mongodb.port", () -> mongoDBContainer.getFirstMappedPort().toString());
        log.info("MongoDB host: {}:{}", mongoDBContainer.getHost(), mongoDBContainer.getFirstMappedPort().toString());
    }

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
    void elaborateAsyncEventWithError_shouldHaveErrorStatus() {

        TestRegisterUserEvent event = buildEvent();
        eventHandlerAdapter.publishAndPersist(event);

        // Assert: evento persistito
        Optional<EventDocument> persisted = eventStoreService.findEventByCloudEventId(event.getCloudEvent().getId(), event.getTenantId());
        assertTrue(persisted.isPresent());
        assertEquals(event.getUsername(), persisted.get().getCreationUser());

        // Wait per la lavorazione dei listener (che aggiorneranno lo status)
        Awaitility.await().atMost(Duration.ofSeconds(2)).until(() -> {
            Optional<EventDocument> updated = eventStoreService.findEventByCloudEventId(event.getCloudEvent().getId(), event.getTenantId());
            return updated.isPresent() && updated.get().getStatus() == EventDocument.EventStatus.ERROR;
        });
    }


}
