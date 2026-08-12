package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Action2Job;

public class RegisterAction2JobEvent extends ZoonEvent {
    public RegisterAction2JobEvent(Object source, Action2Job body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
