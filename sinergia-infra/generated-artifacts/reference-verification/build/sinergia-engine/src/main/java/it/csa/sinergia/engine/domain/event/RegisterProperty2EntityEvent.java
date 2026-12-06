package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Property2Entity;

public class RegisterProperty2EntityEvent extends SinergiaEvent {

    public RegisterProperty2EntityEvent(Object source, Property2Entity property2Entity, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, property2Entity, sourceUri, type, tenantId, currentUser);
    }
}
