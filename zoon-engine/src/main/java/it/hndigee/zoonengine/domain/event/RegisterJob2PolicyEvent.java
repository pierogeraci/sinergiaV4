package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Job2Policy;

public class RegisterJob2PolicyEvent extends ZoonEvent {
    public RegisterJob2PolicyEvent(Object source, Job2Policy job2Policy, String sourceUri, String type, String tenantId, String username) {
        super(source, job2Policy, sourceUri, type, tenantId, username);
    }
}
