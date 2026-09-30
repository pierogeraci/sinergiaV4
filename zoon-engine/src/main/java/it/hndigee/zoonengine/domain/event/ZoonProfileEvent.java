package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.RoleModel;
import it.hndigee.zoonengine.domain.model.ZoonProfileModel;

public class ZoonProfileEvent extends ZoonEvent {
    public ZoonProfileEvent(Object source, ZoonProfileModel role, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, role, sourceUri, type, tenantId, currentUser);
    }
}
