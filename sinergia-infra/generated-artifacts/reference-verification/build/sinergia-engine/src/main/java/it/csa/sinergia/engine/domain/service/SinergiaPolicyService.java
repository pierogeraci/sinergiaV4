package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.mapper.SinergiaPolicyMapper;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaPolicyEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ReferenceResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

/**
 * Servizio di gestione delle Policy applicative.
 *
 * Responsabilità:
 * - Creazione, aggiornamento, eliminazione e ricerca delle policy associate alle entità;
 * - Gestione delle relazioni Policy↔Entity, Policy↔Workflow e Job↔Policy;
 * - Pubblicazione di eventi di dominio a seguito delle operazioni CRUD;
 * - Risoluzione dei principali (ruoli, gruppi, profili, componenti) in base al tipo di sorgente delle policy.
 *
 * Tutti i metodi validano gli input e sollevano eccezioni di dominio in caso di violazioni o risorse mancanti.
 */
@Slf4j
public class SinergiaPolicyService implements SinergiaPolicyUseCase {

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final WorkflowUseCase workflowUseCase;
    private final Policy2EntityUseCase policy2EntityUseCase;
    private final Job2PolicyUseCase job2PolicyUseCase;
    private final Policy2WorkflowUseCase policy2WorkflowUseCase;
    private final Workflow2EntityUseCase workflow2EntityUseCase;
    private final EventHandler eventOutputPort;
    private final SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase;
    private final RuleUseCase ruleUseCase;
    private final IdentityManagement identityService;
    private final RoleManagementInterface roleManagementInterface;

    public SinergiaPolicyService(SinergiaEntityUseCase sinergiaEntityUseCase, WorkflowUseCase workflowUseCase, Policy2EntityUseCase policy2EntityUseCase, Job2PolicyUseCase job2PolicyUseCase, Policy2WorkflowUseCase policy2WorkflowUseCase, Workflow2EntityUseCase workflow2EntityUseCase, EventHandler eventOutputPort, SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase, RuleUseCase ruleUseCase, IdentityManagement identityService, RoleManagementInterface roleManagementInterface) {
        this.sinergiaEntityUseCase = sinergiaEntityUseCase;
        this.workflowUseCase = workflowUseCase;
        this.policy2EntityUseCase = policy2EntityUseCase;
        this.job2PolicyUseCase = job2PolicyUseCase;
        this.policy2WorkflowUseCase = policy2WorkflowUseCase;
        this.workflow2EntityUseCase = workflow2EntityUseCase;
        this.eventOutputPort = eventOutputPort;
        this.zoonApplicationRoleUseCase = zoonApplicationRoleUseCase;
        this.ruleUseCase = ruleUseCase;
        this.identityService = identityService;
        this.roleManagementInterface = roleManagementInterface;
    }

    /**
     * Restituisce tutte le policy associate all'entità indicata.
     *
     * Valida l'identificativo dell'entità e carica l'entità per ottenere la lista delle policy
     * impostando l'entityId su ciascun elemento restituito.
     *
     * @param entityId id dell'entità
     * @param tenantId id del tenant per la segregazione multi-tenant
     * @return lista di policy dell'entità
     * @throws IllegalArgumentException se entityId è nullo
     */
    @Override
    public List<SinergiaPolicy> getAllPoliciesByEntityId(ObjectId entityId, String tenantId) {
        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);

        return entity.getPolicies().stream().peek(p -> p.setEntityId(entityId)).toList();
    }

    /**
     * Crea una nuova policy per l'entità indicata e aggiorna tutte le relazioni correlate.
     *
     * Flusso:
     * - Validazione input e regole di business;
     * - Creazione relazioni Policy→Entity e Policy→Workflow;
     * - Inserimento della policy nell'entità e salvataggio;
     * - Allineamento delle relazioni Job→Policy per i job coinvolti;
     * - Pubblicazione dell'evento di creazione.
     *
     * @param policy      policy da creare
     * @param entityId    id dell'entità proprietaria
     * @param tenantId    id del tenant
     * @param currentUser utente operatore
     * @return la policy creata, completa di riferimenti aggiornati
     * @throws IllegalArgumentException        se parametri obbligatori sono null
     * @throws BusinessRuleViolationException  in caso di violazioni di regole di dominio
     */
    @Override
    public SinergiaPolicy create(SinergiaPolicy policy, ObjectId entityId, String tenantId, String currentUser) {
        validatePolicyForCreation(policy, entityId, tenantId);

        if (policy.getId() == null) {
            policy.setId(new ObjectId());
            policy.setCreationDate(Date.from(Instant.now()));
            policy.setCreationUser(currentUser);
            policy.setModificationDate(Date.from(Instant.now()));
            policy.setModificationUser(currentUser);
        }
        // Chiave stabile decisa dal server: sopravvive alle modifiche, che cambiano l'id.
        policy.setKey(policy.getId().toHexString());

        createNewPolicy2EntityRelation(policy, tenantId, currentUser);
        createNewPolicy2WorkflowRelation(policy, tenantId, currentUser);

        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);
        entity.getPolicies().add(policy);

        SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(entity, tenantId, currentUser);
        if (updatedSinergiaEntity == null) {
            throw new BusinessRuleViolationException("Failed to update SinergiaEntity with ID " + entityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
        }

        getAllJobsFromPolicy(policy).forEach(job -> {
            Job2Policy j2p = findOrCreateJob2Policy(job, tenantId, currentUser);
            if (!j2p.getChildrenIds().contains(policy.getId())) {
                job2PolicyUseCase.addChildToPolicy(j2p.getId(), policy.getId(), tenantId, currentUser);
            }
        });

        ObjectId newSinergiaEntityId = updatedSinergiaEntity.getId();
        SinergiaPolicy createdPolicy = findByIdAndEntityId(policy.getId(), newSinergiaEntityId, tenantId);
        createdPolicy.setEntityId(newSinergiaEntityId);

        publishCreateEvent(createdPolicy, tenantId, currentUser);
        return createdPolicy;

    }

    /**
     * Recupera una policy per id, verificando che sia associata all'entità indicata.
     *
     * Esegue una verifica sulla relazione Policy2Entity e, se presente, restituisce la policy
     * dall'entità impostando l'entityId sul risultato.
     *
     * @param id       id della policy
     * @param entityId id dell'entità proprietaria
     * @param tenantId id del tenant
     * @return la policy trovata
     * @throws IllegalArgumentException          se id o entityId sono null
     * @throws ResourceNotFoundBusinessException se la relazione o la policy non esistono
     */
    @Override
    public SinergiaPolicy findByIdAndEntityId(ObjectId id, ObjectId entityId, String tenantId) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        Policy2Entity policy2Entity = policy2EntityUseCase.findByPolicyId(id, tenantId);
        if (policy2Entity == null || !policy2Entity.getChildrenIds().contains(entityId)) {
            throw new ResourceNotFoundBusinessException("Policy2Entity relation not found for Policy ID " + id + " and Entity ID " + entityId, RESOURCE_NOT_FOUND_ERROR_CODE);
        }

        return sinergiaEntityUseCase.findById(entityId, tenantId).getPolicies().stream().filter(policy -> policy.getId().equals(id)).peek(p -> p.setEntityId(entityId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("Policy with ID " + id + " not found in Entity with ID " + entityId, RESOURCE_NOT_FOUND_ERROR_CODE));
    }

    /**
     * Cerca una policy per nome all'interno di una specifica entità.
     *
     * Nota: implementazione attuale non fornita in questo servizio; la risoluzione è demandata ad altri componenti.
     *
     * @param entityId id dell'entità in cui cercare
     * @param name     nome della policy
     * @param tenantId id del tenant
     * @return Optional vuoto o contenente la policy se trovata
     */
    @Override
    public Optional<SinergiaPolicy> findByName(String entityId, String name, String tenantId) {
        return Optional.empty();
    }

    /**
     * Restituisce tutte le policy presenti nel sistema per il tenant indicato.
     *
     * @param tenantId id del tenant
     * @return lista di policy (eventualmente vuota)
     */
    @Override
    public List<SinergiaPolicy> findAll(String tenantId) {
        return List.of();
    }

    /**
     * Verifica l'esistenza di una policy con un dato nome per una specifica entità.
     *
     * @param entityId id dell'entità
     * @param name     nome della policy da verificare
     * @param tenantId id del tenant
     * @return true se la policy esiste, false altrimenti
     * @throws IllegalArgumentException se il nome è nullo o vuoto
     */
    @Override
    public boolean existsPolicy(String entityId, String name, String tenantId) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException(BUSINESS_RULE_VIOLATION_NAME_NULL_ERROR_CODE);
        }

        SinergiaEntity entity = sinergiaEntityUseCase.findByPolicyNameAndEntity(entityId,name, tenantId);
        return entity != null;
    }

    public Optional<SinergiaPolicy> findByName(String name, String tenantId) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException(BUSINESS_RULE_VIOLATION_NAME_NULL_ERROR_CODE);
        }

        List<SinergiaPolicy> all = findAll(tenantId);
        return all.stream().filter(policy -> policy.getName().equalsIgnoreCase(name)).findFirst();
    }

    /*@Override
    public List<SinergiaPolicy> findAll(String tenantId) {
        List<Policy2Entity> allRelation = policy2EntityUseCase.findAll(tenantId);
        return allRelation.stream().map(policy2Entity -> findByIdAndEntityId(policy2Entity.getPolicyId(), policy2Entity.getChildrenIds().get(0), tenantId)).toList();
    }*/



    /**
     * Restituisce tutte le policy che hanno l'id indicato come riferimento (utility per relazioni inverse).
     *
     * @param policyId id della policy
     * @param tenantId id del tenant
     * @return lista di policy collegate
     * @throws IllegalArgumentException se policyId è nullo
     */
    @Override
    public List<SinergiaPolicy> findByPolicyId(ObjectId policyId, String tenantId) {
        if (policyId == null) {
            throw new IllegalArgumentException(BUSINESS_RULE_VIOLATION_NAME_NULL_ERROR_CODE);
        }

        Policy2Entity relations = policy2EntityUseCase.findByPolicyId(policyId, tenantId);

        List<SinergiaPolicy> policies = new ArrayList<>();

        for (ObjectId entityId : relations.getChildrenIds()) {
            try {
                policies.add(findByIdAndEntityId(policyId, entityId, tenantId));
            } catch (ResourceNotFoundBusinessException e) {
                // Residuo della relazione: entità cancellata, versione ritirata o policy non più
                // presente nella definizione. Non deve bloccare le altre entità collegate.
                log.warn("Policy {}: entità collegata {} ignorata perché non risolvibile ({})",
                        policyId, entityId, e.getMessage());
            }
        }
        return policies;
    }

    /**
     * Aggiorna una policy esistente dell'entità indicata.
     *
     * Esegue le seguenti operazioni:
     * - Validazione input e coerenza con la policy esistente (nome non modificabile);
     * - Aggiornamento relazioni Policy→Workflow mantenendo i collegamenti esistenti;
     * - Sostituzione della policy nell'entità e salvataggio;
     * - Riallineamento delle relazioni Job→Policy per i job elencati negli ACE;
     * - Pubblicazione dell'evento di aggiornamento.
     *
     * @param policy       policy aggiornata (deve contenere id)
     * @param entityId     id dell'entità proprietaria
     * @param tenantId     id del tenant
     * @param currentUser  utente operatore
     * @param versioning   flag eventualmente usato a livello chiamante per versionamento logico
     * @return la policy aggiornata
     * @throws IllegalArgumentException        se i parametri obbligatori sono null o incoerenti
     * @throws BusinessRuleViolationException  se vengono violate regole (es. cambio nome non ammesso)
     */
    @Override
    public SinergiaPolicy update(SinergiaPolicy policy, ObjectId entityId, String tenantId, String currentUser, boolean versioning) {
        repairMissingPolicyEntityLink(policy, entityId, tenantId, currentUser);
        validatePolicyForUpdate(policy, entityId, tenantId);




        Policy2Entity existingRelation = policy2EntityUseCase.findByPolicyId(policy.getId(), tenantId);

        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);

        // La chiave arriva solo dalla policy persistita, mai dal chiamante.
        policy.setKey(null);
        for(SinergiaPolicy existingPolicy : entity.getPolicies()) {
            if(existingPolicy.getId().equals(policy.getId())){
                policy.setCreationDate(existingPolicy.getCreationDate());
                policy.setCreationUser(existingPolicy.getCreationUser());
                policy.setKey(existingPolicy.effectiveKey());
            }
        }
        ObjectId oldPolicyId = policy.getId();
        if (policy.getKey() == null) {
            policy.setKey(oldPolicyId.toHexString());
        }
        policy.setId(new ObjectId());


        policy.setModificationUser(currentUser);
        policy.setModificationDate(Date.from(Instant.now()));


        ObjectId newPolicyId = policy.getId();

        createNewPolicy2EntityRelation(policy, tenantId, currentUser);
        updatePolicy2WorkflowRelation(policy, oldPolicyId, tenantId, currentUser);

        entity.getPolicies().removeIf(p -> p.getId().equals(oldPolicyId));

        entity.getPolicies().add(policy);

        Policy2Workflow policy2Workflow = policy2WorkflowUseCase.findByPolicyId(oldPolicyId, tenantId);
        if (policy2Workflow.getChildrenIds() != null) {
            List<ObjectId> affectedWorkflows = new ArrayList<>(policy2Workflow.getChildrenIds());
            List<ObjectId> affectedEntities = new ArrayList<>();
            affectedWorkflows.forEach(workflowId -> {
                Workflow2Entity w2e = workflow2EntityUseCase.findByWorkflowId(workflowId, tenantId);
                affectedEntities.addAll(w2e.getChildrenIds());
            });
            Set<ObjectId> uniqueAffectedEntities = new HashSet<>(affectedEntities);
            for (ObjectId affectedEntityId : uniqueAffectedEntities) {
                SinergiaEntity affectedEntity = sinergiaEntityUseCase.findById(affectedEntityId, tenantId);
                if (affectedEntity.getWorkflows() != null && !affectedEntityId.equals(entityId)) {
                    affectedEntity.getWorkflows().stream().filter(wf -> affectedWorkflows.contains(wf.getId())).forEach(wf -> {
                        if (wf.getProcess() != null && wf.getProcess().getNodes() != null) {
                            wf.getProcess().getNodes().stream().filter(node -> node.getPolicyId() != null && node.getPolicyId().equals(oldPolicyId)).forEach(node -> {
                                node.setPolicyId(newPolicyId);
                                node.setPolicyName(policy.getName());
                                node.setPolicyKey(policy.getKey());
                            });
                        }
                        workflowUseCase.update(wf, affectedEntityId, tenantId, currentUser, true);
                    });
                }
            }
        }

        if (entity.getWorkflows() != null) {
            entity.getWorkflows().forEach(wf -> {
                if (wf.getProcess() != null && wf.getProcess().getNodes() != null) {
                    wf.getProcess().getNodes().stream().filter(node -> node.getPolicyId() != null && node.getPolicyId().equals(oldPolicyId)).forEach(node -> {
                        node.setPolicyId(newPolicyId);
                        node.setPolicyName(policy.getName());
                        node.setPolicyKey(policy.getKey());
                    });
                }
            });
        }
        ObjectId newEntityId = versioning ? sinergiaEntityUseCase.update(entity, tenantId, currentUser).getId() : sinergiaEntityUseCase.simpleUpdate(entity, tenantId, currentUser).getId();

        if (existingRelation.getChildrenIds().contains(entityId)) {
            policy2EntityUseCase.removeChildFromPolicy(existingRelation.getId(), entityId, tenantId, currentUser);
        }

        job2PolicyUseCase.findByChildId(oldPolicyId, tenantId).forEach(job2Policy -> {
            if (job2Policy.getChildrenIds().contains(oldPolicyId)) {
                job2PolicyUseCase.removeChildFromPolicy(job2Policy.getId(), oldPolicyId, tenantId, currentUser);
            }
        });

        getAllJobsFromPolicy(policy).forEach(job -> {
            Job2Policy j2p = findOrCreateJob2Policy(job, tenantId, currentUser);
            if (!j2p.getChildrenIds().contains(newPolicyId)) {
                job2PolicyUseCase.addChildToPolicy(j2p.getId(), newPolicyId, tenantId, currentUser);
            }
        });

        SinergiaPolicy updatedPolicy = findByIdAndEntityId(newPolicyId, newEntityId, tenantId);
        updatedPolicy.setEntityId(newEntityId);
        publishUpdateEvent(updatedPolicy, tenantId, currentUser);

        return updatedPolicy;
    }

    /**
     * Elimina una policy dall'entità indicata gestendo le relative relazioni.
     *
     * Passi principali:
     * - Validazione input e verifica che la policy appartenga all'entità;
     * - Blocco se la policy è ancora associata a workflow;
     * - Rimozione della policy dall'entità e aggiornamento delle relazioni Policy→Entity e Job→Policy;
     * - Pubblicazione dell'evento di cancellazione.
     *
     * @param id          id della policy da eliminare
     * @param entityId    id dell'entità proprietaria
     * @param tenantId    id del tenant
     * @param currentUser utente operatore
     * @return id dell'entità aggiornata dopo la rimozione
     * @throws IllegalArgumentException        se gli id sono null
     * @throws BusinessRuleViolationException  se la policy è associata a workflow e non può essere eliminata
     */
    @Override
    public ObjectId deleteById(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        validatePolicyForDeletion(id, entityId, tenantId);

        SinergiaPolicy zoonPolicy = findByIdAndEntityId(id, entityId, tenantId);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);

        Policy2Workflow policy2Workflow = policy2WorkflowUseCase.findByPolicyId(id, tenantId);
        if (policy2Workflow.getChildrenIds() != null && !policy2Workflow.getChildrenIds().isEmpty()) {
            throw new BusinessRuleViolationException("Cannot delete policy with ID " + id + " because it is associated with workflows", BUSINESS_RULE_VIOLATION_CANNOT_DELETE_POLICY_ASSOCIATED_WITH_WORKFLOWS_ERROR_CODE);
        }

        boolean removed = entity.getPolicies().removeIf(policy -> policy.getId().equals(id));
        if (removed) {
            Policy2Entity byPolicyId = policy2EntityUseCase.findByPolicyId(id, tenantId);
            if (byPolicyId.getChildrenIds().contains(entityId)) {
                policy2EntityUseCase.removeChildFromPolicy(byPolicyId.getId(), entityId, tenantId, currentUser);
            }
        }
        SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(entity, tenantId, currentUser);

        job2PolicyUseCase.findByChildId(id, tenantId).forEach(job2Policy -> {
            if (job2Policy.getChildrenIds().contains(id)) {
                job2PolicyUseCase.removeChildFromPolicy(job2Policy.getId(), id, tenantId, currentUser);
            }
        });

        publishDeletionEvent(zoonPolicy, tenantId, currentUser);

        return updatedSinergiaEntity.getId();
    }

    /**
     * Restituisce una lista di riferimenti (principal) in base al tipo di principal e alla sorgente della policy.
     *
     * Combinazioni supportate, in base a principalType e policySourceType:
     * - EVERYONE: restituisce lista vuota;
     * - GENERIC_PRINCIPAL + LIST: restituisce i generic principal definiti a livello applicativo;
     * - APPLICATION_ROLE + (LIST|ROLE|PROFILE): restituisce ruoli/profili come principal applicativi;
     * - GROUP + (LIST|ROLE|PROFILE): restituisce riferimenti derivati da gruppi e loro associazioni;
     * - ROLE + (LIST|PROFILE): restituisce ruoli o profili collegati a ruoli;
     * - SOURCE=RULE: restituisce i principal ricavati dall'engine di regole;
     * - SOURCE=COMPONENT: restituisce principal collegati ai componenti dell'entità.
     *
     * @param principalType    tipo di principal (EVERYONE, GENERIC_PRINCIPAL, APPLICATION_ROLE, GROUP, ROLE)
     * @param policySourceType tipo di sorgente (LIST, ROLE, PROFILE, RULE, COMPONENT) o null per EVERYONE
     * @param entityId         id dell'entità, richiesto per SOURCE=COMPONENT
     * @param tenantId         id del tenant
     * @return lista di ReferenceResponseDTO che rappresentano i principal selezionabili
     * @throws IllegalArgumentException se i parametri sono incoerenti o mancanti
     */
    @Override
    public List<ReferenceResponseDTO> getPrincipalReference(String principalType, String policySourceType, ObjectId entityId, String tenantId) {

        if (principalType == null || principalType.isEmpty() || (policySourceType == null && !principalType.equals(SinergiaPrincipalType.EVERYONE.getLabel()))) {
            throw new IllegalArgumentException(BUSINESS_RULE_VIOLATION_NAME_NULL_ERROR_CODE);
        }

        SinergiaPrincipalType type = SinergiaPrincipalType.fromValue(principalType);
        SinergiaPolicySourceType sourceType = policySourceType != null ? SinergiaPolicySourceType.fromValue(policySourceType) : null;

        if (sourceType == SinergiaPolicySourceType.RULE) {
            return getPrincipalFromRule(tenantId);
        }
        if (sourceType == SinergiaPolicySourceType.COMPONENT) {
            return getPrincipalFromComponent(entityId, tenantId);
        }

        switch (type) {
            case EVERYONE -> {
                return List.of();
            }
            case GENERIC_PRINCIPAL -> {
                if (sourceType == SinergiaPolicySourceType.LIST) {
                    return getPrincipalFromGenericAndList(tenantId);
                }
            }
            case APPLICATION_ROLE -> {
                switch (sourceType) {
                    case LIST -> {
                        return getPrincipalFromRoleDefinitionAndList(tenantId);
                    }
                    case ROLE -> {
                        return getPrincipalFromRoleDefinitionAndRole(tenantId);
                    }
                    case PROFILE -> {
                        return getPrincipalFromRoleDefinitionAndProfile(tenantId);
                    }
                }
            }
            case GROUP -> {
                switch (sourceType) {
                    case LIST -> {
                        return getPrincipalFromGroupAndList(tenantId);
                    }
                    case ROLE -> {
                        return getPrincipalFromGroupAndRole(tenantId);
                    }
                    case PROFILE -> {
                        return getPrincipalFromGroupAndProfile(tenantId);
                    }
                }
            }
            case ROLE -> {
                if (sourceType == SinergiaPolicySourceType.LIST) {
                    return getPrincipalFromRoleAndList(tenantId);
                }
                if (sourceType == SinergiaPolicySourceType.PROFILE) {
                    return getPrincipalFromRoleAndProfile(tenantId);
                }
            }
        }

        return null;
    }


    private void createNewPolicy2EntityRelation(SinergiaPolicy policy, String tenantId, String currentUser) {
        Policy2Entity newRelation = new Policy2Entity(new ObjectId(), policy.getId(), new ArrayList<>(0));
        policy2EntityUseCase.create(newRelation, tenantId, currentUser);
    }

    private void createNewPolicy2WorkflowRelation(SinergiaPolicy policy, String tenantId, String currentUser) {
        Policy2Workflow newRelation = new Policy2Workflow(new ObjectId(), policy.getId(), new ArrayList<>(0));
        policy2WorkflowUseCase.create(newRelation, tenantId, currentUser);
    }

    private void updatePolicy2WorkflowRelation(SinergiaPolicy policy, ObjectId oldId, String tenantId, String currentUser) {
        Policy2Workflow existingRelation = policy2WorkflowUseCase.findByPolicyId(oldId, tenantId);
        Policy2Workflow newRelation = new Policy2Workflow(new ObjectId(), policy.getId(), existingRelation.getChildrenIds());
        policy2WorkflowUseCase.create(newRelation, tenantId, currentUser);
    }

    private void validatePolicyForCreation(SinergiaPolicy policy, ObjectId entityId, String tenantId) {
        if (policy == null) {
            throw new IllegalArgumentException("ZoonPolicy cannot be null");
        }

        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        if (policy.getName() == null || policy.getName().isEmpty()) {
            throw new IllegalArgumentException("Policy name cannot be null or empty");
        }

        if (policy.getAces() == null) {
            throw new IllegalArgumentException("Policy ACEs cannot be null");
        }

        for (SinergiaAce ace : policy.getAces()) {
            if ((ace.getPrincipal() == null || ace.getPrincipal().getId() == null) && !ace.getPrincipalType().equals(SinergiaPrincipalType.EVERYONE)) {
                throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
            }
            if (ace.getJobs() == null) {
                throw new IllegalArgumentException("ACE jobs cannot be null");
            }

            if (ace.getId() == null) {
                ace.setId(new ObjectId());
            }
        }


        //Optional<SinergiaPolicy> existingPolicy = findByName(entityId.toString(), policy.getName(), tenantId);
        if (existsPolicy(entityId.toString(), policy.getName(), tenantId)) {
            throw new BusinessRuleViolationException("Policy with name " + policy.getName() + " already exists", BUSINESS_RULE_VIOLATION_NAME_ALREADY_EXISTS_ERROR_CODE);
        }
    }

    /**
     * Ripristina il collegamento Policy2Entity quando la policy è presente nell'entità ma la
     * relazione è assente o non la elenca (ad esempio dopo un versionamento interrotto).
     * La fonte di verità è l'array policies dell'entità: se la policy non vi compare non si
     * ripara nulla e la validazione successiva rifiuta l'aggiornamento come prima.
     */
    private void repairMissingPolicyEntityLink(SinergiaPolicy policy, ObjectId entityId, String tenantId, String currentUser) {
        if (policy == null || policy.getId() == null || entityId == null) {
            return;
        }
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);
        boolean ownedByEntity = entity.getPolicies() != null
                && entity.getPolicies().stream().anyMatch(p -> policy.getId().equals(p.getId()));
        if (!ownedByEntity) {
            return;
        }
        Policy2Entity relation;
        try {
            relation = policy2EntityUseCase.findByPolicyId(policy.getId(), tenantId);
        } catch (ResourceNotFoundBusinessException e) {
            List<ObjectId> children = new ArrayList<>(1);
            children.add(entityId);
            policy2EntityUseCase.create(new Policy2Entity(new ObjectId(), policy.getId(), children), tenantId, currentUser);
            return;
        }
        if (relation.getChildrenIds() == null || !relation.getChildrenIds().contains(entityId)) {
            policy2EntityUseCase.addChildToPolicy(relation.getId(), entityId, tenantId, currentUser);
        }
    }

    private void validatePolicyForUpdate(SinergiaPolicy policy, ObjectId entityId, String tenantId) {
        if (policy == null) {
            throw new IllegalArgumentException("ZoonPolicy cannot be null");
        }

        if (policy.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        for (SinergiaAce ace : policy.getAces()) {
            if ((ace.getPrincipal() == null || ace.getPrincipal().getId() == null) && !ace.getPrincipalType().equals(SinergiaPrincipalType.EVERYONE)) {
                throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
            }
            if (ace.getJobs() == null) {
                throw new IllegalArgumentException("ACE jobs cannot be null");
            }
        }

        SinergiaPolicy existingPolicy = findByIdAndEntityId(policy.getId(), entityId, tenantId);

        if (!existingPolicy.getName().equals(policy.getName())) {
            throw new BusinessRuleViolationException("Policy name cannot be changed", BUSINESS_RULE_VIOLATION_POLICY_NAME_CANNOT_BE_CHANGED_ERROR_CODE);
        }
    }

    private void validatePolicyForDeletion(ObjectId policyId, ObjectId entityId, String tenantId) {
        if (policyId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        findByIdAndEntityId(policyId, entityId, tenantId);
    }

    private void publishCreateEvent(SinergiaPolicy createdZoonPolicy, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPolicyEvent(this, createdZoonPolicy, "/createZoonPolicy", "SinergiaPolicyCreated", tenantId, currentUser));
    }

    private void publishUpdateEvent(SinergiaPolicy updatedZoonPolicy, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPolicyEvent(this, updatedZoonPolicy, "/updateZoonPolicy", "SinergiaPolicyUpdated", tenantId, currentUser));
    }

    private void publishDeletionEvent(SinergiaPolicy property, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPolicyEvent(this, property, "/deleteZoonPolicy", "SinergiaPolicyDeleted", tenantId, currentUser));
    }

    private Stream<SinergiaJob> jobsOrThrow(SinergiaAce ace) {
        if (ace.getJobs() == null) {
            throw new IllegalArgumentException("Jobs cannot be null for ace: " + ace);
        }
        return ace.getJobs().stream();
    }

    /**
     * Restituisce la relazione job-policy esistente oppure la crea quando un
     * job storico non ha ancora una relazione persistita.
     *
     * Le policy vengono salvate anche su entità/seeding più vecchi, dove la
     * relazione può mancare pur essendo presente il job nell'ACE. Il salvataggio
     * della policy non deve fallire in questo caso: la relazione è una
     * proiezione ricostruibile dal contenuto della policy.
     */
    private Job2Policy findOrCreateJob2Policy(SinergiaJob job, String tenantId, String currentUser) {
        if (job == null || job.getId() == null || job.getEntityId() == null) {
            throw new IllegalArgumentException("Policy job must contain id and entityId");
        }

        try {
            return job2PolicyUseCase.findByJobIdAndEntityId(job.getId(), job.getEntityId(), tenantId);
        } catch (ResourceNotFoundBusinessException exception) {
            Job2Policy relation = new Job2Policy(
                    new ObjectId(),
                    job.getId(),
                    job.getEntityId(),
                    new ArrayList<>()
            );
            return job2PolicyUseCase.create(relation, tenantId, currentUser);
        }
    }

    private Set<SinergiaJob> getAllJobsFromPolicy(SinergiaPolicy policy) {
        return policy.getAces().stream().flatMap(this::jobsOrThrow).collect(Collectors.toSet());
    }

    private List<ReferenceResponseDTO> getPrincipalFromRoleDefinitionAndList(String tenantId) {
        List<SinergiaApplicationRoleResponseDTO> all = zoonApplicationRoleUseCase.findAll(tenantId);

        if (all == null) return List.of();

        return all.stream().map(role -> new ReferenceResponseDTO(role.getId(), role.getRoleName(), null, null, true, false, false, false, false)).toList();
    }

    private List<ReferenceResponseDTO> getPrincipalFromRoleDefinitionAndRole(String tenantId) {
        ArrayList<ReferenceResponseDTO> result = new ArrayList<>();

        List<RoleModel> allRoles = identityService.getAllRoles(tenantId);
        allRoles.forEach(role -> result.add(new ReferenceResponseDTO(role.getApplicationRoleKey(), role.getApplicationRoleName(), null, null, true, false, false, false, false)));

        return result;
    }

    private List<ReferenceResponseDTO> getPrincipalFromRoleDefinitionAndProfile(String tenantId) {
        ArrayList<ReferenceResponseDTO> result = new ArrayList<>();

        List<SinergiaProfileModel> allProfiles = identityService.getAllProfiles(tenantId);

        if (allProfiles == null) return List.of();

        allProfiles.forEach(profile -> {
            RoleModel roleModel = identityService.getRoleById(profile.getRoleId().toHexString(), tenantId);
            result.add(new ReferenceResponseDTO(roleModel.getApplicationRoleKey(), roleModel.getApplicationRoleName(), null, null, true, false, false, false, false));
        });

        return result;
    }

    private List<ReferenceResponseDTO> getPrincipalFromGroupAndList(String tenantId) {
        return identityService.getAllGroups(tenantId).stream().map(group -> new ReferenceResponseDTO(group.getId(), group.getName(), group.getLabel(), group.getLabel(), false, true, false, false, false)).toList();
    }

    private List<ReferenceResponseDTO> getPrincipalFromGroupAndRole(String tenantId) {
        return identityService.getAllRoles(tenantId).stream().map(role -> new ReferenceResponseDTO(role.getAssociatedGroupId(), role.getAssociatedGroupName(), null, null, false, true, false, false, false)).toList();
    }

    private List<ReferenceResponseDTO> getPrincipalFromGroupAndProfile(String tenantId) {
        ArrayList<ReferenceResponseDTO> result = new ArrayList<>();

        List<SinergiaProfileModel> allProfiles = identityService.getAllProfiles(tenantId);

        if (allProfiles == null) return List.of();

        allProfiles.forEach(profile -> {
            RoleModel roleModel = identityService.getRoleById(profile.getRoleId().toHexString(), tenantId);
            result.add(new ReferenceResponseDTO(roleModel.getAssociatedGroupId(), roleModel.getAssociatedGroupName(), null, null, false, true, false, false, false));
        });

        return result;
    }

    private List<ReferenceResponseDTO> getPrincipalFromRoleAndList(String tenantId) {
        return identityService.getAllRoles(tenantId).stream().map(role -> new ReferenceResponseDTO(role.getId(), role.getName(), role.getLabel(), role.getLabel(), false, false, true, false, false)).toList();
    }

    private List<ReferenceResponseDTO> getPrincipalFromRoleAndProfile(String tenantId) {
        ArrayList<ReferenceResponseDTO> result = new ArrayList<>();

        List<SinergiaProfileModel> allProfiles = identityService.getAllProfiles(tenantId);

        if (allProfiles == null) return List.of();

        allProfiles.forEach(profile -> {
            RoleModel roleModel = identityService.getRoleById(profile.getRoleId().toHexString(), tenantId);
            result.add(new ReferenceResponseDTO(roleModel.getId(), roleModel.getName(), roleModel.getLabel(), roleModel.getLabel(), false, false, true, false, false));
        });

        return result;
    }

    private List<ReferenceResponseDTO> getPrincipalFromGenericAndList(String tenantId) {
        List<ReferenceResponseDTO> applicationRoles = getPrincipalFromRoleDefinitionAndList(tenantId);
        List<ReferenceResponseDTO> groups = getPrincipalFromGroupAndList(tenantId);
        List<ReferenceResponseDTO> roles = getPrincipalFromRoleAndList(tenantId);

        return Stream.of(applicationRoles, groups, roles).flatMap(Collection::stream).collect(Collectors.toList());
    }


    private List<ReferenceResponseDTO> getPrincipalFromRule(String tenantId) {
        List<Rule> ruleList = ruleUseCase.findAll(tenantId).stream().filter(rule -> rule.getUsage().equals(Rule.ZoonRuleUsage.PRINCIPAL)).toList();
        return ruleList.stream().map(rule -> new ReferenceResponseDTO(rule.getId().toHexString(), rule.getName(), null, null, false, false, false, true, false)).toList();
    }

    private List<ReferenceResponseDTO> getPrincipalFromComponent(ObjectId entityId, String tenantId) {
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(entityId, tenantId);
        ArrayList<SinergiaProperty> properties = new ArrayList<>(sinergiaEntity.getProperties().stream().filter(prop -> prop.getType().equals(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE)).toList());
        sinergiaEntity.getStructuredProperties().forEach(struct -> properties.addAll(struct.getProperties().stream().filter(prop -> prop.getType().equals(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE)).toList()));

        return properties.stream().map(prop -> new ReferenceResponseDTO(prop.getId().toHexString(), prop.getPropertyName(), prop.getLabel().getIt(), prop.getLabel().getEn(), false, false, false, false, true)).toList();
    }

    @Override
    public List<String> getPropertyListFromPermissionList(List<SinergiaPermission> zoonPermissionList) {
        List<String> response = new ArrayList<>();
        for (SinergiaPermission permission : zoonPermissionList) {
            if (permission.getReadableComponent() != null) response.addAll(permission.getReadableComponent().stream().filter(Component::isProperties).map(Component::getName).toList());
            if (permission.getWritableComponent() != null) response.addAll(permission.getWritableComponent().stream().filter(Component::isProperties).map(Component::getName).toList());
            if (permission.getAddableComponent() != null) response.addAll(permission.getAddableComponent().stream().filter(Component::isProperties).map(Component::getName).toList());
        }
        return response;
    }

    @Override
    public List<String> getPropertyListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId) {
        return getPropertyListFromPermissionList(getPermissionListFromPolicyList(policyList, currentUserInfo, tenantId));
    }

    @Override
    public List<String> getStructuredPropertyListFromPermissionList(List<SinergiaPermission> zoonPermissionList) {
        List<String> response = new ArrayList<>();
        for (SinergiaPermission permission : zoonPermissionList) {
            if (permission.getReadableComponent() != null) response.addAll(permission.getReadableComponent().stream().filter(Component::isStructuredProperties).map(Component::getName).toList());
            if (permission.getWritableComponent() != null) response.addAll(permission.getWritableComponent().stream().filter(Component::isStructuredProperties).map(Component::getName).toList());
            if (permission.getAddableComponent() != null) response.addAll(permission.getAddableComponent().stream().filter(Component::isStructuredProperties).map(Component::getName).toList());
        }
        return response;
    }

    @Override
    public List<String> getStructuredPropertyListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId) {
        return getStructuredPropertyListFromPermissionList(getPermissionListFromPolicyList(policyList, currentUserInfo, tenantId));

    }

    private List<String> getContentListFromPermissionList(List<SinergiaPermission> zoonPermissionList) {
        List<String> response = new ArrayList<>();
        for (SinergiaPermission permission : zoonPermissionList) {
            if (permission.getReadableComponent() != null) response.addAll(permission.getReadableComponent().stream().filter(Component::isContent).map(Component::getName).toList());
            if (permission.getWritableComponent() != null) response.addAll(permission.getWritableComponent().stream().filter(Component::isContent).map(Component::getName).toList());
            if (permission.getAddableComponent() != null) response.addAll(permission.getAddableComponent().stream().filter(Component::isContent).map(Component::getName).toList());
        }
        return response;
    }

    private List<String> getContentListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId) {
        return getContentListFromPermissionList(getPermissionListFromPolicyList(policyList, currentUserInfo, tenantId));
    }

    @Override
    public List<SinergiaPermission> getPermissionListFromJobList(List<SinergiaJob> zoonJobList) {
        return zoonJobList.stream().filter(job -> job.getPermissions() != null).flatMap(job -> job.getPermissions().stream()).distinct().toList();
    }

    private List<SinergiaPermission> getPermissionListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId) {
        return getPermissionListFromJobList(getJobListFromPolicyList(policyList, currentUserInfo, tenantId));
    }

    @Override
    public List<SinergiaAction> getActionListFromJobList(List<SinergiaJob> zoonJobList) {
        return zoonJobList.stream().filter(job -> job.getActions() != null).flatMap(job -> job.getActions().stream()).distinct().toList();
    }

    @Override
    public List<SinergiaAction> getActionListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId) {
        return getActionListFromJobList(getJobListFromPolicyList(policyList, currentUserInfo, tenantId));
    }

    @Override
    public List<SinergiaJob> getJobListFromAceList(List<SinergiaAce> aceList, Map<String, Object> currentUserInfo, String tenantId) {
        return aceList.stream().filter(ace -> checkPrincipalType(ace, currentUserInfo, tenantId)).filter(ace -> ace.getJobs() != null).flatMap(ace -> ace.getJobs().stream()).distinct().toList();
    }

    @Override
    public List<SinergiaJob> getJobListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId) {
        return getJobListFromAceList(getAceListFromPolicyList(policyList, currentUserInfo, tenantId), currentUserInfo, tenantId);
    }

    @Override
    public List<SinergiaJob> resolveJobsAgainstEntityDefinition(List<SinergiaJob> jobList, SinergiaEntity sinergiaEntity) {
        if (jobList == null || jobList.isEmpty()) {
            return List.of();
        }
        if (sinergiaEntity == null || sinergiaEntity.getJobs() == null || sinergiaEntity.getJobs().isEmpty()) {
            // Nessuna definizione corrente con cui confrontarsi: si conserva quanto incorporato
            // nell'ACE, che resta l'unica descrizione disponibile del job.
            return jobList;
        }

        Map<ObjectId, SinergiaJob> currentById = new HashMap<>();
        Map<String, SinergiaJob> currentByName = new HashMap<>();
        Set<String> ambiguousNames = new HashSet<>();
        for (SinergiaJob current : sinergiaEntity.getJobs()) {
            if (current == null) {
                continue;
            }
            if (current.getId() != null) {
                currentById.putIfAbsent(current.getId(), current);
            }
            if (current.getJobName() != null && currentByName.putIfAbsent(current.getJobName(), current) != null) {
                // Più job con lo stesso nome sull'entità: il nome non è più una chiave affidabile.
                ambiguousNames.add(current.getJobName());
            }
        }

        List<SinergiaJob> resolved = new ArrayList<>(jobList.size());
        for (SinergiaJob embedded : jobList) {
            if (embedded == null) {
                continue;
            }
            // Prima per identificativo; poi per nome, perché la creazione di una nuova versione
            // dell'entità rigenera gli id dei job annidati e il nome resta l'unica chiave stabile.
            SinergiaJob current = embedded.getId() != null ? currentById.get(embedded.getId()) : null;
            if (current == null && embedded.getJobName() != null && !ambiguousNames.contains(embedded.getJobName())) {
                current = currentByName.get(embedded.getJobName());
            }
            if (current == null) {
                // Il job non esiste più nella definizione corrente dell'entità (rimosso, rinominato
                // o con nome duplicato quindi non risolvibile). La copia incorporata nell'ACE è
                // l'unica traccia rimasta e non rispecchia più alcuna configurazione approvata:
                // conservarla continuerebbe a concedere azioni e permessi di un job cancellato,
                // quindi si scarta.
                log.warn("Job '{}' (id {}) referenced by a policy ACE has no current definition on entity '{}': dropping it from the authorization set",
                        embedded.getJobName(), embedded.getId(), sinergiaEntity.getEntityName());
            } else {
                resolved.add(current);
            }
        }
        return resolved.stream().distinct().toList();
    }

    @Override
    public List<SinergiaAce> getAceListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId) {
        return policyList.stream().flatMap(zoonPolicy -> zoonPolicy.getAces().stream()).filter(ace -> checkPrincipalType(ace, currentUserInfo, tenantId)).distinct().toList();
    }

    private boolean checkPrincipalType(SinergiaAce zoonAce, Map<String, Object> currentUserInfo, String tenantId) {
        SinergiaPrincipalType principalType = zoonAce.getPrincipalType();
        currentUserInfo.get(CURRENT_ROLE);
        currentUserInfo.get(CURRENT_PROFILE);
        currentUserInfo.get(CURRENT_USER);

        // For EVERYONE type the principal reference is intentionally absent
        if (zoonAce.getPrincipal() == null || zoonAce.getPrincipal().getId() == null) {
            return principalType == SinergiaPrincipalType.EVERYONE;
        }

        final ObjectId principalId = zoonAce.getPrincipal().getId();
        switch (principalType) {
            case EVERYONE -> {
                return true;
            }
            case GROUP -> {
                return principalId.equals(currentUserInfo.get(CURRENT_GROUP));
            }

            case ROLE -> {
                return principalId.equals(currentUserInfo.get(CURRENT_ROLE));
            }

            case APPLICATION_ROLE -> {
                RoleModel roleById = roleManagementInterface.getRoleById((String) currentUserInfo.get(CURRENT_ROLE), tenantId);
                return principalId.toString().equals(roleById.getApplicationRoleKey());
            }

            case GENERIC_PRINCIPAL -> {
                if (principalId.equals(currentUserInfo.get(CURRENT_GROUP)) || principalId.equals(currentUserInfo.get(CURRENT_ROLE)) || principalId.equals(currentUserInfo.get(CURRENT_PROFILE)) || principalId.equals(currentUserInfo.get(CURRENT_USER))) {
                    return true;
                } else {
                    RoleModel roleById = roleManagementInterface.getRoleById((String) currentUserInfo.get(CURRENT_ROLE), tenantId);
                    return principalId.toString().equals(roleById.getApplicationRoleKey());
                }
            }

            default -> {
                return false;
            }
        }

    }


}
