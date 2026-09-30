package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonContent;

public class RegisterZoonContentEvent extends ZoonEvent {
    public RegisterZoonContentEvent(Object source, ZoonContent zoonContent, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, zoonContent, sourceUri, type, tenantId, currentUser);
    }
}
