package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaLayout;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface SinergiaLayoutUseCase {

    List<SinergiaLayout> getAllLayoutsByEntityId(ObjectId entityId, String tenantId);

    SinergiaLayout create(SinergiaLayout layout, ObjectId entityId, String tenantId, String currentUser);

    SinergiaLayout findByIdAndEntityId(ObjectId id, ObjectId entityId, String tenantId);

    Optional<SinergiaLayout> findByName(String name, String tenantId);

    List<SinergiaLayout> findAll(String tenantId);

    SinergiaLayout update(SinergiaLayout layout, ObjectId entityId, String tenantId, String currentUser, boolean versioning);

    ObjectId deleteById(ObjectId id, ObjectId entityId, String tenantId, String currentUser);
}
