package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;
import org.bson.types.ObjectId;

import java.util.List;

public interface SinergiaPropertyUseCase {

    SinergiaProperty create(SinergiaProperty zoonProperty, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaProperty update(SinergiaProperty zoonProperty, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaProperty findById(ObjectId zoonPropertyId, ObjectId sinergiaEntityId, String tenantId);

    void deleteById(ObjectId zoonPropertyId, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaProperty findByName(String name, ObjectId sinergiaEntityId, String tenantId);

    List<SinergiaProperty> findAll(ObjectId sinergiaEntityId, String tenantId);

    List<SinergiaProperty> findByEntityId(ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaProperty addSubProperty(SinergiaProperty zoonProperty, ObjectId sinergiaEntityId, ObjectId structuredId, String tenantId, String currentUser);

    SinergiaStructuredProperty removeSubProperty(ObjectId propertyId, ObjectId sinergiaEntityId, ObjectId structuredId, String tenantId, String currentUser);

    SinergiaProperty updateSubProperty(SinergiaProperty zoonProperty, ObjectId sinergiaEntityId, ObjectId structuredId, String tenantId, String currentUser);

}
