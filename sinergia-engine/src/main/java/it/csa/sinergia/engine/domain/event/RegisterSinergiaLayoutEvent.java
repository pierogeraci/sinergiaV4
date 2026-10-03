package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaLayout;

public class RegisterSinergiaLayoutEvent extends SinergiaEvent {
    public RegisterSinergiaLayoutEvent(Object source, SinergiaLayout body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
