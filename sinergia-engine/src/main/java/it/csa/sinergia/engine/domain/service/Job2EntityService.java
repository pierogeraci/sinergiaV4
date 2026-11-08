package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Job2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterJob2EntityEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Job2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Job2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Job2EntityDocument;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class Job2EntityService implements Job2EntityUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Job2EntityDocument> mongoDbOutputPort;
    private final Job2EntityToDocumentMapper job2EntityToDocumentMapper;
    private static final String COLLECTION_NAME = "Job2Entity";

    public Job2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Job2EntityDocument> mongoDbOutputPort, Job2EntityToDocumentMapper job2EntityToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.job2EntityToDocumentMapper = job2EntityToDocumentMapper;
    }

    /**
     * Crea o aggiorna la relazione Job2Entity e pubblica l'evento di aggiornamento.
     *
     * @param job2Entity relazione job-entità da salvare
     * @param tenantId   identificativo del tenant
     * @param currentUser utente che esegue l'operazione
     * @return           relazione salvata, ricaricata dal database
     * @throws IllegalArgumentException se job2Entity è nullo o jobId è nullo/vuoto
     */
    /**
     * Crea o aggiorna la relazione Job2Entity e pubblica l'evento di aggiornamento.
     *
     * @param job2Entity  relazione job-entità da salvare
     * @param tenantId    identificativo del tenant
     * @param currentUser utente che esegue l'operazione
     * @return            relazione salvata, ricaricata dal database
     * @throws IllegalArgumentException se job2Entity è nullo o l'id del job è mancante
     */
    @Override
    public Job2Entity save(Job2Entity job2Entity, String tenantId, String currentUser) {
        if (job2Entity == null) {
            throw new IllegalArgumentException("Job2Entity must not be null");
        }
        if (job2Entity.getJobId() == null || job2Entity.getJobId().toHexString().isEmpty()) {
            throw new IllegalArgumentException("Job ID must not be null or empty");
        }
        Job2EntityDocument document = mongoDbOutputPort.save(job2EntityToDocumentMapper.domainObj2OutputObject(job2Entity), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterJob2EntityEvent(this, job2EntityToDocumentMapper.outputObj2DomainObj(document), "/updateEntityJobRelation", "EntityJobRelationUpdated", tenantId, currentUser));

        return findById(document.getId(), tenantId);
    }

    /**
     * Recupera la relazione Job2Entity per id.
     *
     * @param id       id della relazione
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException          se id è nullo
     * @throws ResourceNotFoundBusinessException se non trovata
     */
    @Override
    public Job2Entity findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException("ID must not be null");
        }
        Optional<Job2EntityDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Job2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Job2Entity with ID " + id + " not found", RESOURCE_ZOON_JOB2ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return job2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public Job2Entity findByJobId(ObjectId jobId, String tenantId) {
        if (jobId == null) {
            throw new IllegalArgumentException("ZoonJob ID cannot be null");
        }
        Optional<Job2EntityDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("jobId", jobId, tenantId, COLLECTION_NAME, Job2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("ZoonJob with ID " + jobId + " not found in Job2Entity relation", RESOURCE_ZOON_JOB2ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return job2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Job2Entity job2Entity = findById(id, tenantId);
        mongoDbOutputPort.deleteById(job2Entity.getId(), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterJob2EntityEvent(this, job2Entity, "/deleteEntityJobRelation", "EntityJobDeleted", tenantId, currentUser));

    }

    @Override
    public Job2Entity addEntityToJob(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException("Job ID and Entity ID must not be null");
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, entityId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new BusinessRuleViolationException("Entity already exists in the relation Job2Entity with ID " + id, BUSINESS_RULE_VIOLATION_ENTITY_ALREADY_ASSOCIATED_TO_JOB_ERROR_CODE);
        }
        Job2Entity updatedJob2Entity = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterJob2EntityEvent(this, updatedJob2Entity, "/addEntityToJob", "EntityAddedToJob", tenantId, currentUser));
        return updatedJob2Entity;
    }

    @Override
    public Job2Entity removeEntityFromJob(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException("Job ID and Entity ID must not be null");
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, entityId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Entity does not exist in the relation Job2Entity with ID " + id, BUSINESS_RULE_VIOLATION_ENTITY_NOT_ASSOCIATED_TO_JOB_ERROR_CODE);
        }
        Job2Entity updatedJob2Entity = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterJob2EntityEvent(this, updatedJob2Entity, "/removeEntityFromJob", "EntityRemovedFromJob", tenantId, currentUser));
        return updatedJob2Entity;
    }

    @Override
    public List<Job2Entity> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Job2EntityDocument.class)
                .stream()
                .map(job2EntityToDocumentMapper::outputObj2DomainObj)
                .toList();
    }
}
