package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaWorkflowUseCase;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.instance.NodeInstance;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_INSTANCE_ID;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_TASK_ID;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

/**
 * Esegue la regola assegnata a un Business rule task. KIE (tramite l'handler inserito nel KJAR) chiede
 * l'esecuzione e resta in attesa: il work item viene completato solo a regola finita, con l'esito della
 * regola nella variabile {@code esito}. Se la regola fallisce il work item non viene completato:
 * il processo resta fermo sul nodo e l'errore è scritto sull'item.
 *
 * <p>La regola gira con il profilo tecnico configurato (mai con un utente umano). L'item si ricava dalle
 * variabili di correlazione dell'istanza e si accetta solo se il suo riepilogo punta a quel container e
 * a quell'istanza; la regola da eseguire è quella del nodo nella configurazione corrente dell'entità.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WorkflowRuleTaskService {

    private static final int WAIT_ATTEMPTS = 20;
    private static final long WAIT_MS = 1000L;

    private final WorkflowEngineOutputPort engine;
    private final SinergiaEntityUseCase entityUseCase;
    private final SinergiaWorkflowUseCase workflowUseCase;
    private final RuleUseCase ruleUseCase;
    private final CodeEngineOutPort codeEngineOutPort;
    private final SinergiaSDKUseCase sdkUseCase;
    private final MongoDbOutputPort<ItemDocument> itemPort;

    @Value("${sinergia.engine.config.workflow.rule-task-user-id:}")
    private String technicalUserId;
    @Value("${sinergia.engine.config.workflow.rule-task-profile-id:}")
    private String technicalProfileId;

    private final Set<String> accepted = ConcurrentHashMap.newKeySet();
    private final ExecutorService executor = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "sinergia-rule-task");
        t.setDaemon(true);
        return t;
    });

    /** @return false se la stessa richiesta è già stata accettata (ritentativo dell'handler). */
    public boolean accept(String tenantId, String containerId, Long processInstanceId, Long workItemId) {
        String key = tenantId + "#" + containerId + "#" + workItemId;
        if (!accepted.add(key)) {
            return false;
        }
        executor.submit(() -> run(key, tenantId, containerId, processInstanceId, workItemId));
        return true;
    }

    void run(String key, String tenantId, String containerId, Long processInstanceId, Long workItemId) {
        ObjectId itemId = null;
        String collection = null;
        try {
            Map<String, String> vars = waitForCorrelation(processInstanceId, tenantId);
            itemId = new ObjectId(vars.get(WorkflowVariables.ITEM_ID));
            String rawCollection = vars.get(WorkflowVariables.COLLECTION);
            collection = rawCollection.endsWith("Instances") ? rawCollection : rawCollection + "Instances";
            String varTenant = vars.get(WorkflowVariables.TENANT_ID);
            if (varTenant != null && !varTenant.equals(tenantId)) {
                throw new IllegalStateException("tenant incoerente");
            }
            TaskSummaryDocument summary = waitForSummary(itemId, tenantId, collection, containerId, processInstanceId);
            NodeInstance nodeInstance = waitForNode(processInstanceId, tenantId, workItemId);
            NodeDefinition definition = engine.findNodeDefinition(containerId, summary.getProcessId(), nodeInstance, tenantId)
                    .orElseThrow(() -> new IllegalStateException("definizione del nodo non trovata"));
            ItemDocument document = itemPort.findById(itemId, tenantId, collection, ItemDocument.class).orElseThrow();
            String entityName = ItemWorkflowReconciler.entityNameOf(document, collection, entityUseCase, tenantId);
            SinergiaEntity entity = entityUseCase.findByNameLastVersion(entityName, tenantId);
            // Nodo, regola e legami appartengono alla versione con cui l'istanza è stata avviata, mai al
            // default corrente: dopo un cambio di default le pratiche esistenti proseguono invariate.
            // Se la versione non si risolve la regola non parte (nessun effetto sull'item).
            SinergiaWorkflow instanceWorkflow = WorkflowVersionResolver.forInstance(entity, containerId, summary.getProcessId());
            List<SinergiaNode> nodes = instanceWorkflow.getProcess().getNodes() == null
                    ? List.of() : instanceWorkflow.getProcess().getNodes();
            String uniqueId = definition.getUniqueId();
            SinergiaNode node = nodes.stream().filter(n -> n != null && uniqueId != null && uniqueId.equals(n.getUniqueId()))
                    .findFirst().orElseThrow(() -> new IllegalStateException("nodo '" + uniqueId
                            + "' non configurato nel workflow dell'istanza (" + containerId + ")"));
            if (node.getRuleId() == null) {
                throw new IllegalStateException("nessuna regola assegnata al nodo '" + uniqueId + "'");
            }
            Object result = execute(node, itemId, collection, tenantId, containerId, summary.getProcessId());
            Map<String, Object> results = new HashMap<>();
            if (result instanceof String s && WorkflowVariables.normalizeOutcome(s) != null) {
                results.put(WorkflowVariables.OUTCOME, WorkflowVariables.normalizeOutcome(s));
            }
            // Come per i task umani: le proprietà legate (anche quelle appena scritte dalla regola) vanno
            // nel processo prima del completamento, così i gateway successivi leggono i valori correnti.
            Map<String, Object> bound = boundValues(instanceWorkflow, itemId, tenantId, collection);
            if (!bound.isEmpty()) {
                engine.setProcessVariables(containerId, processInstanceId, bound, tenantId);
            }
            engine.completeWorkItem(containerId, processInstanceId, workItemId, results, tenantId);
            log.info("Regola '{}' eseguita per l'item {} (istanza {}, work item {})", node.getRuleName(), itemId, processInstanceId, workItemId);
        } catch (StaleWorkItemException e) {
            // Già completato o annullato (richiesta ripetuta): l'item non va toccato.
            log.info("Richiesta regola ignorata: {}", e.getMessage());
            accepted.remove(key);
        } catch (Exception e) {
            Throwable root = e.getCause() != null && e instanceof java.lang.reflect.InvocationTargetException ? e.getCause() : e;
            log.error("Regola del workflow non riuscita (istanza {}, work item {}): {}", processInstanceId, workItemId, root.toString(), root);
            if (itemId != null && collection != null) {
                try {
                    workflowUseCase.markRuleTaskFailure(itemId, tenantId, collection, root.getMessage() != null ? root.getMessage() : root.toString());
                } catch (RuntimeException inner) {
                    log.warn("Errore della regola non registrato sull'item {}: {}", itemId, inner.getMessage());
                }
            }
            accepted.remove(key);
        }
    }

    private Object execute(SinergiaNode node, ObjectId itemId, String collection, String tenantId, String containerId, String processId)
            throws Exception {
        if (technicalUserId == null || technicalUserId.isBlank() || technicalProfileId == null || technicalProfileId.isBlank()) {
            throw new IllegalStateException("profilo tecnico per le regole di workflow non configurato");
        }
        Rule rule = ruleUseCase.findById(node.getRuleId(), tenantId);
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put(CURRENT_USER, technicalUserId);
        userInfo.put(CURRENT_PROFILE, technicalProfileId);
        Item item = sdkUseCase.getItemById(itemId, collection, tenantId);
        item.setContexVariable(tenantId, containerId, processId, userInfo);
        Map<String, Object> parameters = new HashMap<>();
        parameters.put(ITEM_LIST, List.of(item));
        parameters.put(PROPERTY_TASK_ID, item.getWorkflowTaskId());
        parameters.put(PROPERTY_INSTANCE_ID, item.getWorkflowInstanceId());
        parameters.put(TENANT_ID, tenantId);
        parameters.put(CONTAINER_ID, containerId);
        parameters.put(PROCESS_ID, processId);
        parameters.put(CURRENT_USER_INFO, userInfo);
        return codeEngineOutPort.executeRule(rule.getName(), rule.getCode(), parameters);
    }

    /** Valori delle proprietà legate, letti dall'item persistito dopo la regola. */
    private Map<String, Object> boundValues(SinergiaWorkflow workflow, ObjectId itemId, String tenantId, String collection) {
        if (workflow.getDataBindings() == null || workflow.getDataBindings().isEmpty()) {
            return Map.of();
        }
        return itemPort.findById(itemId, tenantId, collection, ItemDocument.class)
                .map(ItemDocument::getData)
                .map(data -> WorkflowVariables.boundValues(workflow.getDataBindings(), data))
                .orElse(Map.of());
    }

    /** L'handler parte dentro la transazione di KIE: variabili, nodo e riepilogo possono comparire con qualche secondo di ritardo. */
    private Map<String, String> waitForCorrelation(Long processInstanceId, String tenantId) throws InterruptedException {
        for (int i = 0; i < WAIT_ATTEMPTS; i++) {
            Map<String, String> vars = engine.getProcessVariables(processInstanceId, tenantId);
            String raw = vars.get(WorkflowVariables.ITEM_ID);
            if (raw != null && ObjectId.isValid(raw) && vars.get(WorkflowVariables.COLLECTION) != null) {
                return vars;
            }
            Thread.sleep(WAIT_MS);
        }
        throw new IllegalStateException("variabili di correlazione assenti: il processo deve dichiarare le variabili sinergia*");
    }

    private TaskSummaryDocument waitForSummary(ObjectId itemId, String tenantId, String collection, String containerId, Long pid)
            throws InterruptedException {
        for (int i = 0; i < WAIT_ATTEMPTS; i++) {
            Optional<ItemDocument> item = itemPort.findById(itemId, tenantId, collection, ItemDocument.class);
            TaskSummaryDocument s = item.map(ItemDocument::getTaskSummary).orElse(null);
            if (s != null && pid.equals(s.getProcessInstanceId()) && containerId.equals(s.getContainerId())) {
                return s;
            }
            Thread.sleep(WAIT_MS);
        }
        throw new IllegalStateException("l'item non risulta collegato a questa istanza del processo");
    }

    private NodeInstance waitForNode(Long pid, String tenantId, Long workItemId) throws InterruptedException {
        for (int i = 0; i < WAIT_ATTEMPTS; i++) {
            Optional<NodeInstance> found = engine.findActiveNodeInstances(pid, tenantId).stream()
                    .filter(n -> workItemId.equals(n.getWorkItemId())).findFirst();
            if (found.isPresent()) {
                return found.get();
            }
            Thread.sleep(WAIT_MS);
        }
        throw new StaleWorkItemException("work item " + workItemId + " non più attivo");
    }

    private static final class StaleWorkItemException extends RuntimeException {
        StaleWorkItemException(String message) {
            super(message);
        }
    }
}
