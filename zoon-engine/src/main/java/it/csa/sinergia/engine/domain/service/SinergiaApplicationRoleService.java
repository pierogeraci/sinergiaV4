package it.csa.sinergia.engine.domain.service;

import io.micrometer.common.util.StringUtils;
import it.csa.sinergia.engine.application.inputport.Job2ApplicationRoleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaApplicationRoleHierarchyListUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaApplicationRoleUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaApplicationRoleEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaApplicationRoleToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaApplicationRoleDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class SinergiaApplicationRoleService implements SinergiaApplicationRoleUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<SinergiaApplicationRoleDocument> mongoDbOutputPort;
    private final SinergiaApplicationRoleHierarchyListUseCase zoonApplicationRoleHierarchyListUseCase;
    private final Job2ApplicationRoleUseCase job2ApplicationRoleUseCase;

    private static final String COLLECTION_NAME = "SinergiaApplicationRoleModel";

    @Autowired
    private SinergiaApplicationRoleToDocumentMapper zoonApplicationRoleToDocumentMapper;

    public SinergiaApplicationRoleService(EventHandler eventOutputPort, MongoDbOutputPort<SinergiaApplicationRoleDocument> mongoDbOutputPort, SinergiaApplicationRoleHierarchyListUseCase zoonApplicationRoleHierarchyListUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.zoonApplicationRoleHierarchyListUseCase = zoonApplicationRoleHierarchyListUseCase;
        this.job2ApplicationRoleUseCase = job2ApplicationRoleUseCase;
    }

    @Override
    public SinergiaApplicationRole create(SinergiaApplicationRole role, String tenantId, String user) {
        validateNewRole(role, tenantId);
        initializeRole(role, tenantId, user);
        inheritFromParentIfNeeded(role, tenantId);
        saveHierarchy(role.getId(), tenantId, user);
        bindJobsToRole(role, tenantId, user);
        SinergiaApplicationRole created = persistRole(role, 0, tenantId, user);
        publishEvent(created, "/createZoonApplicationRole", "SinergiaApplicationRoleCreated", tenantId, user);
        return created;
    }

    @Override
    public SinergiaApplicationRole update(SinergiaApplicationRole role, String tenantId, String user) {
        validateExistingRole(role, tenantId);
        SinergiaApplicationRoleDocument previousDoc = findLatestDoc(role.getId(), tenantId);
        SinergiaApplicationRoleDocument newDoc = prepareVersionedUpdate(role, previousDoc, user);
        updateHierarchyLinks(role.getId(), newDoc.getId(), tenantId, user);
        updateJobLinks(role, newDoc.getId(), tenantId, user);
        mongoDbOutputPort.update(previousDoc, tenantId, COLLECTION_NAME);
        SinergiaApplicationRole saved = persistAndReturn(newDoc, tenantId);
        publishEvent(saved, "/updatedZoonApplicationRole", "SinergiaApplicationRoleUpdated", tenantId, user);
        return saved;
    }

    @Override
    public SinergiaApplicationRole findById(ObjectId zoonApplicationRoleId, String tenantId) {
        if (zoonApplicationRoleId == null) {
            throw new IllegalArgumentException("ZoonApplicationRole ID cannot be null");
        }
        Optional<SinergiaApplicationRoleDocument> document = mongoDbOutputPort.findById(zoonApplicationRoleId, tenantId, COLLECTION_NAME, SinergiaApplicationRoleDocument.class);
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
        SinergiaApplicationRole role = findById(roleId, tenantId);
        removeFromJobs(roleId, tenantId, user);
        mongoDbOutputPort.logicalDelete(roleId, tenantId, COLLECTION_NAME, user);
        publishEvent(role, "/deletedZoonApplicationRole", "SinergiaApplicationRoleDeleted", tenantId, user);
    }

    @Override
    public Optional<SinergiaApplicationRole> findByName(String roleName, String tenantId) {
        if (StringUtils.isBlank(roleName)) {
            throw new IllegalArgumentException("ApplicationRole name cannot be null or empty");
        }
        Optional<SinergiaApplicationRoleDocument> document = mongoDbOutputPort.findDocumentByFieldEqualsTo("roleName", roleName, tenantId, COLLECTION_NAME, SinergiaApplicationRoleDocument.class);
        return document.map(zoonApplicationRoleToDocumentMapper::outputObj2DomainObj);
    }

    private List<SinergiaApplicationRoleDocument> getZoonApplicationRoleDocumentList(String name, String tenantId) {
        return mongoDbOutputPort.findDocumentListByFieldEqualsTo("roleName", name, tenantId, COLLECTION_NAME, SinergiaApplicationRoleDocument.class);
    }

    @Override
    public Optional<SinergiaApplicationRole> findByNameLastVersion(String name, String tenantId) {
        List<SinergiaApplicationRoleDocument> documents = getZoonApplicationRoleDocumentList(name, tenantId);

        return documents.stream().max(Comparator.comparingInt(SinergiaApplicationRoleDocument::getVersion)).map(zoonApplicationRoleToDocumentMapper::outputObj2DomainObj);
    }

    @Override
    public List<SinergiaApplicationRoleResponseDTO> findAll(String tenantId) {

        List<SinergiaApplicationRoleHierarchyList> hierarchyList = zoonApplicationRoleHierarchyListUseCase.findAll(tenantId);

        List<ObjectId> applicationRoleIds = hierarchyList.stream().map(SinergiaApplicationRoleHierarchyList::getApplicationRoleId).distinct().toList();

        List<SinergiaApplicationRoleDocument> documents = mongoDbOutputPort.findByIds(applicationRoleIds, tenantId, COLLECTION_NAME, SinergiaApplicationRoleDocument.class);

        if (documents == null || documents.isEmpty()) {
            return Collections.emptyList();
        }

        return documents.stream().map(zoonApplicationRoleToDocumentMapper::outputObj2DomainObj).map(applicationRole -> {
            SinergiaApplicationRoleResponseDTO dto = new SinergiaApplicationRoleResponseDTO();
            dto.setId(applicationRole.getId().toHexString());
            dto.setRoleName(applicationRole.getRoleName());
            return dto;
        }).toList();
    }

    @Override
    public SearchResults<SinergiaApplicationRole> search(SearchCriteria searchCriteria, String tenantId) {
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

        SearchResults<SinergiaApplicationRoleDocument> searchResults = mongoDbOutputPort.search(searchCriteria, tenantId, COLLECTION_NAME, SinergiaApplicationRoleDocument.class);

        SearchResults<SinergiaApplicationRole> results = new SearchResults<>();
        results.setPageNumber(searchResults.getPageNumber());
        results.setPageSize(searchResults.getPageSize());
        results.setTotalElements(searchResults.getTotalElements());
        results.setTotalPages(searchResults.getTotalPages());
        results.setItems(searchResults.getItems().stream().map(zoonApplicationRoleToDocumentMapper::outputObj2DomainObj).toList());
        return results;
    }

    private void validateNewRole(SinergiaApplicationRole role, String tenantId) {
        if (role == null) throw new IllegalArgumentException("ZoonApplicationRole cannot be null");
        findByNameLastVersion(role.getRoleName(), tenantId).ifPresent(r -> {
            throw new BusinessRuleViolationException("Role with name already exists", BUSINESS_RULE_VIOLATION_APPLICATION_ROLE_NAME_ALREADY_EXISTS_ERROR_CODE);
        });
        if (role.getId() == null) role.setId(new ObjectId());
    }

    private void validateExistingRole(SinergiaApplicationRole role, String tenantId) {
        if (role == null || role.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<SinergiaApplicationRoleDocument> doc = mongoDbOutputPort.findById(role.getId(), tenantId, COLLECTION_NAME, SinergiaApplicationRoleDocument.class);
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


    private void initializeRole(SinergiaApplicationRole role, String tenantId, String user) {
        if (role.getParentId() == null) return;
        SinergiaApplicationRole parent = findById(role.getParentId(), tenantId);
        SinergiaApplicationRoleHierarchyList parentList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(parent.getId(), tenantId);
        zoonApplicationRoleHierarchyListUseCase.addChild(parentList.getId(), role.getId(), tenantId, user);
        zoonApplicationRoleHierarchyListUseCase.findByChildId(parent.getId(), tenantId).forEach(h -> zoonApplicationRoleHierarchyListUseCase.addChild(h.getId(), role.getId(), tenantId, user));
        inheritFromParent(role, parent);
    }

    private void inheritFromParentIfNeeded(SinergiaApplicationRole role, String tenantId) {
        if (role.getParentId() != null) {
            SinergiaApplicationRole parent = findById(role.getParentId(), tenantId);
            role.setSinergiaJobs(parent.getSinergiaJobs());
        }
    }

    void inheritFromParent(SinergiaApplicationRole child, SinergiaApplicationRole parent) {
        child.setSinergiaJobs(parent.getSinergiaJobs());
    }

    private void saveHierarchy(ObjectId id, String tenantId, String user) {
        SinergiaApplicationRoleHierarchyList hierarchy = new SinergiaApplicationRoleHierarchyList();
        hierarchy.setId(new ObjectId());
        hierarchy.setApplicationRoleId(id);
        hierarchy.setChildrenIds(new ArrayList<>());
        zoonApplicationRoleHierarchyListUseCase.save(hierarchy, tenantId, user);
    }

    private SinergiaApplicationRole persistRole(SinergiaApplicationRole role, int version, String tenantId, String user) {
        SinergiaApplicationRoleDocument doc = zoonApplicationRoleToDocumentMapper.domainObj2OutputObject(role);
        doc.setVersion(version);
        doc.setCreationUser(user);
        doc.setCreationDate(Date.from(Instant.now()));
        doc.setModificationUser(user);
        doc.setModificationDate(Date.from(Instant.now()));
        doc.setLatestVersion(true);
        SinergiaApplicationRoleDocument saved = mongoDbOutputPort.save(doc, tenantId, COLLECTION_NAME);
        return findById(saved.getId(), tenantId);
    }

    private SinergiaApplicationRoleDocument prepareVersionedUpdate(SinergiaApplicationRole role, SinergiaApplicationRoleDocument previous, String user) {
        previous.setLatestVersion(false);
        previous.setModificationUser(user);
        previous.setModificationDate(Date.from(Instant.now()));
        SinergiaApplicationRoleDocument newDoc = zoonApplicationRoleToDocumentMapper.domainObj2OutputObject(role);
        newDoc.setId(new ObjectId());
        newDoc.setVersion(previous.getVersion() + 1);
        newDoc.setCreationUser(user);
        newDoc.setCreationDate(Date.from(Instant.now()));
        newDoc.setModificationUser(user);
        newDoc.setModificationDate(Date.from(Instant.now()));
        newDoc.setLatestVersion(true);
        return newDoc;
    }

    private void bindJobsToRole(SinergiaApplicationRole role, String tenantId, String user) {
        if (role.getSinergiaJobs() == null) return;
        for (SinergiaJob job : role.getSinergiaJobs()) {
            ObjectId relationId = job2ApplicationRoleUseCase.findByJobIdAndEntityId(job.getId(), job.getEntityId(), tenantId).getId();
            job2ApplicationRoleUseCase.addApplicationRoleToJob(relationId, role.getId(), tenantId, user);
        }
    }

    private SinergiaApplicationRoleDocument findLatestDoc(ObjectId roleId, String tenantId) {
        return mongoDbOutputPort.findById(roleId, tenantId, COLLECTION_NAME, SinergiaApplicationRoleDocument.class).orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonApplicationRole not found with id: " + roleId, RESOURCE_ZOON_APPLICATION_ROLE_NOT_FOUND_ERROR_CODE));
    }

    private void updateHierarchyLinks(ObjectId oldId, ObjectId newId, String tenantId, String user) {
        for (SinergiaApplicationRoleHierarchyList h : zoonApplicationRoleHierarchyListUseCase.findByChildId(oldId, tenantId)) {
            zoonApplicationRoleHierarchyListUseCase.removeChild(h.getId(), oldId, tenantId, user);
            zoonApplicationRoleHierarchyListUseCase.addChild(h.getId(), newId, tenantId, user);
        }
        SinergiaApplicationRoleHierarchyList current = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(oldId, tenantId);
        zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(current.getId(), newId, tenantId, user);
    }

    private void updateJobLinks(SinergiaApplicationRole role, ObjectId newId, String tenantId, String user) {
        List<Job2ApplicationRole> existingLinks = job2ApplicationRoleUseCase.findByChildId(role.getId(), tenantId);

        if (role.getSinergiaJobs() != null) {
            for (SinergiaJob job : role.getSinergiaJobs()) {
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

    private SinergiaApplicationRole persistAndReturn(SinergiaApplicationRoleDocument document, String tenantId) {
        SinergiaApplicationRoleDocument saved = mongoDbOutputPort.save(document, tenantId, COLLECTION_NAME);
        if (saved == null || saved.getId() == null) {
            throw new TechnicalException("Failed to save ZoonApplicationRole", TECHNICAL_ERROR_FAILED_CREATING_APPLICATION_ROLE_ERROR_CODE, new Exception("InsertOneResult was null"));
        }
        return findById(saved.getId(), tenantId);
    }


    private void publishEvent(SinergiaApplicationRole role, String path, String name, String tenantId, String user) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaApplicationRoleEvent(this, role, path, name, tenantId, user));
    }

}
