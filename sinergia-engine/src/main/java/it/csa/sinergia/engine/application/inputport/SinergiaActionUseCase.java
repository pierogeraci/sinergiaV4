package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaAction;
import org.bson.types.ObjectId;

public interface SinergiaActionUseCase {

    SinergiaAction save(SinergiaAction zoonAction, ObjectId entityId, String tenantId, String currentUser);

    SinergiaAction update(SinergiaAction zoonAction, ObjectId entityId, String tenantId, String currentUser);

    SinergiaAction findById(ObjectId zoonActionId, ObjectId entityId, String tenantId);

    void deleteById(ObjectId zoonActionId, ObjectId entityId, String tenantId, String currentUser);

    SinergiaAction findByName(String name, ObjectId entityId, String tenantId);
}
