package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.RoleModel;

public class ZoonRoleEvent extends ZoonEvent {
    public ZoonRoleEvent(Object source, RoleModel role, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, role, sourceUri, type, tenantId, currentUser);
    }
}
