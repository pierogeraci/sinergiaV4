package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaJob;
import it.csa.sinergia.engine.domain.model.SinergiaJobResponseDTO;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface SinergiaJobUseCase {

    SinergiaJob create(SinergiaJob zoonJob, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaJob update(SinergiaJob zoonJob, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaJob findById(ObjectId zoonJobId, ObjectId sinergiaEntityId, String tenantId);

    ObjectId deleteById(ObjectId zoonJobId, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    Optional<SinergiaJob> findByName(String name, ObjectId sinergiaEntityId, String tenantId);

    List<SinergiaJob> findByChildId(ObjectId sinergiaEntityId, String tenantId);

    List<SinergiaJobResponseDTO> findAll(String tenantId);

    String getJobNameById(ObjectId id, ObjectId sinergiaEntityId, String tenantId);

    String getJobLabelById(ObjectId id, ObjectId sinergiaEntityId, String tenantId);
}
