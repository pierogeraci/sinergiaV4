package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonStructuredProperty;
import org.bson.types.ObjectId;

import java.util.Optional;

public interface ZoonStructuredPropertyUseCase {

    ZoonStructuredProperty create(ZoonStructuredProperty zoonStructuredProperty, ObjectId zoonEntityId, String tenantId, String currentUser);

    ZoonStructuredProperty update(ZoonStructuredProperty zoonStructuredProperty, ObjectId zoonEntityId, String tenantId, String currentUser);

    ZoonStructuredProperty findById(ObjectId zoonStructuredPropertyId, ObjectId zoonEntityId, String tenantId);

    void deleteById(ObjectId zoonStructuredPropertyId, ObjectId zoonEntityId, String tenantId, String currentUser);

    Optional<ZoonStructuredProperty> findByName(String name, ObjectId zoonEntityId, String tenantId);

}
