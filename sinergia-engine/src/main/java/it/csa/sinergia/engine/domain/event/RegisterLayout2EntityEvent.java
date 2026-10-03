package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Layout2Entity;

public class RegisterLayout2EntityEvent extends SinergiaEvent {
    public RegisterLayout2EntityEvent(Object source, Layout2Entity body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
