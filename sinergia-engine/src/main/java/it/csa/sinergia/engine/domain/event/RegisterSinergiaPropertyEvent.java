package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaProperty;

public class RegisterSinergiaPropertyEvent extends SinergiaEvent {
    public RegisterSinergiaPropertyEvent(Object source, SinergiaProperty zoonProperty, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, zoonProperty, sourceUri, type, tenantId, currentUser);
    }
}
