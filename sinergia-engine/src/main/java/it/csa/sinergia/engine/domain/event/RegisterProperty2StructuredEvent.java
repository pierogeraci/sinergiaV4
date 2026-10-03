package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Property2Structured;

public class RegisterProperty2StructuredEvent extends SinergiaEvent {
    public RegisterProperty2StructuredEvent(Object source, Property2Structured body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
