package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Action2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterAction2EntityEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Action2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Action2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Action2EntityDocument;
import org.bson.types.ObjectId;

import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.OBJECT_ID_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE;

public class Action2EntityService implements Action2EntityUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Action2EntityDocument> mongoDbOutputPort;
    private final Action2EntityToDocumentMapper action2EntityToDocumentMapper;
    private static final String COLLECTION_NAME = "Action2Entity";

    public Action2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Action2EntityDocument> mongoDbOutputPort, Action2EntityToDocumentMapper action2EntityToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.action2EntityToDocumentMapper = action2EntityToDocumentMapper;
    }

    /**
     * Crea o aggiorna la relazione Action2Entity persistendola su Mongo e pubblicando l'evento.
     *
     * @param action2Entity relazione azione-entità da salvare
     * @param tenantId      identificativo del tenant
     * @param currentUser   utente che esegue l'operazione
     * @return              relazione salvata, ricaricata dal database
     * @throws IllegalArgumentException se action2Entity o actionId sono null
     */
    @Override
    public Action2Entity save(Action2Entity action2Entity, String tenantId, String currentUser) {
        if (action2Entity == null) {
            throw new IllegalArgumentException("Action2Entity cannot be null");
        }
        if (action2Entity.getActionId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Action2EntityDocument document = mongoDbOutputPort.save(action2EntityToDocumentMapper.domainObj2OutputObject(action2Entity), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterAction2EntityEvent(this, action2EntityToDocumentMapper.outputObj2DomainObj(document), "/updateActionEntityRelation", "ActionEntityRelationUpdated", tenantId, currentUser));

        return findById(document.getId(), tenantId);
    }

    /**
     * Recupera la relazione Action2Entity per id.
     *
     * @param id       id della relazione
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste
     */
    @Override
    public Action2Entity findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Action2EntityDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Action2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Action2Entity with ID " + id + " not found", RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return action2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    /**
     * Trova la relazione Action2Entity a partire dall'id dell'azione.
     *
     * @param actionId id dell'azione
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se actionId è nullo
     * @throws ResourceNotFoundBusinessException  se nessuna relazione è presente per l'azione
     */
    @Override
    public Action2Entity findByActionId(ObjectId actionId, String tenantId) {
        if (actionId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Action2EntityDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("actionId", actionId, tenantId, COLLECTION_NAME, Action2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Action with ID " + actionId + " not found in Action2Entity relation", RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return action2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    /**
     * Elimina la relazione Action2Entity per id e pubblica l'evento di cancellazione.
     *
     * @param id          id della relazione da eliminare
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     */
    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Action2Entity action2Entity = findById(id, tenantId);
        mongoDbOutputPort.deleteById(action2Entity.getId(), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterAction2EntityEvent(this, action2Entity, "/deleteActionEntityRelation", "ActionEntityRelationDeleted", tenantId, currentUser));
    }

    /**
     * Aggiunge un entityId alla relazione Action2Entity.
     *
     * @param id          id della relazione
     * @param entityId    id dell'entità da aggiungere
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     * @return            relazione aggiornata
     * @throws IllegalArgumentException           se id o entityId sono null
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste o l'id è già presente
     */
    @Override
    public Action2Entity addEntityToAction(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, entityId, "entityIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Action2Entity with ID " + id + " not found or entityId " + entityId + " already exists in the relation", RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        Action2Entity action2Entity = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterAction2EntityEvent(this, action2Entity, "/addEntityToAction", "EntityAddedToAction", tenantId, currentUser));
        return action2Entity;
    }

    /**
     * Rimuove un entityId dalla relazione Action2Entity.
     *
     * @param id          id della relazione
     * @param entityId    id dell'entità da rimuovere
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     * @return            relazione aggiornata
     * @throws IllegalArgumentException           se id o entityId sono null
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste o l'id non è presente
     */
    @Override
    public Action2Entity removeEntityFromAction(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, entityId, "entityIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Action2Entity with ID " + id + " not found or entityId " + entityId + " does not exist in the relation", RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        Action2Entity action2Entity = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterAction2EntityEvent(this, action2Entity, "/removeEntityFromAction", "EntityRemovedFromAction", tenantId, currentUser));
        return action2Entity;
    }
}
