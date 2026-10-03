package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaApplicationRole;

public class RegisterSinergiaApplicationRoleEvent extends SinergiaEvent {

    public RegisterSinergiaApplicationRoleEvent(Object source, SinergiaApplicationRole body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
