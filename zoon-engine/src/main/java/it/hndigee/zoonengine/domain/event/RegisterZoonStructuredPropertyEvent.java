package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonStructuredProperty;

public class RegisterZoonStructuredPropertyEvent extends ZoonEvent {
    public RegisterZoonStructuredPropertyEvent(Object source, ZoonStructuredProperty body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
