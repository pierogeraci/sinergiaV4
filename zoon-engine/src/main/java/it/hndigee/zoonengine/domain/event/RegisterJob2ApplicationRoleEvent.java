package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Job2ApplicationRole;

public class RegisterJob2ApplicationRoleEvent extends ZoonEvent {

    public RegisterJob2ApplicationRoleEvent(Object source, Job2ApplicationRole body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
