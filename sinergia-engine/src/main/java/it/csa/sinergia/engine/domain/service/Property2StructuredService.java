package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Property2StructuredUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterProperty2StructuredEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.Property2Structured;
import it.csa.sinergia.engine.infrastructure.mapper.Property2StructuredToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Property2StructuredDocument;
import org.bson.types.ObjectId;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class Property2StructuredService implements Property2StructuredUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Property2StructuredDocument> mongoDbOutputPort;
    private final Property2StructuredToDocumentMapper property2StructuredToDocumentMapper;
    private static final String COLLECTION_NAME = "Property2Structured";

    public Property2StructuredService(EventHandler eventOutputPort, MongoDbOutputPort<Property2StructuredDocument> mongoDbOutputPort, Property2StructuredToDocumentMapper property2StructuredToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.property2StructuredToDocumentMapper = property2StructuredToDocumentMapper;
    }

    @Override
    public Property2Structured save(Property2Structured property2Structured, String tenantId, String currentUser) {
        if (property2Structured == null) {
            throw new IllegalArgumentException("Property2Structured cannot be null");
        }
        if (property2Structured.getPropertyId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Property2StructuredDocument document = mongoDbOutputPort.save(property2StructuredToDocumentMapper.domainObj2OutputObject(property2Structured), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterProperty2StructuredEvent(this, property2StructuredToDocumentMapper.outputObj2DomainObj(document), "/createProperty2StructuredRelation", "Property2StructuredRelationCreated", tenantId, currentUser));

        return findById(document.getId(), tenantId);
    }

    @Override
    public Property2Structured findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Property2StructuredDocument> document = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Property2StructuredDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Property2Structured with id " + id + " not found", RESOURCE_PROPERTY_2_STRUCTURED_PROPERTY_NOT_FOUND_ERROR_CODE);
        }
        return property2StructuredToDocumentMapper.outputObj2DomainObj(document.get());
    }

    @Override
    public Property2Structured findByPropertyId(ObjectId propertyId, String tenantId) {
        if (propertyId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        Property2StructuredDocument property2StructuredDocument = mongoDbOutputPort.findDocumentByFieldEqualsTo("propertyId", propertyId, tenantId, COLLECTION_NAME, Property2StructuredDocument.class).orElseThrow(() -> new ResourceNotFoundBusinessException("No relation property2structured found with property Id " + propertyId, RESOURCE_USER_NOT_FOUND_ERROR_CODE));

        return property2StructuredToDocumentMapper.outputObj2DomainObj(property2StructuredDocument);
    }


    @Override
    public boolean checkPropertyIdExists(ObjectId propertyId, String tenantId) {
        if (propertyId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        Optional<Property2StructuredDocument> document = mongoDbOutputPort.findDocumentByFieldEqualsTo("propertyId", propertyId, tenantId, COLLECTION_NAME, Property2StructuredDocument.class);
        return document.isPresent();
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Property2Structured property2Structured = findById(id, tenantId);
        mongoDbOutputPort.deleteById(property2Structured.getId(), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterProperty2StructuredEvent(this, property2Structured, "/deleteProperty2StructuredRelation", "Property2StructuredRelationDeleted", tenantId, currentUser));
    }

    @Override
    public Property2Structured addStructuredPropertyToId(ObjectId id, ObjectId structuredPropertyId, String tenantId, String currentUser) {
        if (id == null || structuredPropertyId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, structuredPropertyId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new TechnicalException("No structured property added to Property2Structured with id " + id, TECHNICAL_ERROR_ADDING_STRUCTURED_PROPERTY_TO_RELATION_ERROR_CODE, null);
        }
        Property2Structured updatedProperty2Structured = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterProperty2StructuredEvent(this, updatedProperty2Structured, "/addStructuredPropertyToId", "StructuredPropertyAddedToProperty2Structured", tenantId, currentUser));
        return updatedProperty2Structured;
    }

    @Override
    public Property2Structured removeStructuredPropertyFromId(ObjectId id, ObjectId structuredPropertyId, String tenantId, String currentUser) {
        if (id == null || structuredPropertyId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, structuredPropertyId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new TechnicalException("No structured property removed from Property2Structured with id " + id, TECHNICAL_ERROR_ADDING_STRUCTURED_PROPERTY_TO_RELATION_ERROR_CODE, null);
        }
        Property2Structured updatedProperty2Structured = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterProperty2StructuredEvent(this, updatedProperty2Structured, "/removeStructuredPropertyFromId", "StructuredPropertyRemovedFromProperty2Structured", tenantId, currentUser));
        return updatedProperty2Structured;

    }

    @Override
    public Property2Structured update(Property2Structured property2Structured, String tenantId, String currentUser) {
        if (property2Structured == null || property2Structured.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        findById(property2Structured.getId(), tenantId);
        Property2StructuredDocument document = mongoDbOutputPort.save(property2StructuredToDocumentMapper.domainObj2OutputObject(property2Structured), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterProperty2StructuredEvent(this, property2StructuredToDocumentMapper.outputObj2DomainObj(document), "/updateProperty2StructuredRelation", "Property2StructuredRelationUpdated", tenantId, currentUser));
        return findById(document.getId(), tenantId);
    }

    @Override
    public List<Property2Structured> findByChildId(ObjectId childId, String tenantId) {
        if (childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        return mongoDbOutputPort.findAllIdsByChildId(childId, "childrenIds", tenantId, COLLECTION_NAME, Property2StructuredDocument.class)
                .filter(documents -> !documents.isEmpty())
                .map(documents -> documents.stream()
                        .map(property2StructuredToDocumentMapper::outputObj2DomainObj)
                        .toList()
                ).orElseGet(Collections::emptyList);
    }

    @Override
    public List<Property2Structured> findByEntityId(ObjectId entityId, String tenantId) {
        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        List<Property2StructuredDocument> result = mongoDbOutputPort.findDocumentListByFieldEqualsTo("entityId", entityId, tenantId, COLLECTION_NAME, Property2StructuredDocument.class);
        return result.stream().map(property2StructuredToDocumentMapper::outputObj2DomainObj).toList();
    }
}
