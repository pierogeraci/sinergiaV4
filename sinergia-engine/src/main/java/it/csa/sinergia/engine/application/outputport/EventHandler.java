package it.csa.sinergia.engine.application.outputport;


import it.csa.sinergia.engine.domain.event.SinergiaEvent;

public interface EventHandler {

    void publishEvent(SinergiaEvent event);

    void publishAndPersist(SinergiaEvent event);

}
