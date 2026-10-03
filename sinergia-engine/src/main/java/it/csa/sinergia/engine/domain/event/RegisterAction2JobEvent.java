package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Action2Job;

public class RegisterAction2JobEvent extends SinergiaEvent {
    public RegisterAction2JobEvent(Object source, Action2Job body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
