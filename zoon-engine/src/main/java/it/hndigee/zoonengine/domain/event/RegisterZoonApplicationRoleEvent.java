package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonApplicationRole;

public class RegisterZoonApplicationRoleEvent extends ZoonEvent {

    public RegisterZoonApplicationRoleEvent(Object source, ZoonApplicationRole body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
