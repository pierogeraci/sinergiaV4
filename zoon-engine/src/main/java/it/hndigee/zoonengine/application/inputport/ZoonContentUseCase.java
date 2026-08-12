package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonContent;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import org.bson.types.ObjectId;

import java.util.List;

public interface ZoonContentUseCase {

    ZoonContent create(ZoonContent zoonContent, ObjectId entityId, String tenantId, String currentUser);

    ZoonContent update(ZoonContent zoonContent, ObjectId entityId, String tenantId, String currentUser);

    ZoonContent findByIdAndEntityId(ObjectId contentId, ObjectId entityId, String tenantId);

    List<ZoonContent> findAllByEntityId(ObjectId entityId, String tenantId);

    ZoonEntity deleteById(ObjectId contentId, ObjectId entityId, String tenantId, String currentUser);
}
