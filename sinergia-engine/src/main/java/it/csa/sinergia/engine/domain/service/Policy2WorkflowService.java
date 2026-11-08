package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Policy2WorkflowUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterPolicy2WorkflowEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Policy2Workflow;
import it.csa.sinergia.engine.infrastructure.mapper.Policy2WorkflowToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Policy2WorkflowDocument;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.OBJECT_ID_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_POLICY_ENTITY_NOT_FOUND_ERROR_CODE;

public class Policy2WorkflowService implements Policy2WorkflowUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Policy2WorkflowDocument> mongoDbOutputPort;
    private final Policy2WorkflowToDocumentMapper policy2WorkflowToDocumentMapper;
    private static final String COLLECTION_NAME = "Policy2Workflow";

    /**
     * Costruttore del service per la gestione della relazione Policy2Workflow.
     *
     * @param eventOutputPort                 porta di uscita per la pubblicazione/persistenza degli eventi
     * @param mongoDbOutputPort               adapter per le operazioni CRUD su MongoDB
     * @param policy2WorkflowToDocumentMapper mapper tra oggetto di dominio e documento Mongo
     */
    public Policy2WorkflowService(EventHandler eventOutputPort, MongoDbOutputPort<Policy2WorkflowDocument> mongoDbOutputPort, Policy2WorkflowToDocumentMapper policy2WorkflowToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.policy2WorkflowToDocumentMapper = policy2WorkflowToDocumentMapper;
    }


    /**
     * Crea una nuova relazione Policy2Workflow e la persiste su Mongo, pubblicando l'evento di aggiornamento.
     *
     * Regole:
     * - Se l'elenco childrenIds è nullo, viene inizializzato a lista vuota.
     * - Vengono valorizzati i metadati di creazione e modifica sul documento.
     *
     * @param policy2Workflow relazione policy-workflow da creare
     * @param tenantId        identificativo del tenant
     * @param currentUser     utente che esegue l'operazione
     * @return                relazione creata, ricaricata dal database
     * @throws IllegalArgumentException se policy2Workflow è nullo
     */
    @Override
    public Policy2Workflow create(Policy2Workflow policy2Workflow, String tenantId, String currentUser) {
        if (policy2Workflow == null) {
            throw new IllegalArgumentException("Policy2Workflow cannot be null");
        }

        if (policy2Workflow.getChildrenIds() == null) {
            policy2Workflow.setChildrenIds(new ArrayList<>(0));
        }

        Policy2WorkflowDocument document = mongoDbOutputPort.save(
                policy2WorkflowToDocumentMapper.domainObj2OutputObject(policy2Workflow),
                tenantId,
                COLLECTION_NAME
        );
        document.setCreationUser(currentUser);
        document.setCreationDate(java.util.Date.from(java.time.Instant.now()));
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));
        eventOutputPort.publishAndPersist(
                new RegisterPolicy2WorkflowEvent(
                        this,
                        policy2WorkflowToDocumentMapper.outputObj2DomainObj(document),
                        "/updatePolicyWorkflowRelation",
                        "PolicyWorkflowRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    /**
     * Aggiorna una relazione Policy2Workflow esistente e pubblica l'evento di aggiornamento.
     *
     * @param policy2Workflow relazione da aggiornare (deve avere id valorizzato)
     * @param tenantId        identificativo del tenant
     * @param currentUser     utente che esegue l'operazione
     * @return                relazione aggiornata, ricaricata dal database
     * @throws IllegalArgumentException se policy2Workflow o il suo id sono null
     */
    @Override
    public Policy2Workflow update(Policy2Workflow policy2Workflow, String tenantId, String currentUser) {
        if (policy2Workflow == null || policy2Workflow.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        findById(policy2Workflow.getId(), tenantId);

        Policy2WorkflowDocument document = mongoDbOutputPort.save(
                policy2WorkflowToDocumentMapper.domainObj2OutputObject(policy2Workflow),
                tenantId,
                COLLECTION_NAME
        );
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));
        eventOutputPort.publishAndPersist(
                new RegisterPolicy2WorkflowEvent(
                        this,
                        policy2WorkflowToDocumentMapper.outputObj2DomainObj(document),
                        "/updatePolicyWorkflowRelation",
                        "PolicyWorkflowRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    /**
     * Recupera la relazione Policy2Workflow per id.
     *
     * @param id       id della relazione
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste
     */
    @Override
    public Policy2Workflow findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Policy2WorkflowDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Policy2WorkflowDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Policy2Workflow with ID " + id + " not found", RESOURCE_POLICY_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return policy2WorkflowToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    /**
     * Trova la relazione Policy2Workflow a partire dall'id della policy.
     *
     * @param id       id della policy
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se nessuna relazione è presente per la policy indicata
     */
    @Override
    public Policy2Workflow findByPolicyId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Policy2WorkflowDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("policyId", id, tenantId, COLLECTION_NAME, Policy2WorkflowDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Policy with ID " + id + " not found in Policy2Workflow relation", RESOURCE_POLICY_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return policy2WorkflowToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    /**
     * Restituisce tutte le relazioni Policy2Workflow presenti, filtrando quelle con almeno un figlio.
     *
     * @param tenantId tenant di riferimento
     * @return elenco di relazioni policy-workflow
     */
    @Override
    public List<Policy2Workflow> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Policy2WorkflowDocument.class)
                .stream()
                .distinct()
                .filter(w2e -> !w2e.getChildrenIds().isEmpty())
                .map(policy2WorkflowToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    /**
     * Restituisce tutte le relazioni Policy2Workflow che contengono il childId indicato.
     *
     * @param childId  id del workflow figlio
     * @param tenantId tenant di riferimento
     * @return elenco di relazioni che includono il childId
     * @throws IllegalArgumentException se childId è nullo
     */
    @Override
    public List<Policy2Workflow> findByChildId(ObjectId childId, String tenantId) {
        if (childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        return mongoDbOutputPort.findAllIdsByChildId(childId, "childrenIds", tenantId, COLLECTION_NAME, Policy2WorkflowDocument.class)
                .filter(documents -> !documents.isEmpty())
                .map(documents -> documents.stream()
                        .map(policy2WorkflowToDocumentMapper::outputObj2DomainObj)
                        .toList()
                ).orElseGet(Collections::emptyList);
    }

    /**
     * Elimina una relazione Policy2Workflow per id e pubblica l'evento di cancellazione.
     *
     * @param id          id della relazione da eliminare
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     */
    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Policy2Workflow policy2Workflow = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterPolicy2WorkflowEvent(
                        this,
                        policy2Workflow,
                        "/deletePolicyWorkflowRelation",
                        "PolicyWorkflowRelationDeleted",
                        tenantId,
                        currentUser
                )
        );
    }

    /**
     * Aggiunge un childId alla relazione Policy2Workflow.
     *
     * @param id          id della relazione
     * @param childId     id del workflow figlio da aggiungere
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     * @return            relazione aggiornata
     * @throws IllegalArgumentException           se id o childId sono null
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste o il figlio è già presente
     */
    @Override
    public Policy2Workflow addChildToPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            //throw new ResourceNotFoundBusinessException("Policy with ID " + id + " not found or child already exists in the relation", RESOURCE_POLICY_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Policy2Workflow updatedPolicy = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterPolicy2WorkflowEvent(
                        this,
                        updatedPolicy,
                        "/addChildToPolicy",
                        "ChildAddedToPolicy",
                        tenantId,
                        currentUser
                )
        );
        return updatedPolicy;
    }

    /**
     * Rimuove un childId dalla relazione Policy2Workflow.
     *
     * @param id          id della relazione
     * @param childId     id del workflow figlio da rimuovere
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     * @return            relazione aggiornata
     * @throws IllegalArgumentException           se id o childId sono null
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste o il figlio non è presente
     */
    @Override
    public Policy2Workflow removeChildFromPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Policy with ID " + id + " not found or child does not exist in the relation", RESOURCE_POLICY_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Policy2Workflow updatedPolicy = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterPolicy2WorkflowEvent(
                        this,
                        updatedPolicy,
                        "/removeChildFromPolicy",
                        "ChildRemovedFromPolicy",
                        tenantId,
                        currentUser
                )
        );
        return updatedPolicy;
    }
}
