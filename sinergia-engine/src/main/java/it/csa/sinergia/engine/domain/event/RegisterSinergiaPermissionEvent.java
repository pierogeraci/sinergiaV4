package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.SinergiaPermission;

public class RegisterSinergiaPermissionEvent extends SinergiaEvent {
    public RegisterSinergiaPermissionEvent(Object source, SinergiaPermission body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
