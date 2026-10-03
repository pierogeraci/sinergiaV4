package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Job2Policy;
import org.bson.types.ObjectId;

import java.util.List;

public interface Job2PolicyUseCase {

    Job2Policy create(Job2Policy policy2Policy, String tenantId, String currentUser);

    Job2Policy update(Job2Policy policy2Policy, String tenantId, String currentUser);

    Job2Policy findById(ObjectId id, String tenantId);

    Job2Policy findByJobIdAndEntityId(ObjectId jobId, ObjectId entityId, String tenantId);

    List<Job2Policy> findByEntityId(ObjectId entityId, String tenantId);

    List<Job2Policy> findByChildId(ObjectId childId, String tenantId);

    List<Job2Policy> findAll(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Job2Policy addChildToPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    Job2Policy removeChildFromPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser);

}
