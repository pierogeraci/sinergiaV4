package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonAction;

public class RegisterZoonActionEvent extends ZoonEvent {
    public RegisterZoonActionEvent(Object source, ZoonAction zoonAction, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, zoonAction, sourceUri, type, tenantId, currentUser);
    }
}
