package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonLayout;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface ZoonLayoutUseCase {

    List<ZoonLayout> getAllLayoutsByEntityId(ObjectId entityId, String tenantId);

    ZoonLayout create(ZoonLayout layout, ObjectId entityId, String tenantId, String currentUser);

    ZoonLayout findByIdAndEntityId(ObjectId id, ObjectId entityId, String tenantId);

    Optional<ZoonLayout> findByName(String name, String tenantId);

    List<ZoonLayout> findAll(String tenantId);

    ZoonLayout update(ZoonLayout layout, ObjectId entityId, String tenantId, String currentUser, boolean versioning);

    ObjectId deleteById(ObjectId id, ObjectId entityId, String tenantId, String currentUser);
}
