package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;

public class RegisterSinergiaStructuredPropertyEvent extends SinergiaEvent {
    public RegisterSinergiaStructuredPropertyEvent(Object source, SinergiaStructuredProperty body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
