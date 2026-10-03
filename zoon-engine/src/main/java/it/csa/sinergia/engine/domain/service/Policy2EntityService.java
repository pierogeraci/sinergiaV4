package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Policy2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterPolicy2EntityEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Policy2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Policy2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Policy2EntityDocument;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.OBJECT_ID_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_POLICY_ENTITY_NOT_FOUND_ERROR_CODE;

public class Policy2EntityService implements Policy2EntityUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Policy2EntityDocument> mongoDbOutputPort;
    private final Policy2EntityToDocumentMapper policy2EntityToDocumentMapper;
    private static final String COLLECTION_NAME = "Policy2Entity";

    public Policy2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Policy2EntityDocument> mongoDbOutputPort, Policy2EntityToDocumentMapper policy2EntityToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.policy2EntityToDocumentMapper = policy2EntityToDocumentMapper;
    }


    @Override
    public Policy2Entity create(Policy2Entity policy2Entity, String tenantId, String currentUser) {
        if (policy2Entity == null) {
            throw new IllegalArgumentException("Policy2Entity cannot be null");
        }

        if (policy2Entity.getChildrenIds() == null) {
            policy2Entity.setChildrenIds(new ArrayList<>(0));
        }

        Policy2EntityDocument document = mongoDbOutputPort.save(
                policy2EntityToDocumentMapper.domainObj2OutputObject(policy2Entity),
                tenantId,
                COLLECTION_NAME
        );

        eventOutputPort.publishAndPersist(
                new RegisterPolicy2EntityEvent(
                        this,
                        policy2EntityToDocumentMapper.outputObj2DomainObj(document),
                        "/updatePolicyEntityRelation",
                        "PolicyEntityRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    @Override
    public Policy2Entity update(Policy2Entity policy2Entity, String tenantId, String currentUser) {
        if (policy2Entity == null || policy2Entity.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        findById(policy2Entity.getId(), tenantId);

        Policy2EntityDocument document = mongoDbOutputPort.save(
                policy2EntityToDocumentMapper.domainObj2OutputObject(policy2Entity),
                tenantId,
                COLLECTION_NAME
        );
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));
        eventOutputPort.publishAndPersist(
                new RegisterPolicy2EntityEvent(
                        this,
                        policy2EntityToDocumentMapper.outputObj2DomainObj(document),
                        "/updatePolicyEntityRelation",
                        "PolicyEntityRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    @Override
    public Policy2Entity findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Policy2EntityDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Policy2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Policy2Entity with ID " + id + " not found", RESOURCE_POLICY_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return policy2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public Policy2Entity findByPolicyId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Policy2EntityDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("policyId", id, tenantId, COLLECTION_NAME, Policy2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Policy with ID " + id + " not found in Policy2Entity relation", RESOURCE_POLICY_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return policy2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    public List<Policy2Entity> findByEntityIdAndName(String tenantId) {

        mongoDbOutputPort.findByChild(tenantId, COLLECTION_NAME, "entityId", "name", Policy2EntityDocument.class);

        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Policy2EntityDocument.class)
                .stream()
                .distinct()
                .filter(w2e -> !w2e.getChildrenIds().isEmpty())
                .map(policy2EntityToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public List<Policy2Entity> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Policy2EntityDocument.class)
                .stream()
                .distinct()
                .filter(w2e -> !w2e.getChildrenIds().isEmpty())
                .map(policy2EntityToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public List<Policy2Entity> findAllNotDeleted(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Policy2EntityDocument.class)
                .stream()
                .distinct()
                .filter(w2e -> !w2e.getChildrenIds().isEmpty())
                .map(policy2EntityToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Policy2Entity policy2Entity = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterPolicy2EntityEvent(
                        this,
                        policy2Entity,
                        "/deletePolicyEntityRelation",
                        "PolicyEntityRelationDeleted",
                        tenantId,
                        currentUser
                )
        );
    }

    @Override
    public Policy2Entity addChildToPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Policy with ID " + id + " not found or child already exists in the relation", RESOURCE_POLICY_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Policy2Entity updatedPolicy = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterPolicy2EntityEvent(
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
    public Policy2Entity removeChildFromPolicy(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Policy with ID " + id + " not found or child does not exist in the relation", RESOURCE_POLICY_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Policy2Entity updatedPolicy = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterPolicy2EntityEvent(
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
