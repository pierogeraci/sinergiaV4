package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonAction;
import org.bson.types.ObjectId;

public interface ZoonActionUseCase {

    ZoonAction save(ZoonAction zoonAction, ObjectId entityId, String tenantId, String currentUser);

    ZoonAction update(ZoonAction zoonAction, ObjectId entityId, String tenantId, String currentUser);

    ZoonAction findById(ObjectId zoonActionId, ObjectId entityId, String tenantId);

    void deleteById(ObjectId zoonActionId, ObjectId entityId, String tenantId, String currentUser);

    ZoonAction findByName(String name, ObjectId entityId, String tenantId);
}
