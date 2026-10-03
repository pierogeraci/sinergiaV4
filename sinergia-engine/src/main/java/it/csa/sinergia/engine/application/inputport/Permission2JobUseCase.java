package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Permission2Job;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface Permission2JobUseCase {

    Permission2Job create(Permission2Job permission2Job, String tenantId, String currentUser);

    Permission2Job update(Permission2Job permission2Job, String tenantId, String currentUser);

    Permission2Job findById(ObjectId id, String tenantId);

    Permission2Job findByPermissionId(ObjectId id, String tenantId);

    /**
     * Come findByPermissionId ma ritorna Optional.empty() invece di lanciare eccezione
     * quando nessuna relazione Permission2Job esiste per il permesso indicato.
     */
    Optional<Permission2Job> findByPermissionIdOptional(ObjectId id, String tenantId);

    List<Permission2Job> findAll(String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Permission2Job addChildToPermission(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    Permission2Job removeChildFromPermission(ObjectId id, ObjectId childId, String tenantId, String currentUser);

    List<Permission2Job> findByChildId(ObjectId childId, String tenantId);
}
