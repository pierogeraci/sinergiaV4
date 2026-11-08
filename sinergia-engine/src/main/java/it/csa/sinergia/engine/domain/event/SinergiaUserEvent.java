package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.UserModel;

public class SinergiaUserEvent extends SinergiaEvent {
    public SinergiaUserEvent(Object source, UserModel user, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, user, sourceUri, type, tenantId, currentUser);
    }
}
