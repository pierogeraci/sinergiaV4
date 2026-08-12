package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonPolicy;

public class RegisterZoonPolicyEvent extends ZoonEvent {
    public RegisterZoonPolicyEvent(Object source, ZoonPolicy zoonPolicy, String sourceUri, String type, String tenantId, String username) {
        super(source, zoonPolicy, sourceUri, type, tenantId, username);
    }
}
