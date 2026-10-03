package it.csa.sinergia.engine.application.inputport;
import it.csa.sinergia.engine.domain.model.Content2Entity;
import org.bson.types.ObjectId;

import java.util.List;

public interface Content2EntityUseCase {

    Content2Entity create(Content2Entity content2Entity, String tenantId, String currentUser);

    Content2Entity update(Content2Entity content2Entity, String tenantId, String currentUser);

    Content2Entity findById(ObjectId id, String tenantId);

    Content2Entity findByContentId(ObjectId id, String tenantId);

    List<Content2Entity> findByReferenceId(ObjectId id, String tenantId);

    List<Content2Entity> findAll(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Content2Entity addChildToContent(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    Content2Entity removeChildFromContent(ObjectId id, ObjectId childId, String tenantId, String currentUser);
}
