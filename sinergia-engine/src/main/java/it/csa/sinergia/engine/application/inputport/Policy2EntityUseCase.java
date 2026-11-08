package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Policy2Entity;
import org.bson.types.ObjectId;

import java.util.List;

public interface Policy2EntityUseCase {

    Policy2Entity create(Policy2Entity policy2Entity, String tenantId, String currentUser);

    Policy2Entity update(Policy2Entity policy2Entity, String tenantId, String currentUser);

    Policy2Entity findById(ObjectId id, String tenantId);

    Policy2Entity findByPolicyId(ObjectId id, String tenantId);

    List<Policy2Entity> findAll(String tenantId);

    List<Policy2Entity> findAllNotDeleted(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Policy2Entity addChildToPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    Policy2Entity removeChildFromPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser);

}
