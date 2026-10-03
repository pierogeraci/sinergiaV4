package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Job2Entity;
import org.bson.types.ObjectId;

import java.util.List;

public interface Job2EntityUseCase {

    Job2Entity save(Job2Entity job2Entity, String tenantId, String currentUser);

    Job2Entity findById(ObjectId id, String tenantId);

    Job2Entity findByJobId(ObjectId jobId, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Job2Entity addEntityToJob(ObjectId id, ObjectId entityId, String tenantId, String currentUser);

    Job2Entity removeEntityFromJob(ObjectId id, ObjectId entityId, String tenantId, String currentUser);

    List<Job2Entity> findAll(String tenantId);
}
