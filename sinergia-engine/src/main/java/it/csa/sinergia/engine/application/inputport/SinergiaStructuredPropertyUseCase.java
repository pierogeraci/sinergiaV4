package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;
import org.bson.types.ObjectId;

import java.util.Optional;

public interface SinergiaStructuredPropertyUseCase {

    SinergiaStructuredProperty create(SinergiaStructuredProperty zoonStructuredProperty, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaStructuredProperty update(SinergiaStructuredProperty zoonStructuredProperty, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaStructuredProperty findById(ObjectId zoonStructuredPropertyId, ObjectId sinergiaEntityId, String tenantId);

    void deleteById(ObjectId zoonStructuredPropertyId, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    Optional<SinergiaStructuredProperty> findByName(String name, ObjectId sinergiaEntityId, String tenantId);

}
