package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityHierarchyListUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaEntityHierarchyListEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.SinergiaEntityHierarchyList;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaEntityHierarchyListToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityHierarchyListDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.Collections;
import java.util.List;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;


@Slf4j
public class SinergiaEntityHierarchyListService implements SinergiaEntityHierarchyListUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<SinergiaEntityHierarchyListDocument> mongoDbOutputPort;
    private final SinergiaEntityHierarchyListToDocumentMapper zoonEntityHierarchyListToDocumentMapper;
    private static final String COLLECTION_NAME = "ZoonEntityHierarchy";

    public SinergiaEntityHierarchyListService(EventHandler eventOutputPort, MongoDbOutputPort<SinergiaEntityHierarchyListDocument> mongoDbOutputPort, SinergiaEntityHierarchyListToDocumentMapper zoonEntityHierarchyListToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.zoonEntityHierarchyListToDocumentMapper = zoonEntityHierarchyListToDocumentMapper;
    }

    @Override
    public SinergiaEntityHierarchyList save(SinergiaEntityHierarchyList zoonEntityHierarchyList, String tenantId, String currentUser) {
        SinergiaEntityHierarchyListDocument document = mongoDbOutputPort.save(
                zoonEntityHierarchyListToDocumentMapper.domainObj2OutputObject(zoonEntityHierarchyList),
                tenantId,
                COLLECTION_NAME
        );
        eventOutputPort.publishAndPersist(
                new RegisterSinergiaEntityHierarchyListEvent(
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
    public SinergiaEntityHierarchyList findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaEntityHierarchyListDocument document = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, SinergiaEntityHierarchyListDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonEntityHierarchyList with ID " + id + " not found", RESOURCE_ZOON_ENTITY_HIERARCHY_LIST_NOT_FOUND_ERROR_CODE));
        return zoonEntityHierarchyListToDocumentMapper.outputObj2DomainObj(document);
    }

    @Override
    public SinergiaEntityHierarchyList findByEntityId(ObjectId entityId, String tenantId) {
        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        return mongoDbOutputPort.findDocumentByFieldEqualsTo("entityId", entityId, tenantId, COLLECTION_NAME, SinergiaEntityHierarchyListDocument.class)
                .map(zoonEntityHierarchyListToDocumentMapper::outputObj2DomainObj)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonEntityHierarchyList with Entity ID " + entityId + " not found", RESOURCE_ZOON_ENTITY_HIERARCHY_LIST_NOT_FOUND_ERROR_CODE));
    }

    @Override
    public SinergiaEntityHierarchyList addChild(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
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
        SinergiaEntityHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterSinergiaEntityHierarchyListEvent(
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
    public SinergiaEntityHierarchyList removeChild(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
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
        SinergiaEntityHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterSinergiaEntityHierarchyListEvent(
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
    public SinergiaEntityHierarchyList updateEntityId(ObjectId id, ObjectId newEntityId, String tenantId, String currentUser) {
        if (id == null ) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if ( newEntityId == null) {
            throw new IllegalArgumentException(NEW_ID_NULL_ERROR_CODE);
        }
        SinergiaEntityHierarchyList zoonEntityHierarchyList = findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.replaceFieldValue(id, "entityId", zoonEntityHierarchyList.getEntityId(), newEntityId, tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Failed to update entity ID for ZoonEntityHierarchyList with ID " + id, FAILED_UPDATE_ZOON_ENTITY_HIERARCHY_FOUND_ERROR_CODE);
        }
        SinergiaEntityHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterSinergiaEntityHierarchyListEvent(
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
    public List<SinergiaEntityHierarchyList> findByChildId(ObjectId childId, String tenantId) {
        if (childId == null) {
            throw new IllegalArgumentException(CHILD_ID_NULL_ERROR_CODE);
        }
        return mongoDbOutputPort
                .findAllIdsByChildId(childId, "childrenIds", tenantId, COLLECTION_NAME, SinergiaEntityHierarchyListDocument.class)
                .filter(documents -> !documents.isEmpty())
                .map(documents -> documents.stream()
                        .map(zoonEntityHierarchyListToDocumentMapper::outputObj2DomainObj)
                        .toList()
                )
                .orElseGet(Collections::emptyList);
    }

    @Override
    public List<SinergiaEntityHierarchyList> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, SinergiaEntityHierarchyListDocument.class)
                .stream()
                .map(zoonEntityHierarchyListToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaEntityHierarchyList zoonEntityHierarchyList = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterSinergiaEntityHierarchyListEvent(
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
