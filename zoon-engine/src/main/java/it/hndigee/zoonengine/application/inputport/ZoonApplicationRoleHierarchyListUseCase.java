package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonApplicationRoleHierarchyList;
import org.bson.types.ObjectId;

import java.util.List;

public interface ZoonApplicationRoleHierarchyListUseCase {

    ZoonApplicationRoleHierarchyList save(ZoonApplicationRoleHierarchyList zoonApplicationRoleHierarchyList, String tenantId, String currentUser);

    ZoonApplicationRoleHierarchyList findById(ObjectId id, String tenantId);

    ZoonApplicationRoleHierarchyList findByApplicationRoleId(ObjectId applicationRoleId, String tenantId);

    ZoonApplicationRoleHierarchyList addChild(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    ZoonApplicationRoleHierarchyList removeChild(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    ZoonApplicationRoleHierarchyList updateApplicationRoleId(ObjectId id, ObjectId newApplicationRoleId, String tenantId, String currentUser);

    List<ZoonApplicationRoleHierarchyList> findByChildId(ObjectId childId, String tenantId);

    List<ZoonApplicationRoleHierarchyList> findAll(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);
}
