package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Component2Permission;
import org.bson.types.ObjectId;

import java.util.List;

public interface Component2PermissionUseCase {

    Component2Permission save(Component2Permission component2Permission, String tenantId, String currentUser);

    Component2Permission findById(ObjectId id, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Component2Permission findByComponentId(ObjectId id, String tenantId);

    Component2Permission checkExistingComponents(ObjectId id, String tenantId);

    Component2Permission addPermissionToComponent(ObjectId id, ObjectId permissionId, String tenantId, String currentUser);

    Component2Permission removePermissionFromComponent(ObjectId id, ObjectId permissionId, String tenantId, String currentUser);

    List<Component2Permission> findByChildId(ObjectId id, String tenantId);

    List<Component2Permission> findAll(String tenantId);
}
