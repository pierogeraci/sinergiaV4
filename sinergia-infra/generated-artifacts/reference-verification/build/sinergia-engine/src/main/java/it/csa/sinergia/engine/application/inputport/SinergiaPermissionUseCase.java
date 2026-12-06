package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.SinergiaPermission;
import org.bson.types.ObjectId;

import java.util.Optional;

public interface SinergiaPermissionUseCase {

    SinergiaPermission save(SinergiaPermission zoonPermission, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaPermission update(SinergiaPermission zoonPermission, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    SinergiaPermission findById(ObjectId zoonPermissionId, ObjectId sinergiaEntityId, String tenantId);

    /**
     * Restituisce il permesso come definito nella versione corrente di una delle entità collegate
     * dalla relazione Permission2Entity. La relazione può essere rimasta ferma a una versione chiusa
     * dell'entità: in quel caso si risolve la versione corrente con lo stesso nome.
     * Vuoto se nessuna versione corrente contiene ancora il permesso (permesso superato).
     */
    Optional<SinergiaPermission> findInCurrentEntityVersion(ObjectId zoonPermissionId, String tenantId);

    void deleteById(ObjectId zoonPermissionId, ObjectId sinergiaEntityId, String tenantId, String currentUser);

    Optional<SinergiaPermission> findByName(String name, ObjectId sinergiaEntityId, String tenantId);

}

