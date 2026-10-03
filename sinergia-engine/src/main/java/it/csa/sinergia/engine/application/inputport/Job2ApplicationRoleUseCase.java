package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Job2ApplicationRole;
import org.bson.types.ObjectId;

import java.util.List;

public interface Job2ApplicationRoleUseCase {

    Job2ApplicationRole save(Job2ApplicationRole job2ApplicationRole, String tenantId, String currentUser);

    Job2ApplicationRole findById(ObjectId id, String tenantId);

    Job2ApplicationRole findByJobIdAndEntityId(ObjectId jobId, ObjectId entityId, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Job2ApplicationRole addApplicationRoleToJob(ObjectId id, ObjectId applicationRoleId, String tenantId, String currentUser);

    Job2ApplicationRole removeApplicationRoleFromJob(ObjectId id, ObjectId applicationRoleId, String tenantId, String currentUser);

    Job2ApplicationRole update(Job2ApplicationRole job2ApplicationRole, String tenantId, String currentUser);

    List<Job2ApplicationRole> findByChildId(ObjectId childId, String tenantId);

    List<Job2ApplicationRole> findByEntityId(ObjectId entityId, String tenantId);
}
