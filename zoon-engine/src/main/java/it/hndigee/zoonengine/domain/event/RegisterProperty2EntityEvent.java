package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Property2Entity;

public class RegisterProperty2EntityEvent extends ZoonEvent {

    public RegisterProperty2EntityEvent(Object source, Property2Entity property2Entity, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, property2Entity, sourceUri, type, tenantId, currentUser);
    }
}
