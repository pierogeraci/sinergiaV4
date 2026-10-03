package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.SinergiaPermission;
import org.bson.types.ObjectId;

import java.util.Optional;

public interface SinergiaPermissionUseCase {

    SinergiaPermission save(SinergiaPermission zoonPermission, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaPermission update(SinergiaPermission zoonPermission, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaPermission findById(ObjectId zoonPermissionId, ObjectId sinergiaEntityId, String tenantId);

    void deleteById(ObjectId zoonPermissionId, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    Optional<SinergiaPermission> findByName(String name, ObjectId sinergiaEntityId, String tenantId);

}

