package it.csa.sinergia.engine.infrastructure.event;

import it.csa.sinergia.engine.application.outputport.SinergiaAsyncEventListener;
import it.csa.sinergia.engine.application.outputport.SinergiaSyncEventListener;
import it.csa.sinergia.engine.domain.event.TestRegisterUserEvent;
import it.csa.sinergia.engine.domain.service.EventStoreService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@TestConfiguration
@Slf4j
public class TestEventListenerConfig {

    @Bean(name = "exampleSyncListenerNoElaboration")
    public ExampleSyncListener exampleSyncListener(EventStoreService eventStoreService) {
        return new ExampleSyncListener(eventStoreService);
    }

    @Bean(name = "exampleAsyncListenerNoElaboration")
    public ExampleAsyncListener exampleAsyncListener(EventStoreService eventStoreService) {
        return new ExampleAsyncListener(eventStoreService);
    }

    // Listener sincrono di test
    public static class ExampleSyncListener implements SinergiaSyncEventListener<TestRegisterUserEvent> {
        private final List<TestRegisterUserEvent> received = new CopyOnWriteArrayList<>();
        private final EventStoreService eventStoreService;

        public ExampleSyncListener(EventStoreService eventStoreService) {
            this.eventStoreService = eventStoreService;
        }

        @Override
        public void onApplicationEvent(TestRegisterUserEvent event) {
            log.info("****onApplicationEvent***** Received event: {}", event.getCloudEvent().getId());
            received.add(event);
        }

        public boolean hasReceived(TestRegisterUserEvent event) {
            return received.stream().anyMatch(e -> e.getCloudEvent().getId().equals(event.getCloudEvent().getId()));
        }
        public List<TestRegisterUserEvent> getReceivedEvents() {
            return received;
        }
        public void reset() {
            received.clear();
        }
    }

    // Listener asincrono di test
    public static class ExampleAsyncListener implements SinergiaAsyncEventListener<TestRegisterUserEvent> {
        private final List<TestRegisterUserEvent> received = new CopyOnWriteArrayList<>();
        private final EventStoreService eventStoreService;

        public ExampleAsyncListener(EventStoreService eventStoreService) {
            this.eventStoreService = eventStoreService;
        }

        @Override
        public void onAsyncApplicationEvent(TestRegisterUserEvent event) {
            log.info("****onAsyncApplicationEvent***** Received event: {}", event.getCloudEvent().getId());
            received.add(event);
            // Simulate processing on error
            try{
                throw new RuntimeException("Simulated processing error");
            }catch (Exception e) {
                log.error("Error processing event: {}", event.getCloudEvent().getId(), e);
            }
        }
        public boolean hasReceived(TestRegisterUserEvent event) {
            return received.stream().anyMatch(e -> e.getCloudEvent().getId().equals(event.getCloudEvent().getId()));
        }
        public List<TestRegisterUserEvent> getReceivedEvents() {
            return received;
        }
        public void reset() {
            received.clear();
        }
    }
}