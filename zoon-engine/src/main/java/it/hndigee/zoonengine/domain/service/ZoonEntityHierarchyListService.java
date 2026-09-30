package it.hndigee.zoonengine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.hndigee.zoonengine.application.inputport.ZoonEntityHierarchyListUseCase;
import it.hndigee.zoonengine.application.outputport.EventHandler;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.event.RegisterZoonEntityHierarchyListEvent;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.model.ZoonEntityHierarchyList;
import it.hndigee.zoonengine.infrastructure.mapper.ZoonEntityHierarchyListToDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonEntityHierarchyListDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.Collections;
import java.util.List;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.*;


@Slf4j
public class ZoonEntityHierarchyListService implements ZoonEntityHierarchyListUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<ZoonEntityHierarchyListDocument> mongoDbOutputPort;
    private final ZoonEntityHierarchyListToDocumentMapper zoonEntityHierarchyListToDocumentMapper;
    private static final String COLLECTION_NAME = "ZoonEntityHierarchy";

    public ZoonEntityHierarchyListService(EventHandler eventOutputPort, MongoDbOutputPort<ZoonEntityHierarchyListDocument> mongoDbOutputPort, ZoonEntityHierarchyListToDocumentMapper zoonEntityHierarchyListToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.zoonEntityHierarchyListToDocumentMapper = zoonEntityHierarchyListToDocumentMapper;
    }

    @Override
    public ZoonEntityHierarchyList save(ZoonEntityHierarchyList zoonEntityHierarchyList, String tenantId, String currentUser) {
        ZoonEntityHierarchyListDocument document = mongoDbOutputPort.save(
                zoonEntityHierarchyListToDocumentMapper.domainObj2OutputObject(zoonEntityHierarchyList),
                tenantId,
                COLLECTION_NAME
        );
        eventOutputPort.publishAndPersist(
                new RegisterZoonEntityHierarchyListEvent(
                        this,
                        zoonEntityHierarchyListToDocumentMapper.outputObj2DomainObj(document),
                        "/updateZoonEntityHierarchy",
                        "ZoonEntityHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    @Override
    public ZoonEntityHierarchyList findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        ZoonEntityHierarchyListDocument document = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, ZoonEntityHierarchyListDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonEntityHierarchyList with ID " + id + " not found", RESOURCE_ZOON_ENTITY_HIERARCHY_LIST_NOT_FOUND_ERROR_CODE));
        return zoonEntityHierarchyListToDocumentMapper.outputObj2DomainObj(document);
    }

    @Override
    public ZoonEntityHierarchyList findByEntityId(ObjectId entityId, String tenantId) {
        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        return mongoDbOutputPort.findDocumentByFieldEqualsTo("entityId", entityId, tenantId, COLLECTION_NAME, ZoonEntityHierarchyListDocument.class)
                .map(zoonEntityHierarchyListToDocumentMapper::outputObj2DomainObj)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonEntityHierarchyList with Entity ID " + entityId + " not found", RESOURCE_ZOON_ENTITY_HIERARCHY_LIST_NOT_FOUND_ERROR_CODE));
    }

    @Override
    public ZoonEntityHierarchyList addChild(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null ) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if ( childId == null) {
            throw new IllegalArgumentException(CHILD_ID_NULL_ERROR_CODE);
        }

        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Failed to add child with ID " + childId + " to entity with ID " + id, FAILED_UPDATE_ZOON_ENTITY_HIERARCHY_FOUND_ERROR_CODE);
        }
        ZoonEntityHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterZoonEntityHierarchyListEvent(
                        this,
                         updated,
                        "/updateZoonEntityHierarchy",
                        "ZoonEntityHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );
        return updated;

    }

    @Override
    public ZoonEntityHierarchyList removeChild(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null ) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if ( childId == null) {
            throw new IllegalArgumentException(CHILD_ID_NULL_ERROR_CODE);
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Failed to remove child with ID " + childId + " from entity with ID " + id, FAILED_UPDATE_ZOON_ENTITY_HIERARCHY_FOUND_ERROR_CODE);
        }
        ZoonEntityHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterZoonEntityHierarchyListEvent(
                        this,
                         updated,
                        "/updateZoonEntityHierarchy",
                        "ZoonEntityHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );
        return updated;
    }

    @Override
    public ZoonEntityHierarchyList updateEntityId(ObjectId id, ObjectId newEntityId, String tenantId, String currentUser) {
        if (id == null ) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if ( newEntityId == null) {
            throw new IllegalArgumentException(NEW_ID_NULL_ERROR_CODE);
        }
        ZoonEntityHierarchyList zoonEntityHierarchyList = findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.replaceFieldValue(id, "entityId", zoonEntityHierarchyList.getEntityId(), newEntityId, tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Failed to update entity ID for ZoonEntityHierarchyList with ID " + id, FAILED_UPDATE_ZOON_ENTITY_HIERARCHY_FOUND_ERROR_CODE);
        }
        ZoonEntityHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterZoonEntityHierarchyListEvent(
                        this,
                         updated,
                        "/updateZoonEntityHierarchy",
                        "ZoonEntityHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );
        return updated;
    }

    @Override
    public List<ZoonEntityHierarchyList> findByChildId(ObjectId childId, String tenantId) {
        if (childId == null) {
            throw new IllegalArgumentException(CHILD_ID_NULL_ERROR_CODE);
        }
        return mongoDbOutputPort
                .findAllIdsByChildId(childId, "childrenIds", tenantId, COLLECTION_NAME, ZoonEntityHierarchyListDocument.class)
                .filter(documents -> !documents.isEmpty())
                .map(documents -> documents.stream()
                        .map(zoonEntityHierarchyListToDocumentMapper::outputObj2DomainObj)
                        .toList()
                )
                .orElseGet(Collections::emptyList);
    }

    @Override
    public List<ZoonEntityHierarchyList> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, ZoonEntityHierarchyListDocument.class)
                .stream()
                .map(zoonEntityHierarchyListToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        ZoonEntityHierarchyList zoonEntityHierarchyList = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterZoonEntityHierarchyListEvent(
                        this,
                         zoonEntityHierarchyList,
                        "/deleteZoonEntityHierarchy",
                        "ZoonEntityHierarchyDeleted",
                        tenantId,
                        currentUser
                )
        );
    }
}
