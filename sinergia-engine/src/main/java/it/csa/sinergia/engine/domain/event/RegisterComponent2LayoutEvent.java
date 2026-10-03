package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Component2Layout;

public class RegisterComponent2LayoutEvent extends SinergiaEvent {
    public RegisterComponent2LayoutEvent(Object source, Component2Layout body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
