package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.ZoonPermission;

public class RegisterZoonPermissionEvent extends ZoonEvent {
    public RegisterZoonPermissionEvent(Object source, ZoonPermission body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
