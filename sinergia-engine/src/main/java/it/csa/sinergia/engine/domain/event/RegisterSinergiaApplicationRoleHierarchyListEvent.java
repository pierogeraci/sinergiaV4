package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.SinergiaApplicationRoleHierarchyList;

public class RegisterSinergiaApplicationRoleHierarchyListEvent extends SinergiaEvent {

    public RegisterSinergiaApplicationRoleHierarchyListEvent(Object source, SinergiaApplicationRoleHierarchyList body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
