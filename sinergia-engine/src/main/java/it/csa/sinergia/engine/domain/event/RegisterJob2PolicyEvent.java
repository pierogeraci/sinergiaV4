package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Job2Policy;

public class RegisterJob2PolicyEvent extends SinergiaEvent {
    public RegisterJob2PolicyEvent(Object source, Job2Policy job2Policy, String sourceUri, String type, String tenantId, String username) {
        super(source, job2Policy, sourceUri, type, tenantId, username);
    }
}
