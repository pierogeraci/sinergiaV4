package it.hndigee.zoonengine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.hndigee.zoonengine.application.inputport.ZoonApplicationRoleHierarchyListUseCase;
import it.hndigee.zoonengine.application.outputport.EventHandler;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.event.RegisterZoonApplicationRoleHierarchyListEvent;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.model.ZoonApplicationRoleHierarchyList;
import it.hndigee.zoonengine.infrastructure.mapper.ZoonApplicationRoleHierarchyListToDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonApplicationRoleHierarchyListDocument;
import org.bson.types.ObjectId;

import java.util.Collections;
import java.util.List;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.FAILED_UPDATE_ZOON_APPLICATION_ROLE_HIERARCHY_FOUND_ERROR_CODE;
import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ZOON_APPLICATION_ROLE_HIERARCHY_LIST_NOT_FOUND_ERROR_CODE;

public class ZoonApplicationRoleHierarchyListService implements ZoonApplicationRoleHierarchyListUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<ZoonApplicationRoleHierarchyListDocument> mongoDbOutputPort;
    private final ZoonApplicationRoleHierarchyListToDocumentMapper zoonApplicationRoleHierarchyListToDocumentMapper;
    private static final String COLLECTION_NAME = "ZoonApplicationRoleHierarchy";
    
    public ZoonApplicationRoleHierarchyListService(EventHandler eventOutputPort,
                                                   MongoDbOutputPort<ZoonApplicationRoleHierarchyListDocument> mongoDbOutputPort,
                                                   ZoonApplicationRoleHierarchyListToDocumentMapper zoonApplicationRoleHierarchyListToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.zoonApplicationRoleHierarchyListToDocumentMapper = zoonApplicationRoleHierarchyListToDocumentMapper;
    }
            
    @Override
    public ZoonApplicationRoleHierarchyList save(ZoonApplicationRoleHierarchyList zoonApplicationRoleHierarchyList, String tenantId, String currentUser) {
        if (zoonApplicationRoleHierarchyList == null) {
            throw new IllegalArgumentException("ZoonApplicationRoleHierarchyList must not be null");
        }
        if (zoonApplicationRoleHierarchyList.getApplicationRoleId() == null) {
            throw new IllegalArgumentException("ApplicationRole ID must not be null");
        }
        ZoonApplicationRoleHierarchyListDocument document = mongoDbOutputPort.save(
                zoonApplicationRoleHierarchyListToDocumentMapper.domainObj2OutputObject(zoonApplicationRoleHierarchyList),
                tenantId,
                COLLECTION_NAME
        );
        eventOutputPort.publishAndPersist(
                new RegisterZoonApplicationRoleHierarchyListEvent(
                        this,
                        zoonApplicationRoleHierarchyListToDocumentMapper.outputObj2DomainObj(document),
                        "/updateZoonApplicationRoleHierarchy",
                        "ZoonApplicationRoleHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    @Override
    public ZoonApplicationRoleHierarchyList findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException("ID must not be null");
        }
        ZoonApplicationRoleHierarchyListDocument document = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, ZoonApplicationRoleHierarchyListDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonApplicationRoleHierarchyList with ID " + id + " not found", RESOURCE_ZOON_APPLICATION_ROLE_HIERARCHY_LIST_NOT_FOUND_ERROR_CODE));
        return zoonApplicationRoleHierarchyListToDocumentMapper.outputObj2DomainObj(document);
    }

    @Override
    public ZoonApplicationRoleHierarchyList findByApplicationRoleId(ObjectId applicationRoleId, String tenantId) {
        if (applicationRoleId == null) {
            throw new IllegalArgumentException("ApplicationRole ID must not be null");
        }
        ZoonApplicationRoleHierarchyListDocument document = mongoDbOutputPort.findDocumentByFieldEqualsTo("applicationRoleId", applicationRoleId, tenantId, COLLECTION_NAME, ZoonApplicationRoleHierarchyListDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonApplicationRoleHierarchyList with ApplicationRole ID " + applicationRoleId + " not found", RESOURCE_ZOON_APPLICATION_ROLE_HIERARCHY_LIST_NOT_FOUND_ERROR_CODE));
        return zoonApplicationRoleHierarchyListToDocumentMapper.outputObj2DomainObj(document);
    }

    @Override
    public ZoonApplicationRoleHierarchyList addChild(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException("ApplicationRole ID and Child ID must not be null");
        }

        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Failed to add child with ID " + childId + " to entity with ID " + id, FAILED_UPDATE_ZOON_APPLICATION_ROLE_HIERARCHY_FOUND_ERROR_CODE);
        }
        ZoonApplicationRoleHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterZoonApplicationRoleHierarchyListEvent(
                        this,
                        updated,
                        "/updateZoonApplicationRoleHierarchy",
                        "ZoonApplicationRoleHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );
        return updated;
    }

    @Override
    public ZoonApplicationRoleHierarchyList removeChild(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException("ApplicationRole ID and Child ID must not be null");
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Failed to remove child with ID " + childId + " from entity with ID " + id, FAILED_UPDATE_ZOON_APPLICATION_ROLE_HIERARCHY_FOUND_ERROR_CODE);
        }
        ZoonApplicationRoleHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterZoonApplicationRoleHierarchyListEvent(
                        this,
                        updated,
                        "/updateZoonApplicationRoleHierarchy",
                        "ZoonApplicationRoleHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );
        return updated;
    }

    @Override
    public ZoonApplicationRoleHierarchyList updateApplicationRoleId(ObjectId id, ObjectId newApplicationRoleId, String tenantId, String currentUser) {
        if (id == null || newApplicationRoleId == null) {
            throw new IllegalArgumentException("ID and New ApplicationRole ID must not be null");
        }
        ZoonApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.replaceFieldValue(id, "applicationRoleId", zoonApplicationRoleHierarchyList.getApplicationRoleId(), newApplicationRoleId, tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Failed to update applicationRole ID for ZoonApplicationRoleHierarchyList with ID " + id, FAILED_UPDATE_ZOON_APPLICATION_ROLE_HIERARCHY_FOUND_ERROR_CODE);
        }
        ZoonApplicationRoleHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterZoonApplicationRoleHierarchyListEvent(
                        this,
                        updated,
                        "/updateZoonApplicationRoleHierarchy",
                        "ZoonApplicationRoleHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );
        return updated;
    }

    @Override
    public List<ZoonApplicationRoleHierarchyList> findByChildId(ObjectId childId, String tenantId) {
        if (childId == null) {
            throw new IllegalArgumentException("Child ID must not be null");
        }
        return mongoDbOutputPort
                .findAllIdsByChildId(childId, "childrenIds", tenantId, COLLECTION_NAME, ZoonApplicationRoleHierarchyListDocument.class)
                .filter(documents -> !documents.isEmpty())
                .map(documents -> documents.stream()
                        .map(zoonApplicationRoleHierarchyListToDocumentMapper::outputObj2DomainObj)
                        .toList()
                )
                .orElseGet(Collections::emptyList);
    }

    @Override
    public List<ZoonApplicationRoleHierarchyList> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, ZoonApplicationRoleHierarchyListDocument.class)
                .stream()
                .map(zoonApplicationRoleHierarchyListToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        if (id == null) {
            throw new IllegalArgumentException("ID must not be null");
        }
        ZoonApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterZoonApplicationRoleHierarchyListEvent(
                        this,
                        zoonApplicationRoleHierarchyList,
                        "/deleteZoonApplicationRoleHierarchy",
                        "ZoonApplicationRoleHierarchyDeleted",
                        tenantId,
                        currentUser
                )
        );
    }
}
