package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Permission2Entity;

public class RegisterPermission2EntityEvent extends SinergiaEvent {
    public RegisterPermission2EntityEvent(Object source, Permission2Entity permission2Entity, String sourceUri, String type, String tenantId, String username) {
        super(source, permission2Entity, sourceUri, type, tenantId, username);
    }
}
