package it.csa.sinergia.engine.application.outputport;

import it.csa.sinergia.engine.domain.event.SinergiaEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;

public interface SinergiaAsyncEventListener<T extends SinergiaEvent> {

    @Async
    @EventListener
    void onAsyncApplicationEvent(T event);

}
