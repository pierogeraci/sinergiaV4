package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.BpmnContainerPort;
import it.csa.sinergia.engine.application.outputport.WorkflowItemUsagePort;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaWorkflowEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.WorkflowInUseException;
import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;
import org.kie.server.api.model.definition.NodeDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class WorkflowService implements WorkflowUseCase {

    private static final Logger log = LoggerFactory.getLogger(WorkflowService.class);

    private final SinergiaWorkflowUseCase zoonWorkflowUseCase;
    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final Workflow2EntityUseCase workflow2EntityUseCase;
    private final Policy2WorkflowUseCase policy2WorkflowUseCase;
    private final EventHandler eventOutputPort;
    private final BpmnContainerPort containers;
    private final WorkflowItemUsagePort itemUsage;

    public WorkflowService(SinergiaEntityUseCase sinergiaEntityUseCase, Workflow2EntityUseCase workflow2EntityUseCase, Policy2WorkflowUseCase policy2WorkflowUseCase, EventHandler eventOutputPort, SinergiaWorkflowUseCase zoonWorkflowUseCase, BpmnContainerPort containers, WorkflowItemUsagePort itemUsage) {
        this.sinergiaEntityUseCase = sinergiaEntityUseCase;
        this.workflow2EntityUseCase = workflow2EntityUseCase;
        this.policy2WorkflowUseCase = policy2WorkflowUseCase;
        this.eventOutputPort = eventOutputPort;
        this.zoonWorkflowUseCase = zoonWorkflowUseCase;
        this.containers = containers;
        this.itemUsage = itemUsage;
    }


    /**
     * Restituisce tutti i workflow associati a una specifica entità.
     *
     * @param entityId id dell'entità
     * @param tenantId identificativo del tenant
     * @return         lista dei workflow dell'entità
     * @throws IllegalArgumentException se entityId è nullo
     */
    @Override
    public List<SinergiaWorkflow> getAllWorkflowsByEntityId(ObjectId entityId, String tenantId) {
        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);

        return entity.getWorkflows();
    }

    /**
     * Crea un nuovo workflow per l'entità indicata, creando anche le relazioni Workflow2Entity e Policy2Workflow.
     *
     * @param workflow    workflow da creare
     * @param entityId    id dell'entità a cui associare il workflow
     * @param tenantId    identificativo del tenant
     * @param currentUser utente che effettua l'operazione
     * @return            workflow creato e associato alla nuova versione dell'entità
     * @throws IllegalArgumentException           se parametri obbligatori sono null o non validi
     * @throws BusinessRuleViolationException     se le regole di creazione non sono rispettate
     */
    @Override
    public SinergiaWorkflow create(SinergiaWorkflow workflow, ObjectId entityId, String tenantId, String currentUser) {
        validateWorkflowForCreation(workflow, entityId, tenantId);

        if (workflow.getId() == null) {
            workflow.setId(new ObjectId());
        }
        if (workflow.getProcess().getId() == null) {
            workflow.getProcess().setId(new ObjectId());
        }
        workflow.getProcess().getNodes().forEach(node -> {
            if (node.getId() == null) {
                node.setId(new ObjectId());
            }
        });

        createNewWorkflow2EntityRelation(workflow, tenantId, currentUser);
        createPolicy2WorkflowRelation(workflow, tenantId, currentUser);

        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);
        entity.getWorkflows().add(workflow);

        SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(entity, tenantId, currentUser);
        if (updatedSinergiaEntity == null) {
            throw new BusinessRuleViolationException("Failed to update SinergiaEntity with ID " + entityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
        }

        ObjectId newSinergiaEntityId = updatedSinergiaEntity.getId();
        SinergiaWorkflow createdWorkflow = findByIdAndEntityId(workflow.getId(), newSinergiaEntityId, tenantId);
        createdWorkflow.setEntityId(newSinergiaEntityId);
        publishCreateEvent(createdWorkflow, tenantId, currentUser);

        return createdWorkflow;
    }

    /**
     * Recupera un workflow per id verificando che sia associato all'entità indicata.
     *
     * @param id       id del workflow
     * @param entityId id dell'entità a cui deve appartenere
     * @param tenantId identificativo del tenant
     * @return         workflow trovato
     * @throws IllegalArgumentException          se id o entityId sono null
     * @throws ResourceNotFoundBusinessException se il workflow non è associato all'entità o non esiste
     */
    @Override
    public SinergiaWorkflow findByIdAndEntityId(ObjectId id, ObjectId entityId, String tenantId) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        Workflow2Entity workflow2Entity = workflow2EntityUseCase.findByWorkflowId(id, tenantId);
        if (workflow2Entity == null || !workflow2Entity.getChildrenIds().contains(entityId)) {
            throw new ResourceNotFoundBusinessException("Workflow with ID " + id + " not found for entity ID " + entityId, RESOURCE_NOT_FOUND_ERROR_CODE);
        }

        return sinergiaEntityUseCase.findById(entityId, tenantId).getWorkflows().stream()
                .filter(workflow -> workflow.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundBusinessException("Workflow with ID " + id + " not found", RESOURCE_NOT_FOUND_ERROR_CODE));
    }

    /**
     * Trova un workflow per nome tra tutti i workflow presenti nel tenant.
     *
     * @param name     nome del workflow
     * @param tenantId identificativo del tenant
     * @return         Optional con il workflow se trovato, altrimenti vuoto
     * @throws IllegalArgumentException se il nome è nullo o vuoto
     */
    @Override
    public Optional<SinergiaWorkflow> findByName(String name, String tenantId) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException(BUSINESS_RULE_VIOLATION_NAME_NULL_ERROR_CODE);
        }

        List<SinergiaWorkflow> all = findAll(tenantId);
        return all.stream()
                .filter(workflow -> workflow.getName().equals(name))
                .findFirst();
    }

    /**
     * Restituisce tutti i workflow presenti nel tenant, ricostruiti a partire dalle relazioni.
     *
     * @param tenantId identificativo del tenant
     * @return         lista di workflow presenti nel tenant
     */
    @Override
    public List<SinergiaWorkflow> findAll(String tenantId) {
        List<Workflow2Entity> allRelations = workflow2EntityUseCase.findAll(tenantId);
        return allRelations.stream()
                .map(workflow2Entity -> findInCurrentEntity(workflow2Entity, tenantId))
                .flatMap(Optional::stream)
                .toList();
    }

    /**
     * Risolve il workflow di una relazione cercandolo fra le entità in vigore che la relazione elenca.
     * Una relazione può puntare soltanto a versioni ritirate dell'entità (ad esempio dopo l'eliminazione
     * del workflow): in quel caso il workflow non fa più parte della configurazione corrente e viene
     * escluso, invece di far fallire con un 404 ogni operazione che elenca i workflow del tenant.
     */
    private Optional<SinergiaWorkflow> findInCurrentEntity(Workflow2Entity relation, String tenantId) {
        for (ObjectId entityId : relation.getChildrenIds()) {
            try {
                return Optional.of(findByIdAndEntityId(relation.getWorkflowId(), entityId, tenantId));
            } catch (ResourceNotFoundBusinessException ex) {
                log.debug("Workflow {} non risolto nell'entità {}: {}", relation.getWorkflowId(), entityId, ex.getMessage());
            }
        }
        log.warn("Relazione Workflow2Entity {} ignorata: il workflow {} non appartiene ad alcuna entità in vigore fra {}",
                relation.getId(), relation.getWorkflowId(), relation.getChildrenIds());
        return Optional.empty();
    }

    /**
     * Aggiorna un workflow creando una nuova istanza e riallineando relazioni e default sull'entità.
     * Se versioning è true, viene creata una nuova versione dell'entità; altrimenti si aggiorna in-place.
     *
     * @param workflow    workflow con le nuove informazioni
     * @param entityId    id dell'entità proprietaria del workflow
     * @param tenantId    identificativo del tenant
     * @param currentUser utente che effettua l'operazione
     * @param versioning  se true, crea nuova versione dell'entità; se false, aggiornamento semplice
     * @return            workflow aggiornato associato all'id (eventualmente nuovo) dell'entità
     * @throws IllegalArgumentException       se parametri necessari sono null
     * @throws BusinessRuleViolationException in caso di violazioni di regole di aggiornamento
     */
    @Override
    public SinergiaWorkflow update(SinergiaWorkflow workflow, ObjectId entityId, String tenantId, String currentUser, boolean versioning) {
        validateWorkflowForUpdate(workflow, entityId, tenantId);

        Workflow2Entity existingRelation = workflow2EntityUseCase.findByWorkflowId(workflow.getId(), tenantId);

        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);
        
        
        ObjectId oldWorkflowId = workflow.getId();
        workflow.setId(new ObjectId());
        ObjectId newWorkflowId = workflow.getId();
        
        if (workflow.getProcess().getId() == null) {
            workflow.getProcess().setId(new ObjectId());
        }

        // Loop through all workflows in the entity and update their modification metadata if applicable
        entity.getWorkflows().forEach(existingWorkflow -> {
            if (existingWorkflow.getId().equals(oldWorkflowId)) {
                workflow.setModificationUser(currentUser);
                workflow.setModificationDate(new java.util.Date());
                workflow.setCreationUser(existingWorkflow.getCreationUser());
                workflow.setCreationDate(existingWorkflow.getCreationDate());

                if (workflow.getProcess() != null) {
                    workflow.getProcess().getNodes().forEach(node -> {
                        if (node.getId() == null) {
                            node.setId(new ObjectId());
                        }
                    });
                }
            }
        });

        workflow.getProcess().getNodes().forEach(node -> {
            if (node.getId() == null) {
                node.setId(new ObjectId());
            }
        });

        createNewWorkflow2EntityRelation(workflow, tenantId, currentUser);
        updatePolicy2WorkflowRelation(workflow, oldWorkflowId, tenantId, currentUser);

        entity.getWorkflows().removeIf(w -> w.getId().equals(oldWorkflowId));
        entity.getWorkflows().add(workflow);

        if (entity.getDefaultWorkflowId() != null && entity.getDefaultWorkflowId().equals(oldWorkflowId)) {
            entity.setDefaultWorkflowId(newWorkflowId);
        }

        ObjectId newEntityId = versioning ? sinergiaEntityUseCase.update(entity, tenantId, currentUser).getId() : sinergiaEntityUseCase.simpleUpdate(entity, tenantId, currentUser).getId();
        if (existingRelation.getChildrenIds().contains(entityId)) {
            workflow2EntityUseCase.removeChildFromWorkflow(existingRelation.getId(), entityId, tenantId, currentUser);
        }

        SinergiaWorkflow updatedWorkflow = findByIdAndEntityId(newWorkflowId, newEntityId, tenantId);
        updatedWorkflow.setEntityId(newEntityId);
        
        publishUpdateEvent(updatedWorkflow, tenantId, currentUser);

        return updatedWorkflow;
    }

    /**
     * Elimina un workflow dall'entità indicata e aggiorna le relazioni Policy2Workflow.
     *
     * @param id          id del workflow da eliminare
     * @param entityId    id dell'entità proprietaria del workflow
     * @param tenantId    identificativo del tenant
     * @param currentUser utente che effettua l'operazione
     * @return            id della nuova versione dell'entità risultante dall'eliminazione
     * @throws IllegalArgumentException          se id o entityId sono null
     * @throws ResourceNotFoundBusinessException se il workflow non esiste o non è associato all'entità
     */
    @Override
    public ObjectId deleteById(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        validateWorkflowForDeletion(id, entityId, tenantId);

        SinergiaWorkflow workflowToDelete = findByIdAndEntityId(id, entityId, tenantId);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);

        policy2WorkflowUseCase.findByChildId(id, tenantId).forEach(policy2Workflow -> {
            policy2WorkflowUseCase.removeChildFromPolicy(policy2Workflow.getId(), id, tenantId, currentUser);
        });

        entity.getWorkflows().removeIf(workflow -> workflow.getId().equals(id));
        SinergiaEntity newEntity = sinergiaEntityUseCase.update(entity, tenantId, currentUser);

        // Il versionamento riallinea solo i workflow ancora presenti: senza questo passaggio la
        // relazione del workflow eliminato resterebbe sulla versione ritirata dell'entità.
        Workflow2Entity relation = workflow2EntityUseCase.findByWorkflowId(id, tenantId);
        if (relation.getChildrenIds() != null && relation.getChildrenIds().contains(entityId)) {
            workflow2EntityUseCase.removeChildFromWorkflow(relation.getId(), entityId, tenantId, currentUser);
        }

        publishDeletionEvent(workflowToDelete, tenantId, currentUser);

        return newEntity.getId();
    }

    private void createNewWorkflow2EntityRelation(SinergiaWorkflow zoonWorkflow, String tenantId, String currentUser) {
        Workflow2Entity newRelation = new Workflow2Entity(new ObjectId(), zoonWorkflow.getId(), new ArrayList<>());
        workflow2EntityUseCase.create(newRelation, tenantId, currentUser);
    }

    private void createPolicy2WorkflowRelation(SinergiaWorkflow zoonWorkflow, String tenantId, String currentUser) {
        if (zoonWorkflow.getProcess() == null || zoonWorkflow.getProcess().getNodes() == null) {
            return;
        }
        zoonWorkflow.getProcess().getNodes().forEach(node -> {
            ObjectId policyId = node.getPolicyId();
            if (policyId != null) {
                Policy2Workflow policy2Workflow = policy2WorkflowUseCase.findByPolicyId(policyId, tenantId);
                policy2WorkflowUseCase.addChildToPolicy(policy2Workflow.getId(), zoonWorkflow.getId(), tenantId, currentUser);
            }
        });
    }

    private void updatePolicy2WorkflowRelation(SinergiaWorkflow zoonWorkflow, ObjectId oldId, String tenantId, String currentUser) {
        if (zoonWorkflow.getProcess() == null || zoonWorkflow.getProcess().getNodes() == null) {
            return;
        }
        zoonWorkflow.getProcess().getNodes().forEach(node -> {
            ObjectId policyId = node.getPolicyId();
            if (policyId != null) {
                Policy2Workflow policy2Workflow = policy2WorkflowUseCase.findByPolicyId(policyId, tenantId);
                if (policy2Workflow.getChildrenIds().contains(oldId)) {
                    policy2WorkflowUseCase.removeChildFromPolicy(policy2Workflow.getId(), oldId, tenantId, currentUser);
                }
                if (!policy2Workflow.getChildrenIds().contains(zoonWorkflow.getId())) {
                    policy2WorkflowUseCase.addChildToPolicy(policy2Workflow.getId(), zoonWorkflow.getId(), tenantId, currentUser);
                }
            }
        });
    }

    private void publishCreateEvent(SinergiaWorkflow createdZoonWorkflow, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaWorkflowEvent(this, createdZoonWorkflow, "/createZoonWorkflow", "SinergiaWorkflowCreated", tenantId, currentUser));
    }

    private void publishUpdateEvent(SinergiaWorkflow updatedZoonWorkflow, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaWorkflowEvent(this, updatedZoonWorkflow, "/updateZoonWorkflow", "SinergiaWorkflowUpdated", tenantId, currentUser));
    }

    private void publishDeletionEvent(SinergiaWorkflow property, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaWorkflowEvent(this, property, "/deleteZoonWorkflow", "SinergiaWorkflowDeleted", tenantId, currentUser));
    }


    private void validateWorkflowForCreation(SinergiaWorkflow workflow, ObjectId entityId, String tenantId) {
        if (workflow == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        if (workflow.getName() == null || workflow.getName().isEmpty()) {
            throw new BusinessRuleViolationException("Workflow name cannot be null or empty.", BUSINESS_RULE_VIOLATION_NAME_NULL_ERROR_CODE);
        }
        WorkflowVariables.validate(workflow.getDataBindings(), sinergiaEntityUseCase.findById(entityId, tenantId));
        validateUniqueProcess(workflow, entityId, tenantId);

        if (workflow2EntityUseCase.findAll(tenantId).stream().anyMatch(workflow2Entity -> workflow2Entity.getWorkflowId().equals(workflow.getId()))) {
            throw new BusinessRuleViolationException("Workflow with ID " + workflow.getId() + " already exists.", BUSINESS_RULE_VIOLATION_ID_ALREADY_EXISTS_ERROR_CODE);
        }

        findByName(workflow.getName(), tenantId)
                .ifPresent(existingWorkflow -> {
                    throw new BusinessRuleViolationException("Workflow with name " + workflow.getName() + " already exists.", BUSINESS_RULE_VIOLATION_NAME_ALREADY_EXISTS_ERROR_CODE);
                });
    }

    private void validateWorkflowForUpdate(SinergiaWorkflow workflow, ObjectId entityId, String tenantId) {
        if (workflow == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaWorkflow existingWorkflow = findByIdAndEntityId(workflow.getId(), entityId, tenantId);
        if (!existingWorkflow.getName().equals(workflow.getName())) {
            throw new BusinessRuleViolationException("Workflow name cannot be changed.", BUSINESS_RULE_VIOLATION_NAME_IMMUTABILITY_ERROR_CODE);
        }
        WorkflowVariables.validate(workflow.getDataBindings(), sinergiaEntityUseCase.findById(entityId, tenantId));
        validateUniqueProcess(workflow, entityId, tenantId);
        SinergiaProcess before = existingWorkflow.getProcess();
        SinergiaProcess after = workflow.getProcess();
        boolean sameProcess = before != null && after != null
                && java.util.Objects.equals(before.getContainer(), after.getContainer())
                && java.util.Objects.equals(before.getJbpmId(), after.getJbpmId());
        ensureUnused(existingWorkflow, sinergiaEntityUseCase.findById(entityId, tenantId), tenantId, sameProcess);
    }

    private void validateWorkflowForDeletion(ObjectId id, ObjectId entityId, String tenantId) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaWorkflow workflow = findByIdAndEntityId(id, entityId, tenantId);

        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);
        if (entity.getDefaultWorkflowId() != null && entity.getDefaultWorkflowId().equals(id)) {
            throw new BusinessRuleViolationException("Cannot delete the default workflow for entity ID " + entityId, BUSINESS_RULE_VIOLATION_CANNOT_DELETE_DEFAULT_WORKFLOW_ERROR_CODE);
        }
        ensureUnused(workflow, entity, tenantId);
    }

    private void validateUniqueProcess(SinergiaWorkflow workflow, ObjectId entityId, String tenantId) {
        SinergiaProcess process = workflow.getProcess();
        if (process == null || process.getContainer() == null || process.getContainer().isBlank()
                || process.getJbpmId() == null || process.getJbpmId().isBlank()) {
            throw new WorkflowInUseException("Selezionare un container e una definizione di processo.",
                    "WORKFLOW_IDENTITY_REQUIRED");
        }
        List<SinergiaWorkflow> workflows = sinergiaEntityUseCase.findById(entityId, tenantId).getWorkflows();
        if (workflows != null && workflows.stream().anyMatch(w -> w != null
                && !java.util.Objects.equals(w.getId(), workflow.getId()) && w.getProcess() != null
                && process.getContainer().equals(w.getProcess().getContainer())
                && process.getJbpmId().equals(w.getProcess().getJbpmId()))) {
            throw new WorkflowInUseException("Esiste già una configurazione per questo container e processo "
                    + "nell'entità. Usare un container univoco per la nuova versione.",
                    "WORKFLOW_PROCESS_ALREADY_CONFIGURED");
        }
    }

    private void ensureUnused(SinergiaWorkflow workflow, SinergiaEntity entity, String tenantId) {
        ensureUnused(workflow, entity, tenantId, false);
    }

    private void ensureUnused(SinergiaWorkflow workflow, SinergiaEntity entity, String tenantId,
                              boolean allowUnstarted) {
        SinergiaProcess process = workflow.getProcess();
        if (process == null || process.getContainer() == null || process.getContainer().isBlank()
                || process.getJbpmId() == null || process.getJbpmId().isBlank()) {
            throw usageUnavailable();
        }
        boolean used;
        try {
            // Il container è spesso condiviso da più entità: contano solo le istanze attive/sospese
            // legate a pratiche di questa entità. Istanze KIE senza pratica collegata non bloccano.
            used = (allowUnstarted
                    ? itemUsage.hasStartedOpenItems(tenantId, entity.getEntityName(),
                        process.getContainer(), process.getJbpmId())
                    : itemUsage.hasOpenItems(tenantId, entity.getEntityName(),
                        process.getContainer(), process.getJbpmId()))
                    || itemUsage.referencesProcessInstances(tenantId, entity.getEntityName(),
                    process.getContainer(), process.getJbpmId(),
                    containers.listActiveInstanceIds(tenantId, process.getContainer()));
        } catch (RuntimeException ex) {
            // Un errore di lettura non dimostra che il workflow sia inutilizzato.
            throw usageUnavailable();
        }
        if (used) {
            throw new WorkflowInUseException("Impossibile eliminare o sostituire il workflow: "
                    + "esistono pratiche aperte o istanze attive/sospese di questa entità. "
                    + "Il cambio del predefinito non sposta le pratiche esistenti. "
                    + "Conservare questa configurazione fino alla loro chiusura; "
                    + "per le nuove pratiche creare un workflow con un container distinto.",
                    "WORKFLOW_IN_USE");
        }
    }

    private WorkflowInUseException usageUnavailable() {
        return new WorkflowInUseException("Impossibile verificare l'utilizzo del workflow. "
                + "Nessuna modifica eseguita: riprovare quando i servizi sono disponibili.",
                "WORKFLOW_USAGE_UNAVAILABLE");
    }

    @Override
    /**
     * Restituisce le informazioni del nodo di processo (SinergiaNode) dato un taskId per l'entità indicata.
     *
     * @param taskId   identificativo del task del workflow (engine)
     * @param entityId id dell'entità proprietaria del workflow
     * @param tenantId identificativo del tenant
     * @return         nodo SinergiaNode corrispondente, se presente
     * @throws IllegalArgumentException          se entityId è nullo
     * @throws ResourceNotFoundBusinessException se l'entità o il workflow di riferimento non esistono
     */
    public SinergiaNode getZoonProcessNodeInfoByTaskId(Long taskId, ObjectId entityId, String tenantId) {

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(entityId, tenantId);
        ObjectId defaultWorkflowId = sinergiaEntity.getDefaultWorkflowId();
        List<SinergiaWorkflow> allWorkflowsByEntityId = getAllWorkflowsByEntityId(entityId, tenantId);

        Optional<SinergiaWorkflow> first = allWorkflowsByEntityId.stream().filter(w -> w.getId().equals(defaultWorkflowId)).findFirst();

        if (first.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Default workflow not found for entity ID " + entityId, RESOURCE_NOT_FOUND_ERROR_CODE);
        }

        SinergiaWorkflow zoonWorkflow = first.get();
        List<SinergiaNode> nodes = zoonWorkflow.getProcess().getNodes();

        NodeDefinition nodeDefinitionsByTaskId = zoonWorkflowUseCase.getNodeDefinitionsByTaskId(tenantId, taskId);

        Optional<SinergiaNode> matchingNode = nodes.stream()
                .filter(node -> node.getUniqueId().equals(nodeDefinitionsByTaskId.getUniqueId()))
                .findFirst();

        if (matchingNode.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Node not found for task ID " + taskId, RESOURCE_NOT_FOUND_ERROR_CODE);
        }

        return matchingNode.get();

    }
}
