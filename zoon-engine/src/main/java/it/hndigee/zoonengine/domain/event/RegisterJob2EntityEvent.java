package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Job2Entity;

public class RegisterJob2EntityEvent extends ZoonEvent {

    public RegisterJob2EntityEvent(Object source, Job2Entity body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
