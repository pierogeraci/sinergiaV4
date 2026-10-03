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

public class SinergiaPermissionService implements SinergiaPermissionUseCase {

    private final EventHandler eventOutputPort;
    private final SinergiaEntityUseCase zoonEntityUseCase;
    private final SinergiaEntityHierarchyListUseCase zoonEntityHierarchyListUseCase;
    private final Component2PermissionUseCase component2PermissionUseCase;
    private final Permission2EntityUseCase permission2EntityUseCase;
    private final Permission2JobUseCase permission2JobUseCase;
    private final Job2EntityUseCase job2EntityUseCase;

    public SinergiaPermissionService(EventHandler eventOutputPort, SinergiaEntityUseCase zoonEntityUseCase, SinergiaEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, Component2PermissionUseCase component2PermissionUseCase, Permission2EntityUseCase permission2EntityUseCase, Permission2JobUseCase permission2JobUseCase, Job2EntityUseCase job2EntityUseCase) {
        this.eventOutputPort = eventOutputPort;
        this.zoonEntityUseCase = zoonEntityUseCase;
        this.zoonEntityHierarchyListUseCase = zoonEntityHierarchyListUseCase;
        this.component2PermissionUseCase = component2PermissionUseCase;
        this.permission2EntityUseCase = permission2EntityUseCase;
        this.permission2JobUseCase = permission2JobUseCase;
        this.job2EntityUseCase = job2EntityUseCase;
    }


    @Override
    public SinergiaPermission save(SinergiaPermission zoonPermission, ObjectId zoonEntityId, String tenantId, String currentUser) {
        if (zoonPermission == null || zoonEntityId == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (zoonPermission.getId() == null || zoonPermission.getId().toHexString().isEmpty()) {
            zoonPermission.setId(new ObjectId());
        }

        checkPropertiesValidity(zoonPermission);

        List<ObjectId> affectedEntityIds = findAllChildZoonEntityIds(zoonEntityId, tenantId);

        createNewPermission2EntityRelation(zoonPermission, tenantId, currentUser);

        for (ObjectId oldEntityId : affectedEntityIds) {
            SinergiaEntity oldZoonEntity = zoonEntityUseCase.findById(oldEntityId, tenantId);

            if (oldZoonEntity.getPermissions().stream().anyMatch(perm -> perm.getName().equals(zoonPermission.getName()))) {
                throw new BusinessRuleViolationException("ZoonEntity already has a permission with name " + zoonPermission.getName(), BUSINESS_RULE_VIOLATION_PERMISSION_ALREADY_EXSISTS_ERROR_CODE);
            }

            oldZoonEntity.getPermissions().add(zoonPermission);
            SinergiaEntity updatedZoonEntity = zoonEntityUseCase.update(oldZoonEntity, tenantId, currentUser);
            if (updatedZoonEntity == null) {
                throw new BusinessRuleViolationException("Failed to update ZoonEntity with ID " + zoonEntityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
            }
        }

        SinergiaEntity oldZoonEntity = zoonEntityUseCase.findById(zoonEntityId, tenantId);
        if (oldZoonEntity.getPermissions().stream().anyMatch(perm -> perm.getName().equals(zoonPermission.getName()))) {
            throw new BusinessRuleViolationException("ZoonEntity already has a permission with name " + zoonPermission.getName(), BUSINESS_RULE_VIOLATION_PERMISSION_ALREADY_EXSISTS_ERROR_CODE);
        }
        oldZoonEntity.getPermissions().add(zoonPermission);

        assignPermissionToProperties(zoonPermission, tenantId, currentUser);

        SinergiaEntity updatedZoonEntity = zoonEntityUseCase.update(oldZoonEntity, tenantId, currentUser);
        if (updatedZoonEntity == null) {
            throw new BusinessRuleViolationException("Failed to update ZoonEntity with ID " + zoonEntityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
        }

        // After updates, hierarchy may have produced new entity IDs for parent and children.
        // Ensure Permission2Entity relation includes ALL affected, using the UPDATED IDs.
        ObjectId newZoonEntityId = updatedZoonEntity.getId();
        List<ObjectId> updatedAffectedIds = new ArrayList<>();
        updatedAffectedIds.add(newZoonEntityId);
        updatedAffectedIds.addAll(findAllChildZoonEntityIds(newZoonEntityId, tenantId));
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

        SinergiaPermission newZoonPermission = findById(zoonPermission.getId(), newZoonEntityId, tenantId);
        newZoonPermission.setEntityId(newZoonEntityId);
        publishCreateEvent(newZoonPermission, tenantId, currentUser);

        return newZoonPermission;
    }

    @Override
    public SinergiaPermission update(SinergiaPermission zoonPermission, ObjectId zoonEntityId, String tenantId, String currentUser) {
        if (zoonPermission == null || zoonEntityId == null) {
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

        SinergiaPermission oldZoonPermission = findById(oldPermissionId, zoonEntityId, tenantId);

        checkComponentChanges(oldZoonPermission, zoonPermission, tenantId, currentUser);

        List<ObjectId> affectedZoonEntityIds = findAllChildZoonEntityIds(zoonEntityId, tenantId);
        affectedZoonEntityIds.add(zoonEntityId);

        ObjectId newEntityId = null;
        HashMap<ObjectId, ObjectId> updatedIds = new HashMap<>();

        createNewPermission2EntityRelation(zoonPermission, tenantId, currentUser);
        createNewPermission2JobRelation(zoonPermission, tenantId, currentUser);

        for (ObjectId childId : affectedZoonEntityIds) {
            SinergiaEntity oldZoonEntity = zoonEntityUseCase.findById(childId, tenantId);
            oldZoonEntity.getPermissions().removeIf(perm -> perm.getId().equals(oldPermissionId));
            oldZoonEntity.getPermissions().add(zoonPermission);

            if (oldZoonEntity.getJobs() != null) {
                // Use Optional: the old permission might have no Permission2Job document
                // (e.g. created before job-relation tracking, or without associated jobs).
                Optional<Permission2Job> optOldPermission2Job = permission2JobUseCase.findByPermissionIdOptional(oldPermissionId, tenantId);
                Permission2Job newPermission2Job = permission2JobUseCase.findByPermissionId(zoonPermission.getId(), tenantId);
                oldZoonEntity.getJobs().forEach(job -> {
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

            if (oldZoonEntity.getId().equals(childId)) {
                newEntityId = zoonEntityUseCase.update(oldZoonEntity, tenantId, currentUser).getId();
            } else {
                zoonEntityUseCase.update(oldZoonEntity, tenantId, currentUser);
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
    public SinergiaPermission findById(ObjectId zoonPermissionId, ObjectId zoonEntityId, String tenantId) {
        if (zoonPermissionId == null || zoonEntityId == null || tenantId == null || tenantId.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        Permission2Entity existingRelation = permission2EntityUseCase.findByPermissionId(zoonPermissionId, tenantId);
        SinergiaEntity zoonEntity = zoonEntityUseCase.findById(zoonEntityId, tenantId);
        if (zoonEntity == null) {
            throw new ResourceNotFoundBusinessException("ZoonEntity with ID " + zoonEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        List<ObjectId> entityIds = existingRelation.getChildrenIds();
        if (entityIds == null || entityIds.isEmpty() || !entityIds.contains(zoonEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonPermission with ID " + zoonPermissionId + " not found for ZoonEntity with ID " + zoonEntityId, RESOURCE_ZOON_PERMISSION_NOT_FOUND_ERROR_CODE);
        }

        return zoonEntity.getPermissions().stream().filter(permission -> permission.getId().equals(zoonPermissionId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonPermission with ID " + zoonPermissionId + " not found for ZoonEntity with ID " + zoonEntityId, RESOURCE_ZOON_PERMISSION_NOT_FOUND_ERROR_CODE));

    }

    @Override
    public void deleteById(ObjectId zoonPermissionId, ObjectId zoonEntityId, String tenantId, String currentUser) {
        if (zoonPermissionId == null || zoonEntityId == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        Permission2Entity existingRelation = permission2EntityUseCase.findByPermissionId(zoonPermissionId, tenantId);
        // Do NOT fail hard if relation is missing; proceed with best-effort cleanup to avoid blocking deletions

        List<ObjectId> affectedEntityIds = findAllChildZoonEntityIds(zoonEntityId, tenantId);
        affectedEntityIds.add(zoonEntityId);

        List<ObjectId> existingRelationChildrenIds = existingRelation != null ? existingRelation.getChildrenIds() : Collections.emptyList();

        List<ObjectId> diffIds = new ArrayList<>(existingRelationChildrenIds);
        diffIds.removeAll(affectedEntityIds);

        Set<ObjectId> uniquePropertyIds = diffIds.stream()
                .map(id -> zoonEntityUseCase.findById(id, tenantId))
                .filter(Objects::nonNull)
                .flatMap(zoonEntity -> zoonEntity.getProperties().stream())
                .map(SinergiaProperty::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        SinergiaPermission zoonPermission;
        try {
            zoonPermission = findById(zoonPermissionId, zoonEntityId, tenantId);
        } catch (RuntimeException ex) { // fallback if relation lookup fails inside findById
            SinergiaEntity entity = zoonEntityUseCase.findById(zoonEntityId, tenantId);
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
            SinergiaEntity oldZoonEntity = zoonEntityUseCase.findById(childId, tenantId);
            if (oldZoonEntity == null) {
                continue;
            }
            oldZoonEntity.getPermissions().removeIf(perm -> perm.getId().equals(zoonPermissionId));

            if (oldZoonEntity.getJobs() != null) {
                Permission2Job permission2Job = permission2JobUseCase.findByPermissionId(zoonPermissionId, tenantId);
                oldZoonEntity.getJobs().forEach(job -> {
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

            zoonEntityUseCase.update(oldZoonEntity, tenantId, currentUser);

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
    public Optional<SinergiaPermission> findByName(String name, ObjectId zoonEntityId, String tenantId) {
        if (isNullOrEmpty(name)) {
            throw new IllegalArgumentException(ZOON_PERMISSION_NAME_NULL_ERROR_CODE);
        }
        if (zoonEntityId == null || tenantId == null || tenantId.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        SinergiaEntity zoonEntity = zoonEntityUseCase.findById(zoonEntityId, tenantId);
        if (zoonEntity == null) {
            throw new ResourceNotFoundBusinessException("ZoonEntity with ID " + zoonEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        return zoonEntity.getPermissions().stream()
                .filter(permission -> permission.getName().equals(name))
                .findFirst()
                .map(zoonPermission -> {
                    zoonPermission.setEntityId(zoonEntityId);
                    return zoonPermission;
                });
    }


    private List<ObjectId> findAllChildZoonEntityIds(ObjectId zoonEntityId, String tenantId) {
        var hierarchy = zoonEntityHierarchyListUseCase.findByEntityId(zoonEntityId, tenantId);
        if (hierarchy == null || hierarchy.getChildrenIds() == null) {
            return new ArrayList<>();
        }
        return hierarchy.getChildrenIds();
    }

    private void publishCreateEvent(SinergiaPermission createdZoonPermission, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPermissionEvent(this, createdZoonPermission, "/createZoonPermission", "ZoonPermissionCreated", tenantId, currentUser));
    }

    private void publishUpdateEvent(SinergiaPermission updatedZoonPermission, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPermissionEvent(this, updatedZoonPermission, "/updateZoonPermission", "ZoonPermissionUpdated", tenantId, currentUser));
    }

    private void publishDeletionEvent(SinergiaPermission zoonPermission, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPermissionEvent(this, zoonPermission, "/deleteZoonPermission", "ZoonPermissionDeleted", tenantId, currentUser));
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

        Stream.of(zoonPermission.getReadableComponent(), zoonPermission.getWritableComponent(), zoonPermission.getAddableComponent(), zoonPermission.getRemovableComponent()).filter(Objects::nonNull).flatMap(List::stream).filter(property -> processedPropertyIds.add(property.getId())) // aggiunge solo se non già presente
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
