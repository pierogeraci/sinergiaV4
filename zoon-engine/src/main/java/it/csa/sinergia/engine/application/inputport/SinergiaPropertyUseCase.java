package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;
import org.bson.types.ObjectId;

import java.util.List;

public interface SinergiaPropertyUseCase {

    SinergiaProperty create(SinergiaProperty zoonProperty, ObjectId zoonEntityId, String tenantId, String currentUser);

    SinergiaProperty update(SinergiaProperty zoonProperty, ObjectId zoonEntityId, String tenantId, String currentUser);

    SinergiaProperty findById(ObjectId zoonPropertyId, ObjectId zoonEntityId, String tenantId);

    void deleteById(ObjectId zoonPropertyId, ObjectId zoonEntityId, String tenantId, String currentUser);

    SinergiaProperty findByName(String name, ObjectId zoonEntityId, String tenantId);

    List<SinergiaProperty> findAll(ObjectId zoonEntityId, String tenantId);

    List<SinergiaProperty> findByEntityId(ObjectId zoonEntityId, String tenantId, String currentUser);

    SinergiaProperty addSubProperty(SinergiaProperty zoonProperty, ObjectId zoonEntityId, ObjectId structuredId, String tenantId, String currentUser);

    SinergiaStructuredProperty removeSubProperty(ObjectId propertyId, ObjectId zoonEntityId, ObjectId structuredId, String tenantId, String currentUser);

    SinergiaProperty updateSubProperty(SinergiaProperty zoonProperty, ObjectId zoonEntityId, ObjectId structuredId, String tenantId, String currentUser);

}
