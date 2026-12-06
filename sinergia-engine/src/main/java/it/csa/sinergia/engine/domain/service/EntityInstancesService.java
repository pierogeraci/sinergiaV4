package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.EntityInstancesUseCase;
import it.csa.sinergia.engine.application.inputport.ItemDeleteUseCase;
import it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityHierarchyListUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.BpmnContainerPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_ERROR_CODE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;

/**
 * Cancellazione delle istanze di un'entità prima della sua eliminazione.
 *
 * <p>Ordine per ogni item: prima la cancellazione logica con la pulizia di note, allegati e file
 * (il passo che può fallire), poi l'interruzione del processo attivo. In questo modo un errore di
 * cancellazione non lascia un item vivo con il workflow già interrotto. Gli item vanno dal più
 * profondo al più superficiale nella gerarchia a cartelle.</p>
 *
 * <p>Il percorso è amministrativo: non applica il permesso "removable" del padre, che dipende
 * dal profilo Client dell'utente e non ha senso quando il tipo stesso viene rimosso.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class EntityInstancesService implements EntityInstancesUseCase {

    private static final int INSTANCE_ACTIVE = 1, INSTANCE_SUSPENDED = 4;

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final SinergiaEntityHierarchyListUseCase hierarchyListUseCase;
    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final ItemDeleteUseCase itemDeleteUseCase;
    private final ItemHierarchyMoveUseCase itemHierarchyMoveUseCase;
    private final BpmnContainerPort bpmnContainerPort;

    @Override
    public long countInstances(ObjectId entityId, String tenantId) {
        long total = 0;
        for (String collection : collectionsOf(entityId, tenantId)) {
            SearchCriteria criteria = new SearchCriteria();
            criteria.setPageNumber(0);
            criteria.setPageSize(1);
            criteria.setFilters(new ArrayList<>());
            total += mongoDbOutputPort.search(criteria, tenantId, collection, ItemDocument.class).getTotalElements();
        }
        return total;
    }

    @Override
    public int deleteInstances(ObjectId entityId, String tenantId, String username) {
        // id -> (collection, profondità); i discendenti possono stare in collection di altre entità.
        Map<ObjectId, Target> targets = new LinkedHashMap<>();
        for (String collection : collectionsOf(entityId, tenantId)) {
            List<ItemDocument> documents = mongoDbOutputPort.findAllNotDeleted(tenantId, collection, ItemDocument.class);
            for (ItemDocument document : documents == null ? List.<ItemDocument>of() : documents) {
                targets.putIfAbsent(document.getId(), new Target(document.getId(), collection,
                        document.getSinergiaAncestors() != null ? document.getSinergiaAncestors().size() : 0));
                for (var descendant : itemHierarchyMoveUseCase.findDescendants(document.getId(), tenantId)) {
                    targets.putIfAbsent(descendant.id(),
                            new Target(descendant.id(), descendant.collectionName(), descendant.depth()));
                }
            }
        }
        List<Target> ordered = new ArrayList<>(targets.values());
        ordered.sort(Comparator.comparingInt(Target::depth).reversed());

        int deleted = 0;
        for (Target target : ordered) {
            ItemDocument snapshot = mongoDbOutputPort
                    .findByIdNotDeleted(target.id(), tenantId, target.collection(), ItemDocument.class).orElse(null);
            if (snapshot == null) {
                continue; // già cancellato come parte di un'altra risorsa
            }
            if (!itemDeleteUseCase.deleteItemForEntityRemoval(target.id(), tenantId, target.collection(), username)) {
                throw new TechnicalException("Item " + target.id() + " was not deleted",
                        TECHNICAL_ERROR_ERROR_CODE, new Exception("Instance delete failed"));
            }
            deleted++;
            abortActiveProcess(snapshot, tenantId);
        }
        // Le cartelle rimosse non devono restare fra i collegamenti di item di altre entità.
        itemHierarchyMoveUseCase.removeLinksToDeletedFolders(targets.keySet(), tenantId);
        log.info("Entity {}: cancellati {} item (istanze e discendenti)", entityId, deleted);
        return deleted;
    }

    private void abortActiveProcess(ItemDocument snapshot, String tenantId) {
        TaskSummaryDocument summary = snapshot.getTaskSummary();
        if (summary == null || summary.getProcessInstanceId() == null) {
            return;
        }
        String containerId = summary.getContainerId() != null ? summary.getContainerId() : snapshot.getContainerId();
        if (containerId == null) {
            return;
        }
        try {
            Optional<Integer> state = bpmnContainerPort.findInstanceState(tenantId, summary.getProcessInstanceId());
            if (state.isPresent() && (state.get() == INSTANCE_ACTIVE || state.get() == INSTANCE_SUSPENDED)) {
                bpmnContainerPort.abortInstance(tenantId, containerId, summary.getProcessInstanceId());
            }
        } catch (RuntimeException e) {
            throw new TechnicalException("Item " + snapshot.getId() + " deleted but workflow instance "
                    + summary.getProcessInstanceId() + " could not be aborted: " + e.getMessage(),
                    TECHNICAL_ERROR_ERROR_CODE, e);
        }
    }

    /** Collection dell'entità e delle sue entità figlie, ciascuna una sola volta. */
    private Set<String> collectionsOf(ObjectId entityId, String tenantId) {
        Set<String> collections = new LinkedHashSet<>();
        Set<ObjectId> visited = new LinkedHashSet<>();
        visit(entityId, tenantId, visited, collections);
        return collections;
    }

    private void visit(ObjectId entityId, String tenantId, Set<ObjectId> visited, Set<String> collections) {
        if (!visited.add(entityId)) {
            return;
        }
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);
        if (!entity.isSystemEntity()) {
            collections.add(entity.getEntityName() + INSTANCES);
        }
        var hierarchy = hierarchyListUseCase.findByEntityId(entityId, tenantId);
        List<ObjectId> children = hierarchy == null ? null : hierarchy.getChildrenIds();
        if (children != null) {
            for (ObjectId child : children) {
                visit(child, tenantId, visited, collections);
            }
        }
    }

    private record Target(ObjectId id, String collection, int depth) {
    }
}
