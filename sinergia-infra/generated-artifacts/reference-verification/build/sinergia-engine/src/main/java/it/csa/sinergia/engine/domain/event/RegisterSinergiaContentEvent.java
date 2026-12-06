package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaContent;

public class RegisterSinergiaContentEvent extends SinergiaEvent {
    public RegisterSinergiaContentEvent(Object source, SinergiaContent zoonContent, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, zoonContent, sourceUri, type, tenantId, currentUser);
    }
}
