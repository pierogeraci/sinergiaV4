package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Permission2Entity;

public class RegisterPermission2EntityEvent extends ZoonEvent {
    public RegisterPermission2EntityEvent(Object source, Permission2Entity permission2Entity, String sourceUri, String type, String tenantId, String username) {
        super(source, permission2Entity, sourceUri, type, tenantId, username);
    }
}
