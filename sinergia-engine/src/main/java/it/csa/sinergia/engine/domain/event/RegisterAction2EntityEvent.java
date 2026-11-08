package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Action2Entity;

public class RegisterAction2EntityEvent extends SinergiaEvent {

    public RegisterAction2EntityEvent(Object source, Action2Entity action2Entity, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, action2Entity, sourceUri, type, tenantId, currentUser);
    }
}
