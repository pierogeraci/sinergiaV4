package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Action2Entity;

public class RegisterAction2EntityEvent extends ZoonEvent {

    public RegisterAction2EntityEvent(Object source, Action2Entity action2Entity, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, action2Entity, sourceUri, type, tenantId, currentUser);
    }
}
