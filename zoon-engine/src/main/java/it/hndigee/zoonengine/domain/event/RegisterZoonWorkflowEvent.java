package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonWorkflow;

public class RegisterZoonWorkflowEvent extends ZoonEvent {
    public RegisterZoonWorkflowEvent(Object source, ZoonWorkflow body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
