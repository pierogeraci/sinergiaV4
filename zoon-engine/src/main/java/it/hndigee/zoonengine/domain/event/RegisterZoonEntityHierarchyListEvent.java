package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.ZoonEntityHierarchyList;

public class RegisterZoonEntityHierarchyListEvent extends ZoonEvent {

    public RegisterZoonEntityHierarchyListEvent(Object source, ZoonEntityHierarchyList zoonEntityHierarchyList, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, zoonEntityHierarchyList, sourceUri, type, tenantId, currentUser);
    }
}
