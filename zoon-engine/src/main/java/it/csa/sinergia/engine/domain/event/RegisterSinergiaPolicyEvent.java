package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaPolicy;

public class RegisterSinergiaPolicyEvent extends SinergiaEvent {
    public RegisterSinergiaPolicyEvent(Object source, SinergiaPolicy zoonPolicy, String sourceUri, String type, String tenantId, String username) {
        super(source, zoonPolicy, sourceUri, type, tenantId, username);
    }
}
