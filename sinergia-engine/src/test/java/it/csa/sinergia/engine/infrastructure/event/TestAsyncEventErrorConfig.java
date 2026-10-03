package it.csa.sinergia.engine.infrastructure.event;

import it.csa.sinergia.engine.application.outputport.SinergiaAsyncEventListener;
import it.csa.sinergia.engine.domain.event.TestRegisterUserEvent;
import it.csa.sinergia.engine.domain.service.EventStoreService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@TestConfiguration
@Slf4j
public class TestAsyncEventErrorConfig {

    @Bean(name = "exampleAsyncListenerErrorElaboration")
    public ExampleAsyncListener exampleAsyncListener(EventStoreService eventStoreService) {
        return new ExampleAsyncListener(eventStoreService);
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
                // Update the event status in the event store
                eventStoreService.updateEventAsInError(event.getCloudEvent().getId(), event.getTenantId());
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