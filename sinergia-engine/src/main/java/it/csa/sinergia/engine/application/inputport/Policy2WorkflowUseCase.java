package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Policy2Workflow;
import org.bson.types.ObjectId;

import java.util.List;

public interface Policy2WorkflowUseCase {

    Policy2Workflow create(Policy2Workflow policy2Workflow, String tenantId, String currentUser);

    Policy2Workflow update(Policy2Workflow policy2Workflow, String tenantId, String currentUser);

    Policy2Workflow findById(ObjectId id, String tenantId);

    Policy2Workflow findByPolicyId(ObjectId id, String tenantId);

    List<Policy2Workflow> findAll(String tenantId);

    List<Policy2Workflow> findByChildId(ObjectId childId, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Policy2Workflow addChildToPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    Policy2Workflow removeChildFromPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser);
}
