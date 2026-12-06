package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.HierarchyLinkCleanupException;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_ERROR_CODE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.FIELD_ZOON_LINKED_FOLDER_IDS;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;

/**
 * Pulizia dei collegamenti verso cartelle cancellate, condivisa da tutti i punti di
 * cancellazione (azione Elimina, metodi per le regole, cancellazione gerarchica, rimozione
 * delle istanze di un'entità).
 *
 * <p>Va chiamata DOPO la cancellazione della cartella: senza transazioni su più documenti,
 * un'interruzione lascia al più collegamenti verso una cartella che non esiste più (innocui e
 * rimossi dalla riparazione), mai una cartella viva che ha perso i suoi collegati. Tocca tutte
 * le collezioni delle entità applicative, senza filtro di accesso: chi cancella la cartella
 * non deve poter vedere ogni item collegato perché il collegamento sparisca.</p>
 */
@Slf4j
final class HierarchyLinkCleanup {

    private HierarchyLinkCleanup() {
    }

    /**
     * @return numero di item da cui è stato tolto almeno un collegamento
     * @throws HierarchyLinkCleanupException se la pulizia non è riuscita in tutte le collezioni
     */
    static long removeLinksTo(Collection<ObjectId> deletedFolderIds, String tenantId,
                              SinergiaEntityUseCase sinergiaEntityUseCase,
                              MongoDbOutputPort<ItemDocument> mongoDbOutputPort) {
        if (deletedFolderIds == null || deletedFolderIds.isEmpty()) {
            return 0;
        }
        Set<ObjectId> ids = new LinkedHashSet<>(deletedFolderIds);
        List<String> failures = new ArrayList<>();
        long unlinked = 0;
        try {
            List<SinergiaEntity> entities = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
            Set<String> collections = new LinkedHashSet<>();
            for (SinergiaEntity entity : entities == null ? List.<SinergiaEntity>of() : entities) {
                if (!entity.isSystemEntity() && entity.getEntityName() != null) {
                    collections.add(entity.getEntityName() + INSTANCES);
                }
            }
            for (String collection : collections) {
                try {
                    unlinked += mongoDbOutputPort.removeIdsFromFieldInAllDocuments(
                            ids, FIELD_ZOON_LINKED_FOLDER_IDS, tenantId, collection);
                } catch (RuntimeException e) {
                    log.error("Pulizia collegamenti alle cartelle {} fallita su {}", ids, collection, e);
                    failures.add(collection + ": " + e.getMessage());
                }
            }
        } catch (RuntimeException e) {
            log.error("Pulizia collegamenti alle cartelle {} non eseguibile", ids, e);
            failures.add(String.valueOf(e.getMessage()));
        }
        if (!failures.isEmpty()) {
            throw new HierarchyLinkCleanupException(
                    "Folders " + ids + " deleted but the cleanup of the links pointing to them is incomplete: "
                            + String.join("; ", failures),
                    TECHNICAL_ERROR_ERROR_CODE, new Exception("Folder links cleanup failed"));
        }
        if (unlinked > 0) {
            log.info("Rimossi i collegamenti alle cartelle cancellate {} da {} item.", ids, unlinked);
        }
        return unlinked;
    }
}
