package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;

public class RegisterSinergiaWorkflowEvent extends SinergiaEvent {
    public RegisterSinergiaWorkflowEvent(Object source, SinergiaWorkflow body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
