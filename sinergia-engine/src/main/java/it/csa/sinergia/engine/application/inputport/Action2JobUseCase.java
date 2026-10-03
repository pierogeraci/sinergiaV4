package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Action2Job;
import org.bson.types.ObjectId;

import java.util.List;

public interface Action2JobUseCase {

    Action2Job create(Action2Job action2Job, String tenantId, String currentUser);

    Action2Job update(Action2Job action2Job, String tenantId, String currentUser);

    Action2Job findById(ObjectId id, String tenantId);

    Action2Job findByActionId(ObjectId id, String tenantId);

    List<Action2Job> findAll(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Action2Job addChildToAction(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    Action2Job removeChildFromAction(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    List<Action2Job> findByChildId(ObjectId childId, String tenantId);
}
