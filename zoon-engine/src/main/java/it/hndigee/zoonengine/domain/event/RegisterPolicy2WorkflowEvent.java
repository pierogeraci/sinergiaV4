package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Policy2Workflow;

public class RegisterPolicy2WorkflowEvent extends ZoonEvent {
    public RegisterPolicy2WorkflowEvent(Object source, Policy2Workflow body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
