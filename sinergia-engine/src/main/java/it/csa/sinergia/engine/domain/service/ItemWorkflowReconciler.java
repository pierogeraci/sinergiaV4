package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaWorkflowUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Riallinea gli item allo stato reale di KIE, risolvendo entità e nodi di configurazione correnti.
 * Usato alla lettura di un item (best effort: non blocca mai la lettura) e dai callback di KIE.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ItemWorkflowReconciler {

    private final SinergiaWorkflowUseCase workflowUseCase;
    private final SinergiaEntityUseCase entityUseCase;
    private final WorkflowEngineOutputPort engine;
    private final MongoDbOutputPort<ItemDocument> itemPort;

    /** Alla lettura: eventuali errori sono registrati e ignorati, la lettura prosegue con lo stato salvato. */
    public void reconcileOnRead(ObjectId itemId, String collection, String tenantId) {
        try {
            boolean changed = reconcileItem(itemId, collection, tenantId);
            log.info("Riallineamento alla lettura dell'item {}: {}", itemId, changed ? "aggiornato" : "invariato");
        } catch (RuntimeException e) {
            log.warn("Riallineamento dell'item {} non riuscito: {}", itemId, e.getMessage());
        }
    }

    public boolean reconcileItem(ObjectId itemId, String rawCollection, String tenantId) {
        // Dall'URL arriva il nome dell'entità, dalle variabili di KIE il nome completo della collection.
        String collection = rawCollection.endsWith("Instances") ? rawCollection : rawCollection + "Instances";
        Optional<ItemDocument> found = itemPort.findById(itemId, tenantId, collection, ItemDocument.class);
        if (found.isEmpty() || found.get().getTaskSummary() == null
                || found.get().getTaskSummary().getProcessInstanceId() == null
                || TaskSummaryDocument.isEndCard(found.get().getTaskSummary())) {
            return false;
        }
        ItemDocument item = found.get();
        String entityName = entityNameOf(item, collection, entityUseCase, tenantId);
        SinergiaEntity entity = entityUseCase.findByNameLastVersion(entityName, tenantId);
        TaskSummaryDocument summary = item.getTaskSummary();
        List<SinergiaNode> nodes = WorkflowVersionResolver.forInstance(
                entity, summary.getContainerId(), summary.getProcessId()).getProcess().getNodes();
        return workflowUseCase.reconcile(itemId, tenantId, collection, nodes, null);
    }

    /**
     * Da un evento di KIE: l'item si ricava dalle variabili di correlazione dell'istanza e si
     * accetta solo se il suo riepilogo punta davvero a quel container e a quell'istanza.
     */
    public boolean reconcileFromEvent(String tenantId, String containerId, Long processInstanceId) {
        Map<String, String> vars = engine.getProcessVariables(processInstanceId, tenantId);
        if (vars == null) {
            log.warn("Evento KIE per l'istanza {}: variabili di correlazione non disponibili nel tenant {}", processInstanceId, tenantId);
            return false;
        }
        String rawItem = vars.get(WorkflowVariables.ITEM_ID);
        String collection = vars.get(WorkflowVariables.COLLECTION);
        String varTenant = vars.get(WorkflowVariables.TENANT_ID);
        if (rawItem == null || collection == null || !ObjectId.isValid(rawItem)) {
            log.warn("Evento KIE per l'istanza {}: variabili di correlazione assenti, nessun riallineamento", processInstanceId);
            return false;
        }
        if (!tenantId.equals(varTenant)) {
            log.warn("Evento KIE per l'istanza {}: tenant incoerente, ignorato", processInstanceId);
            return false;
        }
        ObjectId itemId = new ObjectId(rawItem);
        Optional<ItemDocument> item = itemPort.findById(itemId, tenantId, collection, ItemDocument.class);
        TaskSummaryDocument summary = item.map(ItemDocument::getTaskSummary).orElse(null);
        if (summary == null || !processInstanceId.equals(summary.getProcessInstanceId())
                || !containerId.equals(summary.getContainerId())) {
            return false;
        }
        return reconcileItem(itemId, collection, tenantId);
    }

    /**
     * Nome dell'entità dell'item. Il nome persistito nei dati è stabile; l'id di versione, invece, punta alla
     * definizione con cui l'item è stato creato e smette di risolvere appena l'entità viene modificata.
     */
    static String entityNameOf(ItemDocument item, String collection,
                               it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase entityUseCase, String tenantId) {
        Object stored = item.getData() == null ? null : item.getData().get("entityName");
        if (stored instanceof String name && !name.isBlank()) {
            return name;
        }
        return item.getSinergiaEntityModelId() != null
                ? entityUseCase.getEntityNameById(item.getSinergiaEntityModelId(), tenantId) : collection;
    }
}
