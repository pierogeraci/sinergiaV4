package it.hndigee.zoonengine.application.outputport;


import it.hndigee.zoonengine.domain.event.ZoonEvent;
import org.springframework.context.event.EventListener;

public interface ZoonSyncEventListener<T extends ZoonEvent> {

    @EventListener
    void onApplicationEvent(T event) throws InterruptedException;

}
