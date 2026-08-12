package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Workflow2Entity;

public class RegisterWorkflow2EntityEvent extends ZoonEvent {

    public RegisterWorkflow2EntityEvent(Object source, Workflow2Entity workflow2Entity, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, workflow2Entity, sourceUri, type, tenantId, currentUser);
    }
}
