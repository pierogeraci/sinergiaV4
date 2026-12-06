package it.csa.sinergia.engine.application.outputport;


import it.csa.sinergia.engine.domain.event.SinergiaEvent;
import org.springframework.context.event.EventListener;

public interface SinergiaSyncEventListener<T extends SinergiaEvent> {

    @EventListener
    void onApplicationEvent(T event) throws InterruptedException;

}
