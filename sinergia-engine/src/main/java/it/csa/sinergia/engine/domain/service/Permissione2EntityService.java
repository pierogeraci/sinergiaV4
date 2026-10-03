package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Permission2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterPermission2EntityEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Permission2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Permission2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Permission2EntityDocument;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.OBJECT_ID_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ZOON_PERMISSION2ENTITY_NOT_FOUND_ERROR_CODE;

public class Permissione2EntityService implements Permission2EntityUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Permission2EntityDocument> mongoDbOutputPort;
    private final Permission2EntityToDocumentMapper permission2EntityToDocumentMapper;
    private static final String COLLECTION_NAME = "Permission2Entity";

    public Permissione2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Permission2EntityDocument> mongoDbOutputPort, Permission2EntityToDocumentMapper permission2EntityToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.permission2EntityToDocumentMapper = permission2EntityToDocumentMapper;
    }

    @Override
    public Permission2Entity save(Permission2Entity permission2Entity, String tenantId, String currentUser) {
        if (permission2Entity == null) {
            throw new IllegalArgumentException("Permission2Entity cannot be null");
        }
        if (permission2Entity.getPermissionId() == null) {
            throw new IllegalArgumentException("Permission2Entity must have a permissionId");
        }
        Permission2EntityDocument document = mongoDbOutputPort.save(permission2EntityToDocumentMapper.domainObj2OutputObject(permission2Entity), tenantId, COLLECTION_NAME);
        document.setCreationUser(currentUser);
        document.setCreationDate(Date.from(Instant.now()));
        document.setModificationUser(currentUser);
        document.setModificationDate(Date.from(Instant.now()));
        eventOutputPort.publishAndPersist(new RegisterPermission2EntityEvent(this, permission2EntityToDocumentMapper.outputObj2DomainObj(document), "/createPermissioneEntityRelation", "PermissionEntityRelationCreated", tenantId, currentUser));

        return findById(document.getId(), tenantId);
    }

    @Override
    public Permission2Entity findById(ObjectId permission2EntityId, String tenantId) {
        if (permission2EntityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Permission2EntityDocument> existingRelation = mongoDbOutputPort.findById(permission2EntityId, tenantId, COLLECTION_NAME, Permission2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Permission2Entity with ID " + permission2EntityId + " not found", RESOURCE_ZOON_PERMISSION2ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return permission2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public void deleteById(ObjectId permission2EntityId, String tenantId, String currentUser) {
        if (permission2EntityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Permission2Entity permission2Entity = findById(permission2EntityId, tenantId);
        mongoDbOutputPort.deleteById(permission2EntityId, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterPermission2EntityEvent(this, permission2Entity, "/deletePermissioneEntityRelation", "PermissionEntityRelationDeleted", tenantId, currentUser));

    }

    @Override
    public Permission2Entity findByPermissionId(ObjectId permissionId, String tenantId) {
        if (permissionId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Permission2EntityDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("permissionId", permissionId, tenantId, COLLECTION_NAME, Permission2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Permission2Entity with permissionId " + permissionId + " not found", RESOURCE_ZOON_PERMISSION2ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return permission2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public Permission2Entity addEntityToPermission(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, entityId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new IllegalArgumentException("Failed to add entity to permission");
        }
        Permission2Entity updatedPermission2Entity = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterPermission2EntityEvent(this, updatedPermission2Entity, "/addEntityToPermission", "EntityAddedToPermission", tenantId, currentUser));
        return updatedPermission2Entity;
    }

    @Override
    public Permission2Entity removeEntityFromPermission(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, entityId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new IllegalArgumentException("Failed to remove entity from permission");
        }
        Permission2Entity updatedPermission2Entity = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterPermission2EntityEvent(this, updatedPermission2Entity, "/removeEntityFromPermission", "EntityRemovedFromPermission", tenantId, currentUser));
        return updatedPermission2Entity;
    }

    @Override
    public List<Permission2Entity> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Permission2EntityDocument.class)
                .stream()
                .map(permission2EntityToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

}
