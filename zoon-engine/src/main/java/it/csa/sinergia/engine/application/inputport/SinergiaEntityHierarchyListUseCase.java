package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaEntityHierarchyList;
import org.bson.types.ObjectId;

import java.util.List;

public interface SinergiaEntityHierarchyListUseCase {

    SinergiaEntityHierarchyList save(SinergiaEntityHierarchyList sinergiaEntityHierarchyList, String tenantId, String currentUser);

    SinergiaEntityHierarchyList findById(ObjectId id, String tenantId);

    SinergiaEntityHierarchyList findByEntityId(ObjectId entityId, String tenantId);

    SinergiaEntityHierarchyList addChild(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    SinergiaEntityHierarchyList removeChild(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    SinergiaEntityHierarchyList updateEntityId(ObjectId id, ObjectId newEntityId, String tenantId, String currentUser);

    List<SinergiaEntityHierarchyList> findByChildId(ObjectId childId, String tenantId);

    List<SinergiaEntityHierarchyList> findAll(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);
}
