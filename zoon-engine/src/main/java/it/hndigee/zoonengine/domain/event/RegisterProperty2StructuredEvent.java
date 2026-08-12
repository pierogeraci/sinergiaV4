package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Property2Structured;

public class RegisterProperty2StructuredEvent extends ZoonEvent {
    public RegisterProperty2StructuredEvent(Object source, Property2Structured body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
