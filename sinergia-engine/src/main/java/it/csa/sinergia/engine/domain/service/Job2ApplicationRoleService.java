package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Job2ApplicationRoleUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterJob2ApplicationRoleEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Job2ApplicationRole;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.mapper.Job2ApplicationRoleToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaPageableMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Job2ApplicationRoleDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class Job2ApplicationRoleService implements Job2ApplicationRoleUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Job2ApplicationRoleDocument> mongoDbOutputPort;
    private final Job2ApplicationRoleToDocumentMapper job2ApplicationRoleToDocumentMapper;
    private static final String COLLECTION_NAME = "Job2ApplicationRole";

    public Job2ApplicationRoleService(EventHandler eventOutputPort, MongoDbOutputPort<Job2ApplicationRoleDocument> mongoDbOutputPort, Job2ApplicationRoleToDocumentMapper job2ApplicationRoleToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.job2ApplicationRoleToDocumentMapper = job2ApplicationRoleToDocumentMapper;
    }

    @Autowired
    private SearchCriteriaMapper searchCriteria2QueryMapper;
    @Autowired
    private SearchCriteriaPageableMapper searchCriteriaPageableMapper;

    @Override
    public Job2ApplicationRole save(Job2ApplicationRole job2ApplicationRole, String tenantId, String currentUser) {
        if (job2ApplicationRole == null) {
            throw new IllegalArgumentException("Job2ApplicationRole must not be null");
        }
        if (job2ApplicationRole.getJobId() == null || job2ApplicationRole.getJobId().toHexString().isEmpty()) {
            throw new IllegalArgumentException("Job ID must not be null or empty");
        }
        Job2ApplicationRoleDocument document = mongoDbOutputPort.save(job2ApplicationRoleToDocumentMapper.domainObj2OutputObject(job2ApplicationRole), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterJob2ApplicationRoleEvent(this, job2ApplicationRoleToDocumentMapper.outputObj2DomainObj(document), "/updateApplicationRoleJobRelation", "ApplicationRoleJobRelationUpdated", tenantId, currentUser));

        return findById(document.getId(), tenantId);
    }

    @Override
    public Job2ApplicationRole findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Job2ApplicationRoleDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Job2ApplicationRoleDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Job2ApplicationRole with ID " + id + " not found", RESOURCE_JOB_2_APPLICATION_ROLE_NOT_FOUND_ERROR_CODE);
        }
        return job2ApplicationRoleToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public Job2ApplicationRole findByJobIdAndEntityId(ObjectId jobId, ObjectId entityId, String tenantId) {
        if (jobId == null) {
            throw new IllegalArgumentException("ZoonJob ID cannot be null");
        }
        if (entityId == null) {
            throw new IllegalArgumentException("SinergiaEntity ID cannot be null");
        }
        SearchFilter filterJobId = new SearchFilter("jobId", SearchOperationType.EQ, SearchLogicalCondition.AND, jobId);
        SearchFilter filterEntityId = new SearchFilter("entityId", SearchOperationType.EQ, SearchLogicalCondition.AND, entityId);
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(List.of(filterJobId, filterEntityId));

        SearchResults<Job2ApplicationRoleDocument> searchResults = mongoDbOutputPort.search(searchCriteria, tenantId, COLLECTION_NAME, Job2ApplicationRoleDocument.class);
        if (searchResults.getItems().isEmpty()) {
            return null;
        }
        Job2ApplicationRoleDocument existingRelation = searchResults.getItems().get(0);

        return job2ApplicationRoleToDocumentMapper.outputObj2DomainObj(existingRelation);
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Job2ApplicationRole job2ApplicationRole = findById(id, tenantId);
        mongoDbOutputPort.deleteById(job2ApplicationRole.getId(), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterJob2ApplicationRoleEvent(this, job2ApplicationRole, "/deleteApplicationRoleJobRelation", "ApplicationRoleJobDeleted", tenantId, currentUser));

    }

    @Override
    public Job2ApplicationRole addApplicationRoleToJob(ObjectId id, ObjectId applicationRoleId, String tenantId, String currentUser) {
        if (id == null || applicationRoleId == null) {
            throw new IllegalArgumentException("Job ID and ApplicationRole ID must not be null");
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, applicationRoleId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Application Role already exists in the relation Job2ApplicationRole with ID " + id, BUSINESS_RULE_VIOLATION_APPLICATION_ROLE_ALREADY_EXSISTS_ERROR_CODE);
        }
        Job2ApplicationRole updatedJob2ApplicationRole = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterJob2ApplicationRoleEvent(this, updatedJob2ApplicationRole, "/addApplicationRoleToJob", "JobAddedToApplicationRole", tenantId, currentUser));
        return updatedJob2ApplicationRole;
    }

    @Override
    public Job2ApplicationRole removeApplicationRoleFromJob(ObjectId id, ObjectId applicationRoleId, String tenantId, String currentUser) {
        if (id == null || applicationRoleId == null) {
            throw new IllegalArgumentException("Job ID and ApplicationRole ID must not be null");
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, applicationRoleId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Application Role does not exist in the relation Job2ApplicationRole with ID " + id, BUSINESS_RULE_VIOLATION_APPLICATION_ROLE_NOT_ASSOCIATED_TO_JOB_ERROR_CODE);
        }
        Job2ApplicationRole updatedJob2ApplicationRole = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterJob2ApplicationRoleEvent(this, updatedJob2ApplicationRole, "/removeApplicationRoleFromJob", "ApplicationRoleRemovedFromJob", tenantId, currentUser));
        return updatedJob2ApplicationRole;
    }

    @Override
    public Job2ApplicationRole update(Job2ApplicationRole job2ApplicationRole, String tenantId, String currentUser) {
        if (job2ApplicationRole == null || job2ApplicationRole.getId() == null || job2ApplicationRole.getJobId() == null || job2ApplicationRole.getEntityId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        ObjectId id = job2ApplicationRole.getId();
        // Ensure it exists (and not logically deleted)
        Job2ApplicationRole existing = findById(id, tenantId);

        // Perform an update (no upsert) and only publish event if something actually changed
        Job2ApplicationRoleDocument docToUpdate = job2ApplicationRoleToDocumentMapper.domainObj2OutputObject(job2ApplicationRole);
        com.mongodb.client.result.UpdateResult updateResult = mongoDbOutputPort.update(docToUpdate, tenantId, COLLECTION_NAME);

        if (updateResult.getModifiedCount() > 0) {
            // Publish only on real change to avoid event loops
            eventOutputPort.publishAndPersist(new RegisterJob2ApplicationRoleEvent(this, job2ApplicationRole, "/updateJobAndEntityIds", "JobAndEntityIdsUpdated", tenantId, currentUser));
        }

        // Return the latest stored entity (if no changes, return existing; otherwise re-read)
        return updateResult.getModifiedCount() > 0 ? findById(id, tenantId) : existing;
    }

    @Override
    public List<Job2ApplicationRole> findByChildId(ObjectId childId, String tenantId) {
        if (childId == null) {
            throw new IllegalArgumentException("Child ID must not be null");
        }
        return mongoDbOutputPort
                .findAllIdsByChildId(childId, "childrenIds", tenantId, COLLECTION_NAME, Job2ApplicationRoleDocument.class)
                .filter(documents -> !documents.isEmpty())
                .map(documents -> documents.stream()
                        .map(job2ApplicationRoleToDocumentMapper::outputObj2DomainObj)
                        .toList()
                )
                .orElseGet(Collections::emptyList);
    }

    @Override
    public List<Job2ApplicationRole> findByEntityId(ObjectId entityId, String tenantId) {
        SearchFilter filterJobId = new SearchFilter("entityId", SearchOperationType.EQ, SearchLogicalCondition.AND, entityId);
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(List.of(filterJobId));

        SearchResults<Job2ApplicationRoleDocument> searchResults = mongoDbOutputPort.search(searchCriteria, tenantId, COLLECTION_NAME, Job2ApplicationRoleDocument.class);
        if (searchResults.getItems().isEmpty()) {
            return Collections.emptyList();
        }
        List<Job2ApplicationRoleDocument> items = searchResults.getItems();
        return items.stream()
                .map(job2ApplicationRoleToDocumentMapper::outputObj2DomainObj)
                .toList();
    }
}
