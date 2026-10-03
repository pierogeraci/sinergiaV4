package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Permission2Entity;
import org.bson.types.ObjectId;

import java.util.List;

public interface Permission2EntityUseCase {

    Permission2Entity save(Permission2Entity permission2Entity, String tenantId, String currentUser);

    Permission2Entity findById(ObjectId permission2EntityId, String tenantId);

    void deleteById(ObjectId permission2EntityId, String tenantId, String currentUser);

    Permission2Entity findByPermissionId(ObjectId permissionId, String tenantId);

    Permission2Entity addEntityToPermission(ObjectId id, ObjectId entityId, String tenantId, String currentUser);

    Permission2Entity removeEntityFromPermission(ObjectId id, ObjectId entityId, String tenantId, String currentUser);

    List<Permission2Entity> findAll(String tenantId);
}
