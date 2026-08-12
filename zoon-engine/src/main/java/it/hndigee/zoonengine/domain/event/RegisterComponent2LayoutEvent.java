package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Component2Layout;

public class RegisterComponent2LayoutEvent extends ZoonEvent {
    public RegisterComponent2LayoutEvent(Object source, Component2Layout body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
