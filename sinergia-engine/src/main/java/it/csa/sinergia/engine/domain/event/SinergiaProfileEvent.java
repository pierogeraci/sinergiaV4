package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;

public class SinergiaProfileEvent extends SinergiaEvent {
    public SinergiaProfileEvent(Object source, SinergiaProfileModel role, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, role, sourceUri, type, tenantId, currentUser);
    }
}
