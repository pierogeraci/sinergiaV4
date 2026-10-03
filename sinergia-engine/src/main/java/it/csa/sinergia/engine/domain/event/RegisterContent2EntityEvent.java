package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Content2Entity;

public class RegisterContent2EntityEvent extends SinergiaEvent {
    public RegisterContent2EntityEvent(Object source, Content2Entity body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
