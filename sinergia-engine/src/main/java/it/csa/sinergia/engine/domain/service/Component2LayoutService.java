package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Component2LayoutUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterComponent2LayoutEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Component2Layout;
import it.csa.sinergia.engine.infrastructure.mapper.Component2LayoutToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Component2LayoutDocument;
import org.bson.types.ObjectId;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class Component2LayoutService implements Component2LayoutUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Component2LayoutDocument> mongoDbOutputPort;
    private final Component2LayoutToDocumentMapper component2LayoutToDocumentMapper;
    private static final String COLLECTION_NAME = "Component2Layout";

    public Component2LayoutService(EventHandler eventOutputPort, MongoDbOutputPort<Component2LayoutDocument> mongoDbOutputPort, Component2LayoutToDocumentMapper component2LayoutToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.component2LayoutToDocumentMapper = component2LayoutToDocumentMapper;
    }

    /**
     * Crea o aggiorna la relazione Component2Layout e pubblica l'evento di creazione.
     *
     * @param component2Layout relazione componente-layout da salvare
     * @param tenantId         identificativo del tenant
     * @param currentUser      utente che esegue l'operazione
     * @return                 relazione salvata, ricaricata dal database
     * @throws IllegalArgumentException se component2Layout è nullo o privo di componentId
     */
    @Override
    public Component2Layout save(Component2Layout component2Layout, String tenantId, String currentUser) {
        if (component2Layout == null) {
            throw new IllegalArgumentException("Property2Layout cannot be null");
        }
        if (component2Layout.getComponentId() == null) {
            throw new IllegalArgumentException("Property2Layout must have a propertyId");
        }
        Component2LayoutDocument document = mongoDbOutputPort.save(component2LayoutToDocumentMapper.domainObj2OutputObject(component2Layout), tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterComponent2LayoutEvent(this, component2LayoutToDocumentMapper.outputObj2DomainObj(document), "/createPropertyLayoutRelation", "PropertyLayoutRelationCreated", tenantId, currentUser));

        return findById(document.getId(), tenantId);
    }

    /**
     * Recupera la relazione Component2Layout per id.
     *
     * @param id       id della relazione
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException          se id è nullo
     * @throws ResourceNotFoundBusinessException se non trovata
     */
    @Override
    public Component2Layout findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Component2LayoutDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Component2LayoutDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Property2Layout with ID " + id + " not found", RESOURCE_ZOON_PROPERTY2PERMISSION_NOT_FOUND_ERROR_CODE);
        }
        return component2LayoutToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Component2LayoutDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Component2LayoutDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Property2Layout with ID " + id + " not found", RESOURCE_ZOON_PROPERTY2PERMISSION_NOT_FOUND_ERROR_CODE);
        }
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(new RegisterComponent2LayoutEvent(this, component2LayoutToDocumentMapper.outputObj2DomainObj(existingRelation.get()), "/deletePropertyLayoutRelation", "PropertyLayoutRelationDeleted", tenantId, currentUser));
    }

    @Override
    public Component2Layout findByComponentId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Component2LayoutDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("componentId", id, tenantId, COLLECTION_NAME, Component2LayoutDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Property2Layout with property ID " + id + " not found", RESOURCE_ZOON_PROPERTY2PERMISSION_NOT_FOUND_ERROR_CODE);
        }
        return component2LayoutToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public Component2Layout addLayoutToComponent(ObjectId id, ObjectId layoutId, String tenantId, String currentUser) {
        if (id == null || layoutId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, layoutId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new IllegalArgumentException("Failed to add layout to property with ID " + id);
        }
        Component2Layout updatedComponent2Layout = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterComponent2LayoutEvent(this, updatedComponent2Layout, "/addLayoutToProperty", "LayoutAddedToProperty", tenantId, currentUser));
        return updatedComponent2Layout;
    }

    @Override
    public Component2Layout removeLayoutFromComponent(ObjectId id, ObjectId layoutId, String tenantId, String currentUser) {
        if (id == null || layoutId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, layoutId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new IllegalArgumentException("Failed to remove layout from property with ID " + id);
        }
        Component2Layout updatedComponent2Layout = findById(id, tenantId);
        eventOutputPort.publishAndPersist(new RegisterComponent2LayoutEvent(this, updatedComponent2Layout, "/removeLayoutFromProperty", "LayoutRemovedFromProperty", tenantId, currentUser));
        return updatedComponent2Layout;
    }

    @Override
    public List<Component2Layout> findByChildId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(CHILD_ID_NULL_ERROR_CODE);
        }
        return mongoDbOutputPort
                .findAllIdsByChildId(id, "childrenIds", tenantId, COLLECTION_NAME, Component2LayoutDocument.class)
                .filter(documents -> !documents.isEmpty())
                .map(documents -> documents.stream()
                        .map(component2LayoutToDocumentMapper::outputObj2DomainObj)
                        .toList()
                )
                .orElseGet(Collections::emptyList);
    }

    @Override
    public List<Component2Layout> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Component2LayoutDocument.class)
                .stream()
                .map(component2LayoutToDocumentMapper::outputObj2DomainObj)
                .toList();
    }
}
