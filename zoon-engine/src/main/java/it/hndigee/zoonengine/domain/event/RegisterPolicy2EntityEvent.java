package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Policy2Entity;

public class RegisterPolicy2EntityEvent extends ZoonEvent {
    public RegisterPolicy2EntityEvent(Object source, Policy2Entity policy2Entity, String sourceUri, String type, String tenantId, String username) {
        super(source, policy2Entity, sourceUri, type, tenantId, username);
    }
}
