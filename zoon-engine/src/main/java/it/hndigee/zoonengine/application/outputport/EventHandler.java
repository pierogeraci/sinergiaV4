package it.hndigee.zoonengine.application.outputport;


import it.hndigee.zoonengine.domain.event.ZoonEvent;

public interface EventHandler {

    void publishEvent(ZoonEvent event);

    void publishAndPersist(ZoonEvent event);

}
