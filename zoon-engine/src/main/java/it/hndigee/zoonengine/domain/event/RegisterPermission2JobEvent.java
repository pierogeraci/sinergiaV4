package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Permission2Job;

public class RegisterPermission2JobEvent extends ZoonEvent {
    public RegisterPermission2JobEvent(Object source, Permission2Job body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
