package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.GroupModel;
import org.keycloak.representations.idm.GroupRepresentation;

public class SinergiaGroupEvent extends SinergiaEvent {
    public SinergiaGroupEvent(Object source, GroupModel group, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, group, sourceUri, type, tenantId, currentUser);
    }
}
