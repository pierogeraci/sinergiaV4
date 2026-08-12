package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonJob;

public class RegisterZoonJobEvent extends ZoonEvent {

    public RegisterZoonJobEvent(Object source, ZoonJob zoonJob, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, zoonJob, sourceUri, type, tenantId, currentUser);
    }
}
