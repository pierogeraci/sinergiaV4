package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Layout2Entity;

public class RegisterLayout2EntityEvent extends ZoonEvent {
    public RegisterLayout2EntityEvent(Object source, Layout2Entity body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
