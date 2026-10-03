package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Permission2Job;

public class RegisterPermission2JobEvent extends SinergiaEvent {
    public RegisterPermission2JobEvent(Object source, Permission2Job body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
