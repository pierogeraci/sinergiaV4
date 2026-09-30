package it.hndigee.zoonengine.application.outputport;

import it.hndigee.zoonengine.domain.event.ZoonEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;

public interface ZoonAsyncEventListener<T extends ZoonEvent> {

    @Async
    @EventListener
    void onAsyncApplicationEvent(T event);

}
