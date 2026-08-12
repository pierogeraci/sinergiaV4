package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.ZoonPermission;
import org.bson.types.ObjectId;

import java.util.Optional;

public interface ZoonPermissionUseCase {

    ZoonPermission save(ZoonPermission zoonPermission, ObjectId zoonEntityId, String tenantId, String currentUser);

    ZoonPermission update(ZoonPermission zoonPermission, ObjectId zoonEntityId, String tenantId, String currentUser);

    ZoonPermission findById(ObjectId zoonPermissionId, ObjectId zoonEntityId, String tenantId);

    void deleteById(ObjectId zoonPermissionId, ObjectId zoonEntityId, String tenantId, String currentUser);

    Optional<ZoonPermission> findByName(String name, ObjectId zoonEntityId, String tenantId);

}

