package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Property2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterProperty2EntityEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Property2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Property2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Property2EntityDocument;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class Property2EntityService implements Property2EntityUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Property2EntityDocument> mongoDbOutputPort;
    private final Property2EntityToDocumentMapper property2EntityToDocumentMapper;
    private static final String COLLECTION_NAME = "Property2Entity";

    public Property2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Property2EntityDocument> mongoDbOutputPort, Property2EntityToDocumentMapper property2EntityToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.property2EntityToDocumentMapper = property2EntityToDocumentMapper;
    }

    /**
     * Crea o aggiorna la relazione Property2Entity e pubblica l'evento di aggiornamento.
     *
     * @param property2Entity relazione proprietà-entità da salvare
     * @param tenantId        identificativo del tenant
     * @param currentUser     utente che esegue l'operazione
     * @return                relazione salvata, ricaricata dal database
     */
    @Override
    public Property2Entity save(Property2Entity property2Entity, String tenantId, String currentUser) {
        Property2EntityDocument document = mongoDbOutputPort.save(property2EntityToDocumentMapper.domainObj2OutputObject(property2Entity), tenantId, COLLECTION_NAME);
        document.setCreationUser(currentUser);
        document.setCreationDate(Date.from(Instant.now()));
        document.setModificationUser(currentUser);
        document.setModificationDate(Date.from(Instant.now()));;
        eventOutputPort.publishAndPersist(new RegisterProperty2EntityEvent(this, property2EntityToDocumentMapper.outputObj2DomainObj(document), "/updateEntityPropertyRelation", "EntityPropertyRelationUpdated", tenantId, currentUser));

        return findById(document.getId(), tenantId);
    }

    @Override
    public Property2Entity findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Property2EntityDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Property2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Entity2Property with ID " + id + " not found", RESOURCE_PROPERTY_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return property2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public List<Property2Entity> findAll(String tenantId) {
        List<Property2EntityDocument> documents = mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Property2EntityDocument.class);
        return documents.stream().map(property2EntityToDocumentMapper::outputObj2DomainObj).toList();
    }

    @Override
    public Property2Entity findByPropertyId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Property2EntityDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("propertyId", id, tenantId, COLLECTION_NAME, Property2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("ZoonProperty with ID " + id + " not found in Property2Entities relation", RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE);
        }
        return property2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Property2Entity property2Entity = findByPropertyId(id, tenantId);
        mongoDbOutputPort.deleteById(property2Entity.getId(), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterProperty2EntityEvent(this, property2Entity, "/deleteEntityPropertyRelation", "EntityPropertyRelationDeleted", tenantId, currentUser));
    }

    @Override
    public Property2Entity addEntityToProperty(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, entityId, "entityIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Property with ID " + id + " not found or entity already exists in the relation", RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE);
        }
        Property2Entity updatedProperty = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterProperty2EntityEvent(this, updatedProperty, "/addEntityToProperty", "EntityAddedToProperty", tenantId, currentUser));
        return updatedProperty;
    }

    @Override
    public Property2Entity removeEntityFromProperty(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, entityId, "entityIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Property with ID " + id + " not found or entity does not exist in the relation", RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE);
        }
        Property2Entity updatedProperty = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterProperty2EntityEvent(this, updatedProperty, "/removeEntityFromProperty", "EntityRemovedFromProperty", tenantId, currentUser));
        return updatedProperty;
    }
}
