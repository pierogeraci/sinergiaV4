package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Workflow2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterWorkflow2EntityEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Workflow2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Workflow2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Workflow2EntityDocument;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.OBJECT_ID_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE;

public class Workflow2EntityService implements Workflow2EntityUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Workflow2EntityDocument> mongoDbOutputPort;
    private final Workflow2EntityToDocumentMapper workflow2EntityToDocumentMapper;
    private static final String COLLECTION_NAME = "Workflow2Entity";

    public Workflow2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Workflow2EntityDocument> mongoDbOutputPort, Workflow2EntityToDocumentMapper workflow2EntityToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.workflow2EntityToDocumentMapper = workflow2EntityToDocumentMapper;
    }


    /**
     * Crea una nuova relazione Workflow2Entity e pubblica l'evento di aggiornamento.
     *
     * @param workflow2Entity relazione workflow-entità da creare
     * @param tenantId        identificativo del tenant
     * @param currentUser     utente che esegue l'operazione
     * @return                relazione creata, ricaricata dal database
     * @throws IllegalArgumentException se workflow2Entity è nullo
     */
    @Override
    public Workflow2Entity create(Workflow2Entity workflow2Entity, String tenantId, String currentUser) {
        if (workflow2Entity == null) {
            throw new IllegalArgumentException("Workflow2Entity cannot be null");
        }

        if (workflow2Entity.getChildrenIds() == null) {
            workflow2Entity.setChildrenIds(new ArrayList<>(0));
        }

        Workflow2EntityDocument document = mongoDbOutputPort.save(
                workflow2EntityToDocumentMapper.domainObj2OutputObject(workflow2Entity),
                tenantId,
                COLLECTION_NAME
        );

        eventOutputPort.publishAndPersist(
                new RegisterWorkflow2EntityEvent(
                        this,
                        workflow2EntityToDocumentMapper.outputObj2DomainObj(document),
                        "/updateWorkflowEntityRelation",
                        "WorkflowEntityRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    /**
     * Aggiorna una relazione Workflow2Entity esistente e pubblica l'evento.
     *
     * @param workflow2Entity relazione da aggiornare (deve avere id valorizzato)
     * @param tenantId        identificativo del tenant
     * @param currentUser     utente che esegue l'operazione
     * @return                relazione aggiornata, ricaricata dal database
     * @throws IllegalArgumentException se workflow2Entity o il suo id sono null
     */
    @Override
    public Workflow2Entity update(Workflow2Entity workflow2Entity, String tenantId, String currentUser) {
        if (workflow2Entity == null || workflow2Entity.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        findById(workflow2Entity.getId(), tenantId);

        Workflow2EntityDocument document = mongoDbOutputPort.save(
                workflow2EntityToDocumentMapper.domainObj2OutputObject(workflow2Entity),
                tenantId,
                COLLECTION_NAME
        );
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));
        eventOutputPort.publishAndPersist(
                new RegisterWorkflow2EntityEvent(
                        this,
                        workflow2EntityToDocumentMapper.outputObj2DomainObj(document),
                        "/updateWorkflowEntityRelation",
                        "WorkflowEntityRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    @Override
    public Workflow2Entity findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Workflow2EntityDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Workflow2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Workflow2Entity with ID " + id + " not found", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return workflow2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public Workflow2Entity findByWorkflowId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Workflow2EntityDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("workflowId", id, tenantId, COLLECTION_NAME, Workflow2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Workflow with ID " + id + " not found in Workflow2Entity relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return workflow2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public List<Workflow2Entity> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Workflow2EntityDocument.class)
                .stream()
                .distinct()
                .filter(w2e -> !w2e.getChildrenIds().isEmpty())
                .map(workflow2EntityToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Workflow2Entity workflow2Entity = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterWorkflow2EntityEvent(
                        this,
                        workflow2Entity,
                        "/deleteWorkflowEntityRelation",
                        "WorkflowEntityRelationDeleted",
                        tenantId,
                        currentUser
                )
        );
    }

    @Override
    public Workflow2Entity addChildToWorkflow(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Workflow with ID " + id + " not found or child already exists in the relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Workflow2Entity updatedWorkflow = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterWorkflow2EntityEvent(
                        this,
                        updatedWorkflow,
                        "/addChildToWorkflow",
                        "ChildAddedToWorkflow",
                        tenantId,
                        currentUser
                )
        );
        return updatedWorkflow;
    }

    @Override
    public Workflow2Entity removeChildFromWorkflow(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Workflow with ID " + id + " not found or child does not exist in the relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Workflow2Entity updatedWorkflow = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterWorkflow2EntityEvent(
                        this,
                        updatedWorkflow,
                        "/removeChildFromWorkflow",
                        "ChildRemovedFromWorkflow",
                        tenantId,
                        currentUser
                )
        );
        return updatedWorkflow;
    }
}
