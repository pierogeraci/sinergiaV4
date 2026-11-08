package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Job2PolicyUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterJob2PolicyEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Job2Policy;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.mapper.Job2PolicyToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Job2PolicyDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.OBJECT_ID_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_JOB_POLICY_NOT_FOUND_ERROR_CODE;

public class Job2PolicyService implements Job2PolicyUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Job2PolicyDocument> mongoDbOutputPort;
    private final Job2PolicyToDocumentMapper job2PolicyToDocumentMapper;
    private static final String COLLECTION_NAME = "Job2Policy";

    public Job2PolicyService(EventHandler eventOutputPort, MongoDbOutputPort<Job2PolicyDocument> mongoDbOutputPort, Job2PolicyToDocumentMapper job2PolicyToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.job2PolicyToDocumentMapper = job2PolicyToDocumentMapper;
    }


    @Override
    public Job2Policy create(Job2Policy policy2Policy, String tenantId, String currentUser) {
        if (policy2Policy == null) {
            throw new IllegalArgumentException("Job2Policy cannot be null");
        }

        if (policy2Policy.getJobId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        if (policy2Policy.getChildrenIds() == null) {
            policy2Policy.setChildrenIds(new ArrayList<>(0));
        }

        Job2PolicyDocument document = mongoDbOutputPort.save(
                job2PolicyToDocumentMapper.domainObj2OutputObject(policy2Policy),
                tenantId,
                COLLECTION_NAME
        );
        document.setCreationUser(currentUser);
        document.setCreationDate(java.util.Date.from(java.time.Instant.now()));
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));
        eventOutputPort.publishAndPersist(
                new RegisterJob2PolicyEvent(
                        this,
                        job2PolicyToDocumentMapper.outputObj2DomainObj(document),
                        "/updateJobPolicyRelation",
                        "JobPolicyRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    @Override
    public Job2Policy update(Job2Policy policy2Policy, String tenantId, String currentUser) {
        if (policy2Policy == null || policy2Policy.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        findById(policy2Policy.getId(), tenantId);

        Job2PolicyDocument document = mongoDbOutputPort.save(
                job2PolicyToDocumentMapper.domainObj2OutputObject(policy2Policy),
                tenantId,
                COLLECTION_NAME
        );
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));
        eventOutputPort.publishAndPersist(
                new RegisterJob2PolicyEvent(
                        this,
                        job2PolicyToDocumentMapper.outputObj2DomainObj(document),
                        "/updateJobPolicyRelation",
                        "JobPolicyRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    @Override
    public Job2Policy findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Job2PolicyDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Job2PolicyDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Job2Policy with ID " + id + " not found", RESOURCE_JOB_POLICY_NOT_FOUND_ERROR_CODE);
        }
        return job2PolicyToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public Job2Policy findByJobIdAndEntityId(ObjectId jobId, ObjectId entityId, String tenantId) {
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

        SearchResults<Job2PolicyDocument> searchResults = mongoDbOutputPort.search(searchCriteria, tenantId, COLLECTION_NAME, Job2PolicyDocument.class);
        if (searchResults.getItems().isEmpty()) {
            throw new ResourceNotFoundBusinessException("Job2Policy with Job ID " + jobId + " and Entity ID " + entityId + " not found", RESOURCE_JOB_POLICY_NOT_FOUND_ERROR_CODE);
        }
        Job2PolicyDocument existingRelation = searchResults.getItems().get(0);

        return job2PolicyToDocumentMapper.outputObj2DomainObj(existingRelation);
    }

    @Override
    public List<Job2Policy> findByEntityId(ObjectId entityId, String tenantId) {
        SearchFilter filterJobId = new SearchFilter("entityId", SearchOperationType.EQ, SearchLogicalCondition.AND, entityId);
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(List.of(filterJobId));

        SearchResults<Job2PolicyDocument> searchResults = mongoDbOutputPort.search(searchCriteria, tenantId, COLLECTION_NAME, Job2PolicyDocument.class);
        if (searchResults.getItems().isEmpty()) {
            return Collections.emptyList();
        }
        List<Job2PolicyDocument> items = searchResults.getItems();
        return items.stream()
                .map(job2PolicyToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public List<Job2Policy> findByChildId(ObjectId childId, String tenantId) {
        if (childId == null) {
            throw new IllegalArgumentException("Child ID must not be null");
        }
        return mongoDbOutputPort
                .findAllIdsByChildId(childId, "childrenIds", tenantId, COLLECTION_NAME, Job2PolicyDocument.class)
                .filter(documents -> !documents.isEmpty())
                .map(documents -> documents.stream()
                        .map(job2PolicyToDocumentMapper::outputObj2DomainObj)
                        .toList()
                )
                .orElseGet(Collections::emptyList);
    }

    @Override
    public List<Job2Policy> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Job2PolicyDocument.class)
                .stream()
                .distinct()
                .filter(w2e -> !w2e.getChildrenIds().isEmpty())
                .map(job2PolicyToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Job2Policy policy2Policy = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterJob2PolicyEvent(
                        this,
                        policy2Policy,
                        "/deleteJobPolicyRelation",
                        "JobPolicyRelationDeleted",
                        tenantId,
                        currentUser
                )
        );
    }

    @Override
    public Job2Policy addChildToPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Policy with ID " + id + " not found or child already exists in the relation", RESOURCE_JOB_POLICY_NOT_FOUND_ERROR_CODE);
        }

        Job2Policy updatedPolicy = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterJob2PolicyEvent(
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

    @Override
    public Job2Policy removeChildFromPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Policy with ID " + id + " not found or child does not exist in the relation", RESOURCE_JOB_POLICY_NOT_FOUND_ERROR_CODE);
        }

        Job2Policy updatedPolicy = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterJob2PolicyEvent(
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
