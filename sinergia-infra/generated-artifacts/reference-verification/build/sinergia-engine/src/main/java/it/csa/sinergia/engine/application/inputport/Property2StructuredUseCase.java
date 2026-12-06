package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Property2Structured;
import org.bson.types.ObjectId;

import java.util.List;

public interface Property2StructuredUseCase {

    Property2Structured save(Property2Structured property2Structured, String tenantId, String currentUser);

    Property2Structured findById(ObjectId id, String tenantId);

    Property2Structured findByPropertyId(ObjectId propertyId, String tenantId);

    boolean checkPropertyIdExists(ObjectId propertyId, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Property2Structured addStructuredPropertyToId(ObjectId id, ObjectId structuredPropertyId, String tenantId, String currentUser);

    Property2Structured removeStructuredPropertyFromId(ObjectId id, ObjectId structuredPropertyId, String tenantId, String currentUser);

    Property2Structured update(Property2Structured property2Structured, String tenantId, String currentUser);

    List<Property2Structured> findByChildId(ObjectId childId, String tenantId);

    List<Property2Structured> findByEntityId(ObjectId entityId, String tenantId);
}
