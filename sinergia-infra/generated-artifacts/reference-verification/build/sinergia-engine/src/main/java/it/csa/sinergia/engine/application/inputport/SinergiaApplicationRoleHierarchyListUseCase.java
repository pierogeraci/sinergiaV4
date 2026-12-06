package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaApplicationRoleHierarchyList;
import org.bson.types.ObjectId;

import java.util.List;

public interface SinergiaApplicationRoleHierarchyListUseCase {

    SinergiaApplicationRoleHierarchyList save(SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList, String tenantId, String currentUser);

    SinergiaApplicationRoleHierarchyList findById(ObjectId id, String tenantId);

    SinergiaApplicationRoleHierarchyList findByApplicationRoleId(ObjectId applicationRoleId, String tenantId);

    SinergiaApplicationRoleHierarchyList addChild(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    SinergiaApplicationRoleHierarchyList removeChild(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    SinergiaApplicationRoleHierarchyList updateApplicationRoleId(ObjectId id, ObjectId newApplicationRoleId, String tenantId, String currentUser);

    List<SinergiaApplicationRoleHierarchyList> findByChildId(ObjectId childId, String tenantId);

    List<SinergiaApplicationRoleHierarchyList> findAll(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);
}
