package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonApplicationRoleHierarchyList;

public class RegisterZoonApplicationRoleHierarchyListEvent extends ZoonEvent {

    public RegisterZoonApplicationRoleHierarchyListEvent(Object source, ZoonApplicationRoleHierarchyList body, String sourceUri, String type, String tenantId, String username) {
        super(source, body, sourceUri, type, tenantId, username);
    }
}
