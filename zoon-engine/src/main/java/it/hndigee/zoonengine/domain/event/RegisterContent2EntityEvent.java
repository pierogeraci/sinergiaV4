package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Content2Entity;

public class RegisterContent2EntityEvent extends ZoonEvent {
    public RegisterContent2EntityEvent(Object source, Content2Entity body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
