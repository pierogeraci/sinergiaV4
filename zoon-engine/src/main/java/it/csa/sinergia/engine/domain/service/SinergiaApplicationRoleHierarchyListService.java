package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.SinergiaApplicationRoleHierarchyListUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaApplicationRoleHierarchyListEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.SinergiaApplicationRoleHierarchyList;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaApplicationRoleHierarchyListToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaApplicationRoleHierarchyListDocument;
import org.bson.types.ObjectId;

import java.util.Collections;
import java.util.List;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.FAILED_UPDATE_ZOON_APPLICATION_ROLE_HIERARCHY_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ZOON_APPLICATION_ROLE_HIERARCHY_LIST_NOT_FOUND_ERROR_CODE;

public class SinergiaApplicationRoleHierarchyListService implements SinergiaApplicationRoleHierarchyListUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<SinergiaApplicationRoleHierarchyListDocument> mongoDbOutputPort;
    private final SinergiaApplicationRoleHierarchyListToDocumentMapper zoonApplicationRoleHierarchyListToDocumentMapper;
    private static final String COLLECTION_NAME = "SinergiaApplicationRoleHierarchy";
    
    public SinergiaApplicationRoleHierarchyListService(EventHandler eventOutputPort,
                                                   MongoDbOutputPort<SinergiaApplicationRoleHierarchyListDocument> mongoDbOutputPort,
                                                   SinergiaApplicationRoleHierarchyListToDocumentMapper zoonApplicationRoleHierarchyListToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.zoonApplicationRoleHierarchyListToDocumentMapper = zoonApplicationRoleHierarchyListToDocumentMapper;
    }
            
    @Override
    public SinergiaApplicationRoleHierarchyList save(SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList, String tenantId, String currentUser) {
        if (zoonApplicationRoleHierarchyList == null) {
            throw new IllegalArgumentException("SinergiaApplicationRoleHierarchyList must not be null");
        }
        if (zoonApplicationRoleHierarchyList.getApplicationRoleId() == null) {
            throw new IllegalArgumentException("ApplicationRole ID must not be null");
        }
        SinergiaApplicationRoleHierarchyListDocument document = mongoDbOutputPort.save(
                zoonApplicationRoleHierarchyListToDocumentMapper.domainObj2OutputObject(zoonApplicationRoleHierarchyList),
                tenantId,
                COLLECTION_NAME
        );
        eventOutputPort.publishAndPersist(
                new RegisterSinergiaApplicationRoleHierarchyListEvent(
                        this,
                        zoonApplicationRoleHierarchyListToDocumentMapper.outputObj2DomainObj(document),
                        "/updateSinergiaApplicationRoleHierarchy",
                        "SinergiaApplicationRoleHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    @Override
    public SinergiaApplicationRoleHierarchyList findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException("ID must not be null");
        }
        SinergiaApplicationRoleHierarchyListDocument document = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, SinergiaApplicationRoleHierarchyListDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("SinergiaApplicationRoleHierarchyList with ID " + id + " not found", RESOURCE_ZOON_APPLICATION_ROLE_HIERARCHY_LIST_NOT_FOUND_ERROR_CODE));
        return zoonApplicationRoleHierarchyListToDocumentMapper.outputObj2DomainObj(document);
    }

    @Override
    public SinergiaApplicationRoleHierarchyList findByApplicationRoleId(ObjectId applicationRoleId, String tenantId) {
        if (applicationRoleId == null) {
            throw new IllegalArgumentException("ApplicationRole ID must not be null");
        }
        SinergiaApplicationRoleHierarchyListDocument document = mongoDbOutputPort.findDocumentByFieldEqualsTo("applicationRoleId", applicationRoleId, tenantId, COLLECTION_NAME, SinergiaApplicationRoleHierarchyListDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("SinergiaApplicationRoleHierarchyList with ApplicationRole ID " + applicationRoleId + " not found", RESOURCE_ZOON_APPLICATION_ROLE_HIERARCHY_LIST_NOT_FOUND_ERROR_CODE));
        return zoonApplicationRoleHierarchyListToDocumentMapper.outputObj2DomainObj(document);
    }

    @Override
    public SinergiaApplicationRoleHierarchyList addChild(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException("ApplicationRole ID and Child ID must not be null");
        }

        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Failed to add child with ID " + childId + " to entity with ID " + id, FAILED_UPDATE_ZOON_APPLICATION_ROLE_HIERARCHY_FOUND_ERROR_CODE);
        }
        SinergiaApplicationRoleHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterSinergiaApplicationRoleHierarchyListEvent(
                        this,
                        updated,
                        "/updateSinergiaApplicationRoleHierarchy",
                        "SinergiaApplicationRoleHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );
        return updated;
    }

    @Override
    public SinergiaApplicationRoleHierarchyList removeChild(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException("ApplicationRole ID and Child ID must not be null");
        }
        findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Failed to remove child with ID " + childId + " from entity with ID " + id, FAILED_UPDATE_ZOON_APPLICATION_ROLE_HIERARCHY_FOUND_ERROR_CODE);
        }
        SinergiaApplicationRoleHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterSinergiaApplicationRoleHierarchyListEvent(
                        this,
                        updated,
                        "/updateSinergiaApplicationRoleHierarchy",
                        "SinergiaApplicationRoleHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );
        return updated;
    }

    @Override
    public SinergiaApplicationRoleHierarchyList updateApplicationRoleId(ObjectId id, ObjectId newApplicationRoleId, String tenantId, String currentUser) {
        if (id == null || newApplicationRoleId == null) {
            throw new IllegalArgumentException("ID and New ApplicationRole ID must not be null");
        }
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = findById(id, tenantId);
        UpdateResult updateResult = mongoDbOutputPort.replaceFieldValue(id, "applicationRoleId", zoonApplicationRoleHierarchyList.getApplicationRoleId(), newApplicationRoleId, tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Failed to update applicationRole ID for SinergiaApplicationRoleHierarchyList with ID " + id, FAILED_UPDATE_ZOON_APPLICATION_ROLE_HIERARCHY_FOUND_ERROR_CODE);
        }
        SinergiaApplicationRoleHierarchyList updated = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterSinergiaApplicationRoleHierarchyListEvent(
                        this,
                        updated,
                        "/updateSinergiaApplicationRoleHierarchy",
                        "SinergiaApplicationRoleHierarchyUpdated",
                        tenantId,
                        currentUser
                )
        );
        return updated;
    }

    @Override
    public List<SinergiaApplicationRoleHierarchyList> findByChildId(ObjectId childId, String tenantId) {
        if (childId == null) {
            throw new IllegalArgumentException("Child ID must not be null");
        }
        return mongoDbOutputPort
                .findAllIdsByChildId(childId, "childrenIds", tenantId, COLLECTION_NAME, SinergiaApplicationRoleHierarchyListDocument.class)
                .filter(documents -> !documents.isEmpty())
                .map(documents -> documents.stream()
                        .map(zoonApplicationRoleHierarchyListToDocumentMapper::outputObj2DomainObj)
                        .toList()
                )
                .orElseGet(Collections::emptyList);
    }

    @Override
    public List<SinergiaApplicationRoleHierarchyList> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, SinergiaApplicationRoleHierarchyListDocument.class)
                .stream()
                .map(zoonApplicationRoleHierarchyListToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        if (id == null) {
            throw new IllegalArgumentException("ID must not be null");
        }
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterSinergiaApplicationRoleHierarchyListEvent(
                        this,
                        zoonApplicationRoleHierarchyList,
                        "/deleteSinergiaApplicationRoleHierarchy",
                        "SinergiaApplicationRoleHierarchyDeleted",
                        tenantId,
                        currentUser
                )
        );
    }
}
