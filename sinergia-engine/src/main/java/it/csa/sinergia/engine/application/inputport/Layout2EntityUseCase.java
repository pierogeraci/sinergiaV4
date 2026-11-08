package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Layout2Entity;
import org.bson.types.ObjectId;

import java.util.List;

public interface Layout2EntityUseCase {

    Layout2Entity create(Layout2Entity layout2Entity, String tenantId, String currentUser);

    Layout2Entity update(Layout2Entity layout2Entity, String tenantId, String currentUser);

    Layout2Entity findById(ObjectId id, String tenantId);

    Layout2Entity findByLayoutId(ObjectId id, String tenantId);

    List<Layout2Entity> findAll(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Layout2Entity addChildToLayout(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    Layout2Entity removeChildFromLayout(ObjectId id, ObjectId childId, String tenantId, String currentUser);
}
