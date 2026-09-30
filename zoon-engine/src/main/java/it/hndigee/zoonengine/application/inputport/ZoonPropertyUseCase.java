package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonProperty;
import it.hndigee.zoonengine.domain.model.ZoonStructuredProperty;
import org.bson.types.ObjectId;

import java.util.List;

public interface ZoonPropertyUseCase {

    ZoonProperty create(ZoonProperty zoonProperty, ObjectId zoonEntityId, String tenantId, String currentUser);

    ZoonProperty update(ZoonProperty zoonProperty, ObjectId zoonEntityId, String tenantId, String currentUser);

    ZoonProperty findById(ObjectId zoonPropertyId, ObjectId zoonEntityId, String tenantId);

    void deleteById(ObjectId zoonPropertyId, ObjectId zoonEntityId, String tenantId, String currentUser);

    ZoonProperty findByName(String name, ObjectId zoonEntityId, String tenantId);

    List<ZoonProperty> findAll(ObjectId zoonEntityId, String tenantId);

    List<ZoonProperty> findByEntityId(ObjectId zoonEntityId, String tenantId, String currentUser);

    ZoonProperty addSubProperty(ZoonProperty zoonProperty, ObjectId zoonEntityId, ObjectId structuredId, String tenantId, String currentUser);

    ZoonStructuredProperty removeSubProperty(ObjectId propertyId, ObjectId zoonEntityId, ObjectId structuredId, String tenantId, String currentUser);

    ZoonProperty updateSubProperty(ZoonProperty zoonProperty, ObjectId zoonEntityId, ObjectId structuredId, String tenantId, String currentUser);

}
