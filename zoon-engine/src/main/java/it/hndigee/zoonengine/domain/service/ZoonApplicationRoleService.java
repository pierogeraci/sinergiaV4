package it.hndigee.zoonengine.domain.service;

import io.micrometer.common.util.StringUtils;
import it.hndigee.zoonengine.application.inputport.Job2ApplicationRoleUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonApplicationRoleHierarchyListUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonApplicationRoleUseCase;
import it.hndigee.zoonengine.application.outputport.EventHandler;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.event.RegisterZoonApplicationRoleEvent;
import it.hndigee.zoonengine.domain.exception.BusinessRuleViolationException;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import it.hndigee.zoonengine.domain.model.*;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import it.hndigee.zoonengine.domain.model.search.SearchFilter;
import it.hndigee.zoonengine.domain.model.search.SearchLogicalCondition;
import it.hndigee.zoonengine.domain.model.search.SearchOperationType;
import it.hndigee.zoonengine.infrastructure.mapper.ZoonApplicationRoleToDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonApplicationRoleDocument;
import it.hndigee.zoonengine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.*;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.*;

public class ZoonApplicationRoleService implements ZoonApplicationRoleUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<ZoonApplicationRoleDocument> mongoDbOutputPort;
    private final ZoonApplicationRoleHierarchyListUseCase zoonApplicationRoleHierarchyListUseCase;
    private final Job2ApplicationRoleUseCase job2ApplicationRoleUseCase;

    private static final String COLLECTION_NAME = "ZoonApplicationRoleModel";

    @Autowired
    private ZoonApplicationRoleToDocumentMapper zoonApplicationRoleToDocumentMapper;

    public ZoonApplicationRoleService(EventHandler eventOutputPort, MongoDbOutputPort<ZoonApplicationRoleDocument> mongoDbOutputPort, ZoonApplicationRoleHierarchyListUseCase zoonApplicationRoleHierarchyListUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.zoonApplicationRoleHierarchyListUseCase = zoonApplicationRoleHierarchyListUseCase;
        this.job2ApplicationRoleUseCase = job2ApplicationRoleUseCase;
    }

    @Override
    public ZoonApplicationRole create(ZoonApplicationRole role, String tenantId, String user) {
        validateNewRole(role, tenantId);
        initializeRole(role, tenantId, user);
        inheritFromParentIfNeeded(role, tenantId);
        saveHierarchy(role.getId(), tenantId, user);
        bindJobsToRole(role, tenantId, user);
        ZoonApplicationRole created = persistRole(role, 0, tenantId, user);
        publishEvent(created, "/createZoonApplicationRole", "ZoonApplicationRoleCreated", tenantId, user);
        return created;
    }

    @Override
    public ZoonApplicationRole update(ZoonApplicationRole role, String tenantId, String user) {
        validateExistingRole(role, tenantId);
        ZoonApplicationRoleDocument previousDoc = findLatestDoc(role.getId(), tenantId);
        ZoonApplicationRoleDocument newDoc = prepareVersionedUpdate(role, previousDoc, user);
        updateHierarchyLinks(role.getId(), newDoc.getId(), tenantId, user);
        updateJobLinks(role, newDoc.getId(), tenantId, user);
        mongoDbOutputPort.update(previousDoc, tenantId, COLLECTION_NAME);
        ZoonApplicationRole saved = persistAndReturn(newDoc, tenantId);
        publishEvent(saved, "/updatedZoonApplicationRole", "ZoonApplicationRoleUpdated", tenantId, user);
        return saved;
    }

    @Override
    public ZoonApplicationRole findById(ObjectId zoonApplicationRoleId, String tenantId) {
        if (zoonApplicationRoleId == null) {
            throw new IllegalArgumentException("ZoonApplicationRole ID cannot be null");
        }
        Optional<ZoonApplicationRoleDocument> document = mongoDbOutputPort.findById(zoonApplicationRoleId, tenantId, COLLECTION_NAME, ZoonApplicationRoleDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("ZoonApplicationRole not found with id: " + zoonApplicationRoleId, RESOURCE_ZOON_APPLICATION_ROLE_NOT_FOUND_ERROR_CODE);
        }
        return zoonApplicationRoleToDocumentMapper.outputObj2DomainObj(document.get());
    }

    @Override
    public void deleteById(ObjectId roleId, String tenantId, String user) {
        validateRoleId(roleId);
        deleteChildrenRecursively(roleId, tenantId, user);
        removeFromHierarchy(roleId, tenantId, user);
        ZoonApplicationRole role = findById(roleId, tenantId);
        removeFromJobs(roleId, tenantId, user);
        mongoDbOutputPort.logicalDelete(roleId, tenantId, COLLECTION_NAME, user);
        publishEvent(role, "/deletedZoonApplicationRole", "ZoonApplicationRoleDeleted", tenantId, user);
    }

    @Override
    public Optional<ZoonApplicationRole> findByName(String roleName, String tenantId) {
        if (StringUtils.isBlank(roleName)) {
            throw new IllegalArgumentException("ApplicationRole name cannot be null or empty");
        }
        Optional<ZoonApplicationRoleDocument> document = mongoDbOutputPort.findDocumentByFieldEqualsTo("roleName", roleName, tenantId, COLLECTION_NAME, ZoonApplicationRoleDocument.class);
        return document.map(zoonApplicationRoleToDocumentMapper::outputObj2DomainObj);
    }

    private List<ZoonApplicationRoleDocument> getZoonApplicationRoleDocumentList(String name, String tenantId) {
        return mongoDbOutputPort.findDocumentListByFieldEqualsTo("roleName", name, tenantId, COLLECTION_NAME, ZoonApplicationRoleDocument.class);
    }

    @Override
    public Optional<ZoonApplicationRole> findByNameLastVersion(String name, String tenantId) {
        List<ZoonApplicationRoleDocument> documents = getZoonApplicationRoleDocumentList(name, tenantId);

        return documents.stream().max(Comparator.comparingInt(ZoonApplicationRoleDocument::getVersion)).map(zoonApplicationRoleToDocumentMapper::outputObj2DomainObj);
    }

    @Override
    public List<ZoonApplicationRoleResponseDTO> findAll(String tenantId) {

        List<ZoonApplicationRoleHierarchyList> hierarchyList = zoonApplicationRoleHierarchyListUseCase.findAll(tenantId);

        List<ObjectId> applicationRoleIds = hierarchyList.stream().map(ZoonApplicationRoleHierarchyList::getApplicationRoleId).distinct().toList();

        List<ZoonApplicationRoleDocument> documents = mongoDbOutputPort.findByIds(applicationRoleIds, tenantId, COLLECTION_NAME, ZoonApplicationRoleDocument.class);

        if (documents == null || documents.isEmpty()) {
            return Collections.emptyList();
        }

        return documents.stream().map(zoonApplicationRoleToDocumentMapper::outputObj2DomainObj).map(applicationRole -> {
            ZoonApplicationRoleResponseDTO dto = new ZoonApplicationRoleResponseDTO();
            dto.setId(applicationRole.getId().toHexString());
            dto.setRoleName(applicationRole.getRoleName());
            return dto;
        }).toList();
    }

    @Override
    public SearchResults<ZoonApplicationRole> search(SearchCriteria searchCriteria, String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        if (searchCriteria == null) {
            throw new IllegalArgumentException(SEARCH_CRITERIA_NULL_ERROR_CODE);
        }

        ArrayList<SearchFilter> filters = new ArrayList<>();
        if (searchCriteria.getFilters() != null) {
            filters = new ArrayList<>(searchCriteria.getFilters());
        }
        SearchFilter versionFilter = new SearchFilter("latestVersion", SearchOperationType.EQ, SearchLogicalCondition.AND, true);
        filters.add(versionFilter);
        searchCriteria.setFilters(filters);

        SearchResults<ZoonApplicationRoleDocument> searchResults = mongoDbOutputPort.search(searchCriteria, tenantId, COLLECTION_NAME, ZoonApplicationRoleDocument.class);

        SearchResults<ZoonApplicationRole> results = new SearchResults<>();
        results.setPageNumber(searchResults.getPageNumber());
        results.setPageSize(searchResults.getPageSize());
        results.setTotalElements(searchResults.getTotalElements());
        results.setTotalPages(searchResults.getTotalPages());
        results.setItems(searchResults.getItems().stream().map(zoonApplicationRoleToDocumentMapper::outputObj2DomainObj).toList());
        return results;
    }

    private void validateNewRole(ZoonApplicationRole role, String tenantId) {
        if (role == null) throw new IllegalArgumentException("ZoonApplicationRole cannot be null");
        findByNameLastVersion(role.getRoleName(), tenantId).ifPresent(r -> {
            throw new BusinessRuleViolationException("Role with name already exists", BUSINESS_RULE_VIOLATION_APPLICATION_ROLE_NAME_ALREADY_EXISTS_ERROR_CODE);
        });
        if (role.getId() == null) role.setId(new ObjectId());
    }

    private void validateExistingRole(ZoonApplicationRole role, String tenantId) {
        if (role == null || role.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<ZoonApplicationRoleDocument> doc = mongoDbOutputPort.findById(role.getId(), tenantId, COLLECTION_NAME, ZoonApplicationRoleDocument.class);
        if (doc.isEmpty())
            throw new ResourceNotFoundBusinessException("Role not found", RESOURCE_ZOON_APPLICATION_ROLE_NOT_FOUND_ERROR_CODE);
        if (!role.getRoleName().equals(doc.get().getRoleName())) {
            throw new BusinessRuleViolationException("Role name cannot be changed", BUSINESS_RULE_VIOLATION_APPLICATION_ROLE_NAME_CANNOT_BE_CHANGED_ERROR_CODE);
        }

    }

    private void validateRoleId(ObjectId roleId) {
        if (roleId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
    }


    private void initializeRole(ZoonApplicationRole role, String tenantId, String user) {
        if (role.getParentId() == null) return;
        ZoonApplicationRole parent = findById(role.getParentId(), tenantId);
        ZoonApplicationRoleHierarchyList parentList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(parent.getId(), tenantId);
        zoonApplicationRoleHierarchyListUseCase.addChild(parentList.getId(), role.getId(), tenantId, user);
        zoonApplicationRoleHierarchyListUseCase.findByChildId(parent.getId(), tenantId).forEach(h -> zoonApplicationRoleHierarchyListUseCase.addChild(h.getId(), role.getId(), tenantId, user));
        inheritFromParent(role, parent);
    }

    private void inheritFromParentIfNeeded(ZoonApplicationRole role, String tenantId) {
        if (role.getParentId() != null) {
            ZoonApplicationRole parent = findById(role.getParentId(), tenantId);
            role.setZoonJobs(parent.getZoonJobs());
        }
    }

    void inheritFromParent(ZoonApplicationRole child, ZoonApplicationRole parent) {
        child.setZoonJobs(parent.getZoonJobs());
    }

    private void saveHierarchy(ObjectId id, String tenantId, String user) {
        ZoonApplicationRoleHierarchyList hierarchy = new ZoonApplicationRoleHierarchyList();
        hierarchy.setId(new ObjectId());
        hierarchy.setApplicationRoleId(id);
        hierarchy.setChildrenIds(new ArrayList<>());
        zoonApplicationRoleHierarchyListUseCase.save(hierarchy, tenantId, user);
    }

    private ZoonApplicationRole persistRole(ZoonApplicationRole role, int version, String tenantId, String user) {
        ZoonApplicationRoleDocument doc = zoonApplicationRoleToDocumentMapper.domainObj2OutputObject(role);
        doc.setVersion(version);
        doc.setCreationUser(user);
        doc.setCreationDate(Date.from(Instant.now()));
        doc.setModificationUser(user);
        doc.setModificationDate(Date.from(Instant.now()));
        doc.setLatestVersion(true);
        ZoonApplicationRoleDocument saved = mongoDbOutputPort.save(doc, tenantId, COLLECTION_NAME);
        return findById(saved.getId(), tenantId);
    }

    private ZoonApplicationRoleDocument prepareVersionedUpdate(ZoonApplicationRole role, ZoonApplicationRoleDocument previous, String user) {
        previous.setLatestVersion(false);
        previous.setModificationUser(user);
        previous.setModificationDate(Date.from(Instant.now()));
        ZoonApplicationRoleDocument newDoc = zoonApplicationRoleToDocumentMapper.domainObj2OutputObject(role);
        newDoc.setId(new ObjectId());
        newDoc.setVersion(previous.getVersion() + 1);
        newDoc.setCreationUser(user);
        newDoc.setCreationDate(Date.from(Instant.now()));
        newDoc.setModificationUser(user);
        newDoc.setModificationDate(Date.from(Instant.now()));
        newDoc.setLatestVersion(true);
        return newDoc;
    }

    private void bindJobsToRole(ZoonApplicationRole role, String tenantId, String user) {
        if (role.getZoonJobs() == null) return;
        for (ZoonJob job : role.getZoonJobs()) {
            ObjectId relationId = job2ApplicationRoleUseCase.findByJobIdAndEntityId(job.getId(), job.getEntityId(), tenantId).getId();
            job2ApplicationRoleUseCase.addApplicationRoleToJob(relationId, role.getId(), tenantId, user);
        }
    }

    private ZoonApplicationRoleDocument findLatestDoc(ObjectId roleId, String tenantId) {
        return mongoDbOutputPort.findById(roleId, tenantId, COLLECTION_NAME, ZoonApplicationRoleDocument.class).orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonApplicationRole not found with id: " + roleId, RESOURCE_ZOON_APPLICATION_ROLE_NOT_FOUND_ERROR_CODE));
    }

    private void updateHierarchyLinks(ObjectId oldId, ObjectId newId, String tenantId, String user) {
        for (ZoonApplicationRoleHierarchyList h : zoonApplicationRoleHierarchyListUseCase.findByChildId(oldId, tenantId)) {
            zoonApplicationRoleHierarchyListUseCase.removeChild(h.getId(), oldId, tenantId, user);
            zoonApplicationRoleHierarchyListUseCase.addChild(h.getId(), newId, tenantId, user);
        }
        ZoonApplicationRoleHierarchyList current = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(oldId, tenantId);
        zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(current.getId(), newId, tenantId, user);
    }

    private void updateJobLinks(ZoonApplicationRole role, ObjectId newId, String tenantId, String user) {
        List<Job2ApplicationRole> existingLinks = job2ApplicationRoleUseCase.findByChildId(role.getId(), tenantId);

        if (role.getZoonJobs() != null) {
            for (ZoonJob job : role.getZoonJobs()) {
                Job2ApplicationRole link = job2ApplicationRoleUseCase.findByJobIdAndEntityId(job.getId(), job.getEntityId(), tenantId);
                if (link != null) {
                    job2ApplicationRoleUseCase.addApplicationRoleToJob(link.getId(), newId, tenantId, user);
                } else {
                    Job2ApplicationRole newLink = new Job2ApplicationRole();
                    newLink.setJobId(job.getId());
                    newLink.setEntityId(job.getEntityId());
                    Job2ApplicationRole saved = job2ApplicationRoleUseCase.save(newLink, tenantId, user);
                    job2ApplicationRoleUseCase.addApplicationRoleToJob(saved.getId(), newId, tenantId, user);
                }
            }
        }

        for (Job2ApplicationRole link : existingLinks) {
            if (!link.getChildrenIds().contains(role.getId())) continue;
            job2ApplicationRoleUseCase.removeApplicationRoleFromJob(link.getId(), role.getId(), tenantId, user);
        }
    }

    private void deleteChildrenRecursively(ObjectId id, String tenantId, String user) {
        List<ObjectId> children = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(id, tenantId).getChildrenIds();
        while (!children.isEmpty()) {
            for (ObjectId child : children) {
                if (zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(child, tenantId).getChildrenIds().isEmpty()) {
                    deleteById(child, tenantId, user);
                    break;
                }
            }
            children = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(id, tenantId).getChildrenIds();
        }
    }

    private void removeFromHierarchy(ObjectId id, String tenantId, String user) {
        ObjectId hierarchyId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(id, tenantId).getId();
        zoonApplicationRoleHierarchyListUseCase.deleteById(hierarchyId, tenantId, user);
        zoonApplicationRoleHierarchyListUseCase.findByChildId(id, tenantId).forEach(h -> zoonApplicationRoleHierarchyListUseCase.removeChild(h.getId(), id, tenantId, user));
    }

    private void removeFromJobs(ObjectId roleId, String tenantId, String user) {
        List<Job2ApplicationRole> links = job2ApplicationRoleUseCase.findByChildId(roleId, tenantId);
        for (Job2ApplicationRole link : links) {
            job2ApplicationRoleUseCase.removeApplicationRoleFromJob(link.getId(), roleId, tenantId, user);
            if (link.getChildrenIds().isEmpty()) {
                job2ApplicationRoleUseCase.deleteById(link.getId(), tenantId, user);
            }
        }
    }

    private ZoonApplicationRole persistAndReturn(ZoonApplicationRoleDocument document, String tenantId) {
        ZoonApplicationRoleDocument saved = mongoDbOutputPort.save(document, tenantId, COLLECTION_NAME);
        if (saved == null || saved.getId() == null) {
            throw new TechnicalException("Failed to save ZoonApplicationRole", TECHNICAL_ERROR_FAILED_CREATING_APPLICATION_ROLE_ERROR_CODE, new Exception("InsertOneResult was null"));
        }
        return findById(saved.getId(), tenantId);
    }


    private void publishEvent(ZoonApplicationRole role, String path, String name, String tenantId, String user) {
        eventOutputPort.publishAndPersist(new RegisterZoonApplicationRoleEvent(this, role, path, name, tenantId, user));
    }

}
