package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.GroupModel;
import org.keycloak.representations.idm.GroupRepresentation;

public class ZoonGroupEvent extends ZoonEvent {
    public ZoonGroupEvent(Object source, GroupModel group, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, group, sourceUri, type, tenantId, currentUser);
    }
}
