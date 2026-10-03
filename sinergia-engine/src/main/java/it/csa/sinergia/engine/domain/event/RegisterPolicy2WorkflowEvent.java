package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Policy2Workflow;

public class RegisterPolicy2WorkflowEvent extends SinergiaEvent {
    public RegisterPolicy2WorkflowEvent(Object source, Policy2Workflow body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
