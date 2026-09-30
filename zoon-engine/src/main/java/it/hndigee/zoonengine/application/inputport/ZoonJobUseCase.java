package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonJob;
import it.hndigee.zoonengine.domain.model.ZoonJobResponseDTO;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface ZoonJobUseCase {

    ZoonJob create(ZoonJob zoonJob, ObjectId zoonEntityId, String tenantId, String currentUser);

    ZoonJob update(ZoonJob zoonJob, ObjectId zoonEntityId, String tenantId, String currentUser);

    ZoonJob findById(ObjectId zoonJobId, ObjectId zoonEntityId, String tenantId);

    ObjectId deleteById(ObjectId zoonJobId, ObjectId zoonEntityId, String tenantId, String currentUser);

    Optional<ZoonJob> findByName(String name, ObjectId zoonEntityId, String tenantId);

    List<ZoonJob> findByChildId(ObjectId zoonEntityId, String tenantId);

    List<ZoonJobResponseDTO> findAll(String tenantId);

    String getJobNameById(ObjectId id, ObjectId zoonEntityId, String tenantId);

    String getJobLabelById(ObjectId id, ObjectId zoonEntityId, String tenantId);
}
