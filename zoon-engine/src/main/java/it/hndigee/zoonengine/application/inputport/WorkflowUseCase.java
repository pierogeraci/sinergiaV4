package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonNode;
import it.hndigee.zoonengine.domain.model.ZoonWorkflow;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface WorkflowUseCase {

    List<ZoonWorkflow> getAllWorkflowsByEntityId(ObjectId entityId, String tenantId);

    ZoonWorkflow create(ZoonWorkflow workflow, ObjectId entityId, String tenantId, String currentUser);

    ZoonWorkflow findByIdAndEntityId(ObjectId id, ObjectId entityId, String tenantId);

    Optional<ZoonWorkflow> findByName(String name, String tenantId);

    List<ZoonWorkflow> findAll(String tenantId);

    ZoonWorkflow update(ZoonWorkflow workflow, ObjectId entityId, String tenantId, String currentUser, boolean versioning);

    ObjectId deleteById(ObjectId id, ObjectId entityId, String tenantId, String currentUser);

    ZoonNode getZoonProcessNodeInfoByTaskId(Long taskId, ObjectId entityId, String tenantId);
}
