package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonEntity;

public class RegisterZoonEntityEvent extends ZoonEvent {

    public RegisterZoonEntityEvent(Object source, ZoonEntity zoonEntity, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, zoonEntity, sourceUri, type, tenantId, currentUser);
    }
}
