package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaPermissionEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

@lombok.extern.slf4j.Slf4j
public class SinergiaPermissionService implements SinergiaPermissionUseCase {

    private final EventHandler eventOutputPort;
    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    private final Component2PermissionUseCase component2PermissionUseCase;
    private final Permission2EntityUseCase permission2EntityUseCase;
    private final Permission2JobUseCase permission2JobUseCase;
    private final Job2EntityUseCase job2EntityUseCase;

    public SinergiaPermissionService(EventHandler eventOutputPort, SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Component2PermissionUseCase component2PermissionUseCase, Permission2EntityUseCase permission2EntityUseCase, Permission2JobUseCase permission2JobUseCase, Job2EntityUseCase job2EntityUseCase) {
        this.eventOutputPort = eventOutputPort;
        this.sinergiaEntityUseCase = sinergiaEntityUseCase;
        this.sinergiaEntityHierarchyListUseCase = sinergiaEntityHierarchyListUseCase;
        this.component2PermissionUseCase = component2PermissionUseCase;
        this.permission2EntityUseCase = permission2EntityUseCase;
        this.permission2JobUseCase = permission2JobUseCase;
        this.job2EntityUseCase = job2EntityUseCase;
    }


    @Override
    public SinergiaPermission save(SinergiaPermission zoonPermission, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        if (zoonPermission == null || sinergiaEntityId == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (zoonPermission.getId() == null || zoonPermission.getId().toHexString().isEmpty()) {
            zoonPermission.setId(new ObjectId());
        }

        Date createdAt = new Date();
        zoonPermission.setCreationUser(currentUser);
        zoonPermission.setCreationDate(createdAt);
        zoonPermission.setModificationUser(currentUser);
        zoonPermission.setModificationDate(createdAt);

        checkPropertiesValidity(zoonPermission);

        List<ObjectId> affectedEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);

        createNewPermission2EntityRelation(zoonPermission, tenantId, currentUser);

        for (ObjectId oldEntityId : affectedEntityIds) {
            SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(oldEntityId, tenantId);

            if (oldSinergiaEntity.getPermissions().stream().anyMatch(perm -> perm.getName().equals(zoonPermission.getName()))) {
                throw new BusinessRuleViolationException("SinergiaEntity already has a permission with name " + zoonPermission.getName(), BUSINESS_RULE_VIOLATION_PERMISSION_ALREADY_EXSISTS_ERROR_CODE);
            }

            oldSinergiaEntity.getPermissions().add(zoonPermission);
            SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(oldSinergiaEntity, tenantId, currentUser);
            if (updatedSinergiaEntity == null) {
                throw new BusinessRuleViolationException("Failed to update SinergiaEntity with ID " + sinergiaEntityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
            }
        }

        SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (oldSinergiaEntity.getPermissions().stream().anyMatch(perm -> perm.getName().equals(zoonPermission.getName()))) {
            throw new BusinessRuleViolationException("SinergiaEntity already has a permission with name " + zoonPermission.getName(), BUSINESS_RULE_VIOLATION_PERMISSION_ALREADY_EXSISTS_ERROR_CODE);
        }
        oldSinergiaEntity.getPermissions().add(zoonPermission);

        assignPermissionToProperties(zoonPermission, tenantId, currentUser);

        SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(oldSinergiaEntity, tenantId, currentUser);
        if (updatedSinergiaEntity == null) {
            throw new BusinessRuleViolationException("Failed to update SinergiaEntity with ID " + sinergiaEntityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
        }

        // After updates, hierarchy may have produced new entity IDs for parent and children.
        // Ensure Permission2Entity relation includes ALL affected, using the UPDATED IDs.
        ObjectId newSinergiaEntityId = updatedSinergiaEntity.getId();
        List<ObjectId> updatedAffectedIds = new ArrayList<>();
        updatedAffectedIds.add(newSinergiaEntityId);
        updatedAffectedIds.addAll(findAllChildSinergiaEntityIds(newSinergiaEntityId, tenantId));
        Permission2Entity p2e = permission2EntityUseCase.findByPermissionId(zoonPermission.getId(), tenantId);
        if (p2e != null) {
            for (ObjectId id : updatedAffectedIds) {
                if (p2e.getChildrenIds() == null || !p2e.getChildrenIds().contains(id)) {
                    permission2EntityUseCase.addEntityToPermission(p2e.getId(), id, tenantId, currentUser);
                }
            }
        }

        Permission2Job permission2Job = new Permission2Job(new ObjectId(), zoonPermission.getId(), new ArrayList<>());
        permission2JobUseCase.create(permission2Job, tenantId, currentUser);

        SinergiaPermission newZoonPermission = findById(zoonPermission.getId(), newSinergiaEntityId, tenantId);
        newZoonPermission.setEntityId(newSinergiaEntityId);
        publishCreateEvent(newZoonPermission, tenantId, currentUser);

        return newZoonPermission;
    }

    @Override
    public SinergiaPermission update(SinergiaPermission zoonPermission, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        if (zoonPermission == null || sinergiaEntityId == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (zoonPermission.getId() == null || zoonPermission.getId().toHexString().isEmpty()) {
            zoonPermission.setId(new ObjectId());
        }

        Permission2Entity existingRelation = permission2EntityUseCase.findByPermissionId(zoonPermission.getId(), tenantId);
        if (existingRelation == null) {
            throw new BusinessRuleViolationException("Permission with ID " + zoonPermission.getId() + " does not exist", RESOURCE_PROCESS_NOT_FOUND_ERROR_CODE);
        }

        ObjectId oldPermissionId = zoonPermission.getId();
        zoonPermission.setId(new ObjectId());

        SinergiaPermission oldZoonPermission = findById(oldPermissionId, sinergiaEntityId, tenantId);

        zoonPermission.setCreationUser(oldZoonPermission.getCreationUser());
        zoonPermission.setCreationDate(oldZoonPermission.getCreationDate());
        zoonPermission.setModificationUser(currentUser);
        zoonPermission.setModificationDate(new Date());

        checkComponentChanges(oldZoonPermission, zoonPermission, tenantId, currentUser);

        List<ObjectId> affectedSinergiaEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);
        affectedSinergiaEntityIds.add(sinergiaEntityId);

        ObjectId newEntityId = null;
        HashMap<ObjectId, ObjectId> updatedIds = new HashMap<>();

        createNewPermission2EntityRelation(zoonPermission, tenantId, currentUser);
        createNewPermission2JobRelation(zoonPermission, tenantId, currentUser);

        for (ObjectId childId : affectedSinergiaEntityIds) {
            SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(childId, tenantId);
            oldSinergiaEntity.getPermissions().removeIf(perm -> perm.getId().equals(oldPermissionId));
            oldSinergiaEntity.getPermissions().add(zoonPermission);

            if (oldSinergiaEntity.getJobs() != null) {
                // Use Optional: the old permission might have no Permission2Job document
                // (e.g. created before job-relation tracking, or without associated jobs).
                Optional<Permission2Job> optOldPermission2Job = permission2JobUseCase.findByPermissionIdOptional(oldPermissionId, tenantId);
                Permission2Job newPermission2Job = permission2JobUseCase.findByPermissionId(zoonPermission.getId(), tenantId);
                oldSinergiaEntity.getJobs().forEach(job -> {
                    if (job.getPermissions() != null && job.getPermissions().stream().anyMatch(permission -> permission.getId().equals(oldPermissionId))) {
                        job.getPermissions().removeIf(permission -> permission.getId().equals(oldPermissionId));
                        job.getPermissions().add(zoonPermission);
                        ObjectId oldJobId = job.getId();
                        if (!updatedIds.containsKey(job.getId())) {
                            job.setId(new ObjectId());
                            updatedIds.put(oldJobId, job.getId());
                            ObjectId oldJob2EntityId = job2EntityUseCase.findByJobId(oldJobId, tenantId).getId();
                            ObjectId newJob2EntityId = job2EntityUseCase.save(new Job2Entity(new ObjectId(), job.getId(), new ArrayList<>()), tenantId, currentUser).getId();
                            job2EntityUseCase.removeEntityFromJob(oldJob2EntityId, childId, tenantId, currentUser);
                            job2EntityUseCase.addEntityToJob(newJob2EntityId, childId, tenantId, currentUser);
                        } else {
                            job.setId(updatedIds.get(job.getId()));
                            ObjectId oldJob2EntityId = job2EntityUseCase.findByJobId(oldJobId, tenantId).getId();
                            ObjectId newJob2EntityId = job2EntityUseCase.findByJobId(job.getId(), tenantId).getId();
                            job2EntityUseCase.removeEntityFromJob(oldJob2EntityId, childId, tenantId, currentUser);
                            job2EntityUseCase.addEntityToJob(newJob2EntityId, childId, tenantId, currentUser);
                        }
                        // Only touch old Permission2Job relation if the document actually exists
                        optOldPermission2Job.ifPresent(p2j -> {
                            if (p2j.getChildrenIds().contains(oldJobId)) {
                                permission2JobUseCase.removeChildFromPermission(p2j.getId(), oldJobId, tenantId, currentUser);
                            }
                        });
                        if (!newPermission2Job.getChildrenIds().contains(job.getId())) {
                            permission2JobUseCase.addChildToPermission(newPermission2Job.getId(), job.getId(), tenantId, currentUser);
                        }
                    }
                });
            }

            if (oldSinergiaEntity.getId().equals(childId)) {
                newEntityId = sinergiaEntityUseCase.update(oldSinergiaEntity, tenantId, currentUser).getId();
            } else {
                sinergiaEntityUseCase.update(oldSinergiaEntity, tenantId, currentUser);
            }
            if (existingRelation.getChildrenIds().contains(zoonPermission.getId())) {
                permission2EntityUseCase.removeEntityFromPermission(existingRelation.getId(), childId, tenantId, currentUser);
            }
        }

        List<Component2Permission> byChildId = component2PermissionUseCase.findByChildId(oldPermissionId, tenantId);
        byChildId.forEach(property2Permission -> {
            component2PermissionUseCase.removePermissionFromComponent(property2Permission.getId(), oldPermissionId, tenantId, currentUser);
            component2PermissionUseCase.addPermissionToComponent(property2Permission.getId(), zoonPermission.getId(), tenantId, currentUser);
        });

        SinergiaPermission updatedZoonPermission = findById(zoonPermission.getId(), newEntityId, tenantId);
        updatedZoonPermission.setEntityId(newEntityId);
        publishUpdateEvent(updatedZoonPermission, tenantId, currentUser);

        return updatedZoonPermission;
    }

    @Override
    public SinergiaPermission findById(ObjectId zoonPermissionId, ObjectId sinergiaEntityId, String tenantId) {
        if (zoonPermissionId == null || sinergiaEntityId == null || tenantId == null || tenantId.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        Permission2Entity existingRelation = permission2EntityUseCase.findByPermissionId(zoonPermissionId, tenantId);
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        List<ObjectId> entityIds = existingRelation.getChildrenIds();
        if (entityIds == null || entityIds.isEmpty() || !entityIds.contains(sinergiaEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonPermission with ID " + zoonPermissionId + " not found for SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_PERMISSION_NOT_FOUND_ERROR_CODE);
        }

        return sinergiaEntity.getPermissions().stream().filter(permission -> permission.getId().equals(zoonPermissionId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonPermission with ID " + zoonPermissionId + " not found for SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_PERMISSION_NOT_FOUND_ERROR_CODE));

    }

    @Override
    public Optional<SinergiaPermission> findInCurrentEntityVersion(ObjectId zoonPermissionId, String tenantId) {
        if (zoonPermissionId == null || tenantId == null || tenantId.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        Permission2Entity relation = permission2EntityUseCase.findByPermissionId(zoonPermissionId, tenantId);
        List<ObjectId> linkedEntityIds = relation == null ? null : relation.getChildrenIds();
        if (linkedEntityIds == null || linkedEntityIds.isEmpty()) {
            return Optional.empty();
        }
        for (ObjectId linkedEntityId : linkedEntityIds) {
            SinergiaEntity current = resolveCurrentEntityVersion(linkedEntityId, tenantId);
            if (current == null || current.getPermissions() == null) {
                continue;
            }
            Optional<SinergiaPermission> permission = current.getPermissions().stream()
                    .filter(p -> p != null && zoonPermissionId.equals(p.getId()))
                    .findFirst();
            if (permission.isPresent()) {
                if (!linkedEntityId.equals(current.getId())) {
                    log.warn("Permesso {}: la relazione Permission2Entity punta alla versione chiusa {} di '{}'; uso la versione corrente {}",
                            zoonPermissionId, linkedEntityId, current.getEntityName(), current.getId());
                }
                return permission;
            }
        }
        log.warn("Permesso {} non presente nella versione corrente di nessuna delle entità collegate {}: permesso superato, nessun aggiornamento",
                zoonPermissionId, linkedEntityIds);
        return Optional.empty();
    }

    /**
     * Versione corrente dell'entità: quella indicata se è ancora attiva, altrimenti l'ultima versione
     * con lo stesso nome. Null se l'entità non esiste più in nessuna versione.
     */
    private SinergiaEntity resolveCurrentEntityVersion(ObjectId entityId, String tenantId) {
        try {
            return sinergiaEntityUseCase.findById(entityId, tenantId);
        } catch (ResourceNotFoundBusinessException closedOrMissing) {
            // Versione chiusa (o assente): si risolve per nome qui sotto.
        }
        try {
            String entityName = sinergiaEntityUseCase.findByIdNotDeleted(entityId, tenantId).getEntityName();
            return sinergiaEntityUseCase.findByNameLastVersionAnyStatus(entityName, tenantId);
        } catch (ResourceNotFoundBusinessException missing) {
            log.warn("Entità {} collegata a un permesso non trovata in nessuna versione: collegamento ignorato", entityId);
            return null;
        }
    }

    @Override
    public void deleteById(ObjectId zoonPermissionId, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        if (zoonPermissionId == null || sinergiaEntityId == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        Permission2Entity existingRelation = permission2EntityUseCase.findByPermissionId(zoonPermissionId, tenantId);
        // Do NOT fail hard if relation is missing; proceed with best-effort cleanup to avoid blocking deletions

        List<ObjectId> affectedEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);
        affectedEntityIds.add(sinergiaEntityId);

        List<ObjectId> existingRelationChildrenIds = existingRelation != null ? existingRelation.getChildrenIds() : Collections.emptyList();

        List<ObjectId> diffIds = new ArrayList<>(existingRelationChildrenIds);
        diffIds.removeAll(affectedEntityIds);

        Set<ObjectId> uniquePropertyIds = diffIds.stream()
                .map(id -> sinergiaEntityUseCase.findById(id, tenantId))
                .filter(Objects::nonNull)
                .flatMap(sinergiaEntity -> sinergiaEntity.getProperties().stream())
                .map(SinergiaProperty::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        SinergiaPermission zoonPermission;
        try {
            zoonPermission = findById(zoonPermissionId, sinergiaEntityId, tenantId);
        } catch (RuntimeException ex) { // fallback if relation lookup fails inside findById
            SinergiaEntity entity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
            zoonPermission = entity != null ? entity.getPermissions().stream()
                    .filter(perm -> perm.getId().equals(zoonPermissionId))
                    .findFirst()
                    .orElse(null) : null;
        }

        List<Component2Permission> byChildId = component2PermissionUseCase.findByChildId(zoonPermissionId, tenantId);
        byChildId.forEach(property2Permission -> {
            if (!uniquePropertyIds.contains(property2Permission.getComponentId())) {
                component2PermissionUseCase.removePermissionFromComponent(property2Permission.getId(), zoonPermissionId, tenantId, currentUser);
            }
        });

        HashMap<ObjectId, ObjectId> updatedIds = new HashMap<>();

        for (ObjectId childId : new ArrayList<>(affectedEntityIds)) {
            SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(childId, tenantId);
            if (oldSinergiaEntity == null) {
                continue;
            }
            oldSinergiaEntity.getPermissions().removeIf(perm -> perm.getId().equals(zoonPermissionId));

            if (oldSinergiaEntity.getJobs() != null) {
                Permission2Job permission2Job = permission2JobUseCase.findByPermissionId(zoonPermissionId, tenantId);
                oldSinergiaEntity.getJobs().forEach(job -> {
                    if (job.getPermissions() != null && job.getPermissions().stream().anyMatch(permission -> permission.getId().equals(zoonPermissionId))) {
                        job.getPermissions().removeIf(permission -> permission.getId().equals(zoonPermissionId));
                        ObjectId oldJobId = job.getId();
                        if (!updatedIds.containsKey(job.getId())) {
                            job.setId(new ObjectId());
                            updatedIds.put(oldJobId, job.getId());
                            ObjectId oldJob2EntityId = job2EntityUseCase.findByJobId(oldJobId, tenantId).getId();
                            ObjectId newJob2EntityId = job2EntityUseCase.save(new Job2Entity(new ObjectId(), job.getId(), new ArrayList<>()), tenantId, currentUser).getId();
                            job2EntityUseCase.removeEntityFromJob(oldJob2EntityId, childId, tenantId, currentUser);
                            job2EntityUseCase.addEntityToJob(newJob2EntityId, childId, tenantId, currentUser);
                        } else {
                            job.setId(updatedIds.get(job.getId()));
                            ObjectId oldJob2EntityId = job2EntityUseCase.findByJobId(oldJobId, tenantId).getId();
                            ObjectId newJob2EntityId = job2EntityUseCase.findByJobId(job.getId(), tenantId).getId();
                            job2EntityUseCase.removeEntityFromJob(oldJob2EntityId, childId, tenantId, currentUser);
                            job2EntityUseCase.addEntityToJob(newJob2EntityId, childId, tenantId, currentUser);
                        }
                        if (permission2Job != null && permission2Job.getChildrenIds().contains(oldJobId)) {
                            permission2JobUseCase.removeChildFromPermission(permission2Job.getId(), oldJobId, tenantId, currentUser);
                        }
                        if (permission2Job != null && !permission2Job.getChildrenIds().contains(job.getId())) {
                            permission2JobUseCase.addChildToPermission(permission2Job.getId(), job.getId(), tenantId, currentUser);
                        }
                    }
                });
            }

            sinergiaEntityUseCase.update(oldSinergiaEntity, tenantId, currentUser);

            if (existingRelation != null && existingRelation.getChildrenIds().contains(childId)) {
                permission2EntityUseCase.removeEntityFromPermission(existingRelation.getId(), childId, tenantId, currentUser);
            }
        }

        Permission2Entity newPermission2Entity = permission2EntityUseCase.findByPermissionId(zoonPermissionId, tenantId);
        if (newPermission2Entity != null && newPermission2Entity.getChildrenIds().isEmpty()) {
            permission2EntityUseCase.deleteById(newPermission2Entity.getId(), tenantId, currentUser);
        }

        if (zoonPermission != null) {
            publishDeletionEvent(zoonPermission, tenantId, currentUser);
        }

    }

    @Override
    public Optional<SinergiaPermission> findByName(String name, ObjectId sinergiaEntityId, String tenantId) {
        if (isNullOrEmpty(name)) {
            throw new IllegalArgumentException(ZOON_PERMISSION_NAME_NULL_ERROR_CODE);
        }
        if (sinergiaEntityId == null || tenantId == null || tenantId.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        return sinergiaEntity.getPermissions().stream()
                .filter(permission -> permission.getName().equals(name))
                .findFirst()
                .map(zoonPermission -> {
                    zoonPermission.setEntityId(sinergiaEntityId);
                    return zoonPermission;
                });
    }


    private List<ObjectId> findAllChildSinergiaEntityIds(ObjectId sinergiaEntityId, String tenantId) {
        var hierarchy = sinergiaEntityHierarchyListUseCase.findByEntityId(sinergiaEntityId, tenantId);
        if (hierarchy == null || hierarchy.getChildrenIds() == null) {
            return new ArrayList<>();
        }
        return hierarchy.getChildrenIds();
    }

    private void publishCreateEvent(SinergiaPermission createdZoonPermission, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPermissionEvent(this, createdZoonPermission, "/createZoonPermission", "SinergiaPermissionCreated", tenantId, currentUser));
    }

    private void publishUpdateEvent(SinergiaPermission updatedZoonPermission, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPermissionEvent(this, updatedZoonPermission, "/updateZoonPermission", "SinergiaPermissionUpdated", tenantId, currentUser));
    }

    private void publishDeletionEvent(SinergiaPermission zoonPermission, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPermissionEvent(this, zoonPermission, "/deleteZoonPermission", "SinergiaPermissionDeleted", tenantId, currentUser));
    }

    private boolean isNullOrEmpty(String value) {
        return value == null || value.isEmpty();
    }

    private void checkPropertiesValidity(SinergiaPermission zoonPermission) {
        validateProperties(zoonPermission.getReadableComponent(), "Readable");
        validateProperties(zoonPermission.getWritableComponent(), "Writable");
        validateProperties(zoonPermission.getAddableComponent(), "Addable");
        validateProperties(zoonPermission.getRemovableComponent(), "Removable");
    }

    private void validateProperties(List<Component> properties, String propertyType) {
        if (properties == null) return;

        properties.forEach(property -> {
            if (isInvalidProperty(property)) {
                throw new BusinessRuleViolationException(propertyType + " property ID and Entity ID cannot be null or empty", OBJECT_ID_NULL_ERROR_CODE);
            }
        });
    }

    private boolean isInvalidProperty(Component property) {
        return property.getId() == null || property.getId().toHexString().isEmpty() || property.getEntityId() == null || property.getEntityId().toHexString().isEmpty();
    }

    private void assignPermissionToProperties(SinergiaPermission zoonPermission, String tenantId, String currentUser) {
        Set<ObjectId> processedPropertyIds = new HashSet<>();

        Stream.of(zoonPermission.getReadableComponent(), zoonPermission.getWritableComponent(), zoonPermission.getAddableComponent(), zoonPermission.getRemovableComponent()).filter(Objects::nonNull).flatMap(List::stream).filter(property -> !it.csa.sinergia.engine.domain.utils.SystemProperties.isSystemId(property.getId())).filter(property -> processedPropertyIds.add(property.getId())) // aggiunge solo se non già presente
                .forEach(property -> {
                    ObjectId property2permissionId = component2PermissionUseCase.findByComponentId(property.getId(), tenantId).getId();

                    component2PermissionUseCase.addPermissionToComponent(property2permissionId, zoonPermission.getId(), tenantId, currentUser);
                });
    }

    private void createNewPermission2EntityRelation(SinergiaPermission zoonPermission, String tenantId, String currentUser) {
        Permission2Entity newRelation = new Permission2Entity(new ObjectId(), zoonPermission.getId(), new ArrayList<>());
        permission2EntityUseCase.save(newRelation, tenantId, currentUser);
    }

    private void createNewPermission2JobRelation(SinergiaPermission zoonPermission, String tenantId, String currentUser) {
        Permission2Job newRelation = new Permission2Job(new ObjectId(), zoonPermission.getId(), new ArrayList<>());
        permission2JobUseCase.create(newRelation, tenantId, currentUser);
    }

    public void checkComponentChanges(SinergiaPermission oldZoonPermission, SinergiaPermission newZoonPermission, String tenantId, String currentUser) {
        Map<String, List<Component>> oldMap = getComponentsMap(oldZoonPermission);
        Map<String, List<Component>> newMap = getComponentsMap(newZoonPermission);
        List<String> categories = List.of("readable", "writable", "addable", "removable");

        for (String category : categories) {
            Set<ObjectId> oldIds = toIdSet(oldMap.get(category));
            Set<ObjectId> newIds = toIdSet(newMap.get(category));

            handleAddedComponents(category, oldMap, newZoonPermission.getId(), oldIds, newIds, tenantId, currentUser);
            handleRemovedComponents(category, newMap, oldZoonPermission.getId(), oldIds, newIds, tenantId, currentUser);
        }
    }

    private void handleAddedComponents(String category, Map<String, List<Component>> referenceMap,
                                       ObjectId permissionId, Set<ObjectId> oldIds, Set<ObjectId> newIds,
                                       String tenantId, String currentUser) {
        Set<ObjectId> added = new HashSet<>(newIds);
        added.removeAll(oldIds);

        for (ObjectId addedId : added) {
            if (it.csa.sinergia.engine.domain.utils.SystemProperties.isSystemId(addedId)) continue;
            if (notInAnyOtherList(addedId, referenceMap, category)) {
                Component2Permission p2p = component2PermissionUseCase.findByComponentId(addedId, tenantId);
                if (!p2p.getChildrenIds().contains(permissionId)) {
                    component2PermissionUseCase.addPermissionToComponent(p2p.getId(), permissionId, tenantId, currentUser);
                }
            }
        }
    }

    private void handleRemovedComponents(String category, Map<String, List<Component>> referenceMap,
                                         ObjectId permissionId, Set<ObjectId> oldIds, Set<ObjectId> newIds,
                                         String tenantId, String currentUser) {
        Set<ObjectId> removed = new HashSet<>(oldIds);
        removed.removeAll(newIds);

        for (ObjectId removedId : removed) {
            if (it.csa.sinergia.engine.domain.utils.SystemProperties.isSystemId(removedId)) continue;
            if (notInAnyOtherList(removedId, referenceMap, category)) {
                Component2Permission p2p = component2PermissionUseCase.findByComponentId(removedId, tenantId);
                if (p2p.getChildrenIds().contains(permissionId)) {
                    component2PermissionUseCase.removePermissionFromComponent(p2p.getId(), permissionId, tenantId, currentUser);
                }
            }
        }
    }


    private Map<String, List<Component>> getComponentsMap(SinergiaPermission permission) {
        Map<String, List<Component>> map = new HashMap<>();
        map.put("readable", Optional.ofNullable(permission.getReadableComponent()).orElse(List.of()));
        map.put("writable", Optional.ofNullable(permission.getWritableComponent()).orElse(List.of()));
        map.put("addable", Optional.ofNullable(permission.getAddableComponent()).orElse(List.of()));
        map.put("removable", Optional.ofNullable(permission.getRemovableComponent()).orElse(List.of()));
        return map;
    }

    private Set<ObjectId> toIdSet(List<Component> properties) {
        return properties.stream().map(Component::getId).collect(Collectors.toSet());
    }

    private boolean notInAnyOtherList(ObjectId id, Map<String, List<Component>> map, String excludeKey) {
        return map.entrySet().stream().filter(e -> !e.getKey().equals(excludeKey)).flatMap(e -> e.getValue().stream()).map(Component::getId).noneMatch(id::equals);
    }
}
