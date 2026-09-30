package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonProperty;

public class RegisterZoonPropertyEvent extends ZoonEvent {
    public RegisterZoonPropertyEvent(Object source, ZoonProperty zoonProperty, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, zoonProperty, sourceUri, type, tenantId, currentUser);
    }
}
