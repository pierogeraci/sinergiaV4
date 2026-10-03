package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Component2PermissionUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterComponent2PermissionEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Component2Permission;
import it.csa.sinergia.engine.infrastructure.mapper.Component2PermissionToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Component2PermissionDocument;
import org.bson.types.ObjectId;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class Component2PermissionService implements Component2PermissionUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Component2PermissionDocument> mongoDbOutputPort;
    private final Component2PermissionToDocumentMapper component2PermissionToDocumentMapper;
    private static final String COLLECTION_NAME = "Component2Permission";

    public Component2PermissionService(EventHandler eventOutputPort, MongoDbOutputPort<Component2PermissionDocument> mongoDbOutputPort, Component2PermissionToDocumentMapper component2PermissionToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.component2PermissionToDocumentMapper = component2PermissionToDocumentMapper;
    }

    @Override
    public Component2Permission save(Component2Permission component2Permission, String tenantId, String currentUser) {
        if (component2Permission == null) {
            throw new IllegalArgumentException("Property2Permission cannot be null");
        }
        if (component2Permission.getComponentId() == null) {
            throw new IllegalArgumentException("Property2Permission must have a propertyId");
        }
        Component2PermissionDocument document = mongoDbOutputPort.save(component2PermissionToDocumentMapper.domainObj2OutputObject(component2Permission), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterComponent2PermissionEvent(this, component2PermissionToDocumentMapper.outputObj2DomainObj(document), "/createPropertyPermissionRelation", "PropertyPermissionRelationCreated", tenantId, currentUser));

        return findById(document.getId(), tenantId);
    }

    @Override
    public Component2Permission findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Component2PermissionDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Component2PermissionDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Property2Permission with ID " + id + " not found", RESOURCE_ZOON_PROPERTY2PERMISSION_NOT_FOUND_ERROR_CODE);
        }
        return component2PermissionToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Component2PermissionDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Component2PermissionDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Property2Permission with ID " + id + " not found", RESOURCE_ZOON_PROPERTY2PERMISSION_NOT_FOUND_ERROR_CODE);
        }
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterComponent2PermissionEvent(this, component2PermissionToDocumentMapper.outputObj2DomainObj(existingRelation.get()), "/deletePropertyPermissionRelation", "PropertyPermissionRelationDeleted", tenantId, currentUser));
    }

    @Override
    public Component2Permission findByComponentId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Component2PermissionDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("componentId", id, tenantId, COLLECTION_NAME, Component2PermissionDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Property2Permission with property ID " + id + " not found", RESOURCE_ZOON_PROPERTY2PERMISSION_NOT_FOUND_ERROR_CODE);
        }
        return component2PermissionToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    public Component2Permission checkExistingComponents(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Component2PermissionDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("componentId", id, tenantId, COLLECTION_NAME, Component2PermissionDocument.class);

        return existingRelation.map(component2PermissionToDocumentMapper::outputObj2DomainObj).orElse(null);
    }

    @Override
    public Component2Permission addPermissionToComponent(ObjectId id, ObjectId permissionId, String tenantId, String currentUser) {
        if (id == null || permissionId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, permissionId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new IllegalArgumentException("Failed to add permission to property with ID " + id);
        }
        Component2Permission updatedComponent2Permission = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterComponent2PermissionEvent(this, updatedComponent2Permission, "/addPermissionToProperty", "PermissionAddedToProperty", tenantId, currentUser));
        return updatedComponent2Permission;
    }

    @Override
    public Component2Permission removePermissionFromComponent(ObjectId id, ObjectId permissionId, String tenantId, String currentUser) {
        if (id == null || permissionId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, permissionId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new IllegalArgumentException("Failed to remove permission from property with ID " + id);
        }
        Component2Permission updatedComponent2Permission = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterComponent2PermissionEvent(this, updatedComponent2Permission, "/removePermissionFromProperty", "PermissionRemovedFromProperty", tenantId, currentUser));
        return updatedComponent2Permission;
    }

    @Override
    public List<Component2Permission> findByChildId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(CHILD_ID_NULL_ERROR_CODE);
        }
        return mongoDbOutputPort
                .findAllIdsByChildId(id, "childrenIds", tenantId, COLLECTION_NAME, Component2PermissionDocument.class)
                .filter(documents -> !documents.isEmpty())
                .map(documents -> documents.stream()
                        .map(component2PermissionToDocumentMapper::outputObj2DomainObj)
                        .toList()
                )
                .orElseGet(Collections::emptyList);
    }

    @Override
    public List<Component2Permission> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Component2PermissionDocument.class)
                .stream()
                .map(component2PermissionToDocumentMapper::outputObj2DomainObj)
                .toList();
    }
}
