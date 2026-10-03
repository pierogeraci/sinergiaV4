package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Property2Entity;
import org.bson.types.ObjectId;

import java.util.List;

public interface Property2EntityUseCase {

    Property2Entity save(Property2Entity property2Entity, String tenantId, String currentUser);

    Property2Entity findById(ObjectId id, String tenantId);

    List<Property2Entity> findAll(String tenantId);

    Property2Entity findByPropertyId(ObjectId id, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Property2Entity addEntityToProperty(ObjectId id, ObjectId entityId, String tenantId, String currentUser);

    Property2Entity removeEntityFromProperty(ObjectId id, ObjectId entityId, String tenantId, String currentUser);
}
