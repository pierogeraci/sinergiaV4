package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface WorkflowUseCase {

    List<SinergiaWorkflow> getAllWorkflowsByEntityId(ObjectId entityId, String tenantId);

    SinergiaWorkflow create(SinergiaWorkflow workflow, ObjectId entityId, String tenantId, String currentUser);

    SinergiaWorkflow findByIdAndEntityId(ObjectId id, ObjectId entityId, String tenantId);

    Optional<SinergiaWorkflow> findByName(String name, String tenantId);

    List<SinergiaWorkflow> findAll(String tenantId);

    SinergiaWorkflow update(SinergiaWorkflow workflow, ObjectId entityId, String tenantId, String currentUser, boolean versioning);

    ObjectId deleteById(ObjectId id, ObjectId entityId, String tenantId, String currentUser);

    SinergiaNode getZoonProcessNodeInfoByTaskId(Long taskId, ObjectId entityId, String tenantId);
}
