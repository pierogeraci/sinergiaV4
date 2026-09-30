package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonLayout;

public class RegisterZoonLayoutEvent extends ZoonEvent {
    public RegisterZoonLayoutEvent(Object source, ZoonLayout body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
