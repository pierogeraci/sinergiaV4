package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import org.bson.types.ObjectId;

import java.util.List;

public interface SinergiaContentUseCase {

    SinergiaContent create(SinergiaContent zoonContent, ObjectId entityId, String tenantId, String currentUser);

    SinergiaContent update(SinergiaContent zoonContent, ObjectId entityId, String tenantId, String currentUser);

    SinergiaContent findByIdAndEntityId(ObjectId contentId, ObjectId entityId, String tenantId);

    List<SinergiaContent> findAllByEntityId(ObjectId entityId, String tenantId);

    SinergiaEntity deleteById(ObjectId contentId, ObjectId entityId, String tenantId, String currentUser);
}
