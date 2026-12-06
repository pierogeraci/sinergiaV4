package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Action2JobUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterAction2JobEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Action2Job;
import it.csa.sinergia.engine.infrastructure.mapper.Action2JobToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Action2JobDocument;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.OBJECT_ID_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE;

public class Action2JobService implements Action2JobUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Action2JobDocument> mongoDbOutputPort;
    private final Action2JobToDocumentMapper action2JobToDocumentMapper;
    private static final String COLLECTION_NAME = "Action2Job";

    public Action2JobService(EventHandler eventOutputPort, MongoDbOutputPort<Action2JobDocument> mongoDbOutputPort, Action2JobToDocumentMapper action2JobToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.action2JobToDocumentMapper = action2JobToDocumentMapper;
    }


    /**
     * Crea una nuova relazione Action2Job e la persiste su Mongo, pubblicando l'evento di aggiornamento.
     *
     * @param action2Job relazione azione-job da creare
     * @param tenantId   identificativo del tenant
     * @param currentUser utente che esegue l'operazione
     * @return           relazione creata, ricaricata dal database
     * @throws IllegalArgumentException se action2Job è nullo
     */
    @Override
    public Action2Job create(Action2Job action2Job, String tenantId, String currentUser) {
        if (action2Job == null) {
            throw new IllegalArgumentException("Action2Job cannot be null");
        }

        if (action2Job.getChildrenIds() == null) {
            action2Job.setChildrenIds(new ArrayList<>(0));
        }

        Action2JobDocument document = mongoDbOutputPort.save(
                action2JobToDocumentMapper.domainObj2OutputObject(action2Job),
                tenantId,
                COLLECTION_NAME
        );
        document.setCreationUser(currentUser);
        document.setCreationDate(java.util.Date.from(java.time.Instant.now()));
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));
        eventOutputPort.publishAndPersist(
                new RegisterAction2JobEvent(
                        this,
                        action2JobToDocumentMapper.outputObj2DomainObj(document),
                        "/updateActionJobRelation",
                        "ActionJobRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    /**
     * Aggiorna una relazione Action2Job esistente.
     *
     * @param action2Job  relazione da aggiornare (deve avere id valorizzato)
     * @param tenantId    identificativo del tenant
     * @param currentUser utente che esegue l'operazione
     * @return            relazione aggiornata, ricaricata dal database
     * @throws IllegalArgumentException se action2Job o il suo id sono null
     */
    @Override
    public Action2Job update(Action2Job action2Job, String tenantId, String currentUser) {
        if (action2Job == null || action2Job.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        findById(action2Job.getId(), tenantId);

        Action2JobDocument document = mongoDbOutputPort.save(
                action2JobToDocumentMapper.domainObj2OutputObject(action2Job),
                tenantId,
                COLLECTION_NAME
        );

        eventOutputPort.publishAndPersist(
                new RegisterAction2JobEvent(
                        this,
                        action2JobToDocumentMapper.outputObj2DomainObj(document),
                        "/updateActionJobRelation",
                        "ActionJobRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    /**
     * Recupera la relazione Action2Job per id.
     *
     * @param id       id della relazione
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se non trovata
     */
    @Override
    public Action2Job findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Action2JobDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Action2JobDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Action2Job with ID " + id + " not found", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return action2JobToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    /**
     * Trova la relazione Action2Job a partire dall'id dell'azione.
     *
     * @param id       id dell'azione
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se nessuna relazione è presente per l'azione
     */
    @Override
    public Action2Job findByActionId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Action2JobDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("actionId", id, tenantId, COLLECTION_NAME, Action2JobDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Action with ID " + id + " not found in Action2Job relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return action2JobToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    /**
     * Restituisce tutte le relazioni Action2Job con almeno un figlio.
     *
     * @param tenantId tenant di riferimento
     * @return elenco di relazioni azione-job
     */
    @Override
    public List<Action2Job> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Action2JobDocument.class)
                .stream()
                .distinct()
                .filter(w2e -> !w2e.getChildrenIds().isEmpty())
                .map(action2JobToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    /**
     * Elimina una relazione Action2Job per id e pubblica l'evento di cancellazione.
     *
     * @param id          id della relazione da eliminare
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     */
    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Action2Job action2Job = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterAction2JobEvent(
                        this,
                        action2Job,
                        "/deleteActionJobRelation",
                        "ActionJobRelationDeleted",
                        tenantId,
                        currentUser
                )
        );
    }

    /**
     * Aggiunge un childId alla relazione Action2Job.
     *
     * @param id          id della relazione
     * @param childId     id del job figlio da aggiungere
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     * @return            relazione aggiornata
     * @throws IllegalArgumentException           se id o childId sono null
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste o il figlio è già presente
     */
    @Override
    public Action2Job addChildToAction(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Action with ID " + id + " not found or child already exists in the relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Action2Job updatedAction = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterAction2JobEvent(
                        this,
                        updatedAction,
                        "/addChildToAction",
                        "ChildAddedToAction",
                        tenantId,
                        currentUser
                )
        );
        return updatedAction;
    }

    /**
     * Rimuove un childId dalla relazione Action2Job.
     *
     * @param id          id della relazione
     * @param childId     id del job figlio da rimuovere
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     * @return            relazione aggiornata
     * @throws IllegalArgumentException           se id o childId sono null
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste o il figlio non è presente
     */
    @Override
    public Action2Job removeChildFromAction(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Action with ID " + id + " not found or child does not exist in the relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Action2Job updatedAction = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterAction2JobEvent(
                        this,
                        updatedAction,
                        "/removeChildFromAction",
                        "ChildRemovedFromAction",
                        tenantId,
                        currentUser
                )
        );
        return updatedAction;
    }

    /**
     * Restituisce tutte le relazioni Action2Job che contengono il childId indicato.
     *
     * @param childId  id del job figlio
     * @param tenantId tenant di riferimento
     * @return elenco di relazioni che includono il childId
     * @throws IllegalArgumentException se childId è nullo
     */
    @Override
    public List<Action2Job> findByChildId(ObjectId childId, String tenantId) {
        if (childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        return mongoDbOutputPort.findDocumentListByFieldEqualsTo("childrenIds", childId, tenantId, COLLECTION_NAME, Action2JobDocument.class)
                .stream()
                .map(action2JobToDocumentMapper::outputObj2DomainObj)
                .toList();
    }
}
