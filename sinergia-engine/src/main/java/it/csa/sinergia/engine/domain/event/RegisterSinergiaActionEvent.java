package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaAction;

public class RegisterSinergiaActionEvent extends SinergiaEvent {
    public RegisterSinergiaActionEvent(Object source, SinergiaAction zoonAction, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, zoonAction, sourceUri, type, tenantId, currentUser);
    }
}
