package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonEntityHierarchyList;
import org.bson.types.ObjectId;

import java.util.List;

public interface ZoonEntityHierarchyListUseCase {

    ZoonEntityHierarchyList save(ZoonEntityHierarchyList zoonEntityHierarchyList, String tenantId, String currentUser);

    ZoonEntityHierarchyList findById(ObjectId id, String tenantId);

    ZoonEntityHierarchyList findByEntityId(ObjectId entityId, String tenantId);

    ZoonEntityHierarchyList addChild(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    ZoonEntityHierarchyList removeChild(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    ZoonEntityHierarchyList updateEntityId(ObjectId id, ObjectId newEntityId, String tenantId, String currentUser);

    List<ZoonEntityHierarchyList> findByChildId(ObjectId childId, String tenantId);

    List<ZoonEntityHierarchyList> findAll(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);
}
