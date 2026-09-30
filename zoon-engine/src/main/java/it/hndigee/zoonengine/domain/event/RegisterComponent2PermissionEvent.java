package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Component2Permission;

public class RegisterComponent2PermissionEvent extends ZoonEvent {
    public RegisterComponent2PermissionEvent(Object source, Component2Permission component2Permission, String sourceUri, String type, String tenantId, String username) {
        super(source, component2Permission, sourceUri, type, tenantId, username);
    }
}
