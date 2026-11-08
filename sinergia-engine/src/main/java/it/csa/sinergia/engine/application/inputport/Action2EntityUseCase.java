package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Action2Entity;
import org.bson.types.ObjectId;

public interface Action2EntityUseCase {

    Action2Entity save(Action2Entity action2Entity, String tenantId, String currentUser);

    Action2Entity findById(ObjectId id, String tenantId);

    Action2Entity findByActionId(ObjectId actionId, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Action2Entity addEntityToAction(ObjectId id, ObjectId entityId, String tenantId, String currentUser);

    Action2Entity removeEntityFromAction(ObjectId id, ObjectId entityId, String tenantId, String currentUser);
}
