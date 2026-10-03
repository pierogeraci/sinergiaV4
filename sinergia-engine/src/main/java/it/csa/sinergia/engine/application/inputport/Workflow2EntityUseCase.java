package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Workflow2Entity;
import org.bson.types.ObjectId;

import java.util.List;

public interface Workflow2EntityUseCase {

    Workflow2Entity create(Workflow2Entity workflow2Entity, String tenantId, String currentUser);

    Workflow2Entity update(Workflow2Entity workflow2Entity, String tenantId, String currentUser);

    Workflow2Entity findById(ObjectId id, String tenantId);

    Workflow2Entity findByWorkflowId(ObjectId id, String tenantId);

    List<Workflow2Entity> findAll(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Workflow2Entity addChildToWorkflow(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    Workflow2Entity removeChildFromWorkflow(ObjectId id, ObjectId childId, String tenantId, String currentUser);
}
