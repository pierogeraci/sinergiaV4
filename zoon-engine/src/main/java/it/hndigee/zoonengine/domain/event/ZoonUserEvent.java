package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.UserModel;

public class ZoonUserEvent extends ZoonEvent {
    public ZoonUserEvent(Object source, UserModel user, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, user, sourceUri, type, tenantId, currentUser);
    }
}
