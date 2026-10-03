package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.RoleModel;

public class SinergiaRoleEvent extends SinergiaEvent {
    public SinergiaRoleEvent(Object source, RoleModel role, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, role, sourceUri, type, tenantId, currentUser);
    }
}
