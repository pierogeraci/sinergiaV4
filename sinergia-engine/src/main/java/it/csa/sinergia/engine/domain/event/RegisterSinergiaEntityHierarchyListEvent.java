package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaEntityHierarchyList;

public class RegisterSinergiaEntityHierarchyListEvent extends SinergiaEvent {

    public RegisterSinergiaEntityHierarchyListEvent(Object source, SinergiaEntityHierarchyList sinergiaEntityHierarchyList, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, sinergiaEntityHierarchyList, sourceUri, type, tenantId, currentUser);
    }
}
