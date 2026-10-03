package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaJob;

public class RegisterSinergiaJobEvent extends SinergiaEvent {

    public RegisterSinergiaJobEvent(Object source, SinergiaJob zoonJob, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, zoonJob, sourceUri, type, tenantId, currentUser);
    }
}
