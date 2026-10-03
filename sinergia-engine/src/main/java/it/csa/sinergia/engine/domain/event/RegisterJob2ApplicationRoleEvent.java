package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Job2ApplicationRole;

public class RegisterJob2ApplicationRoleEvent extends SinergiaEvent {

    public RegisterJob2ApplicationRoleEvent(Object source, Job2ApplicationRole body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
