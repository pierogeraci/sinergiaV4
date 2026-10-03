package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaJobEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.mapper.Job2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Job2EntityDocument;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class SinergiaJobService implements SinergiaJobUseCase {

    private final SinergiaEntityUseCase zoonEntityUseCase;
    private final SinergiaEntityHierarchyListUseCase zoonEntityHierarchyListUseCase;
    private final Job2EntityUseCase job2EntityUseCase;
    private final Job2ApplicationRoleUseCase job2ApplicationRoleUseCase;
    private final Job2PolicyUseCase job2PolicyUseCase;
    private final Action2JobUseCase action2JobUseCase;
    private final Permission2JobUseCase permission2JobUseCase;
    private final SinergiaPolicyUseCase zoonPolicyUseCase;
    private final EventHandler eventOutputPort;
    private final Job2EntityToDocumentMapper job2EntityToDocumentMapper;

    public SinergiaJobService(SinergiaEntityUseCase zoonEntityUseCase, SinergiaEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, Job2EntityUseCase job2EntityUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase, Job2PolicyUseCase job2PolicyUseCase, Action2JobUseCase action2JobUseCase, Permission2JobUseCase permission2JobUseCase, SinergiaPolicyUseCase zoonPolicyUseCase, EventHandler eventOutputPort, Job2EntityToDocumentMapper job2EntityToDocumentMapper) {
        this.zoonEntityUseCase = zoonEntityUseCase;
        this.zoonEntityHierarchyListUseCase = zoonEntityHierarchyListUseCase;
        this.job2EntityUseCase = job2EntityUseCase;
        this.job2ApplicationRoleUseCase = job2ApplicationRoleUseCase;
        this.job2PolicyUseCase = job2PolicyUseCase;
        this.action2JobUseCase = action2JobUseCase;
        this.permission2JobUseCase = permission2JobUseCase;
        this.zoonPolicyUseCase = zoonPolicyUseCase;
        this.eventOutputPort = eventOutputPort;
        this.job2EntityToDocumentMapper = job2EntityToDocumentMapper;
    }

    @Override
    public SinergiaJob create(SinergiaJob zoonJob, ObjectId zoonEntityId, String tenantId, String currentUser) {
        if (zoonJob == null) {
            throw new IllegalArgumentException("ZoonJob cannot be null");
        }
        if (zoonEntityId == null || zoonEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException("ZoonEntity ID cannot be null or empty");
        }
        if (zoonJob.getJobName() == null || zoonJob.getJobName().isEmpty()) {
            throw new IllegalArgumentException("ZoonJob name cannot be null or empty");
        }

        List<ObjectId> affectedZoonEntityIds = findAllChildZoonEntityIds(zoonEntityId, tenantId);
        affectedZoonEntityIds.add(zoonEntityId);

        if (zoonJob.getId() == null) {
            zoonJob.setId(new ObjectId());
        }

        zoonJob.setCreationUser(currentUser);
        zoonJob.setCreationDate(Date.from(Instant.now()));
        zoonJob.setModificationDate(Date.from(Instant.now()));
        zoonJob.setModificationUser(currentUser);

        createJob2EntityRelation(zoonJob, tenantId, currentUser);

        for (ObjectId oldEntityId : affectedZoonEntityIds) {
            SinergiaEntity oldEntity = zoonEntityUseCase.findById(oldEntityId, tenantId);

            if (oldEntity.getJobs().stream().anyMatch(job -> (job).getJobName().equals(zoonJob.getJobName()))) {
                throw new BusinessRuleViolationException("ZoonEntity already has a job with name " + zoonJob.getJobName(), RESOURCE_ZOON_JOB_NAME_ALREADY_EXIST);
            }

            Job2ApplicationRole job2ApplicationRole = new Job2ApplicationRole();
            job2ApplicationRole.setJobId(zoonJob.getId());
            job2ApplicationRole.setEntityId(oldEntityId);
            job2ApplicationRoleUseCase.save(job2ApplicationRole, tenantId, currentUser);

            Job2Policy job2Policy = new Job2Policy();
            job2Policy.setJobId(zoonJob.getId());
            job2Policy.setEntityId(oldEntityId);
            job2PolicyUseCase.create(job2Policy, tenantId, currentUser);

            oldEntity.getJobs().add(zoonJob);
            SinergiaEntity updatedZoonEntity = zoonEntityUseCase.update(oldEntity, tenantId, currentUser);
            if (updatedZoonEntity == null) {
                throw new BusinessRuleViolationException("Failed to update ZoonEntity with ID " + zoonEntityId, FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
            }
        }

        if (zoonJob.getActions() != null) {
            zoonJob.getActions().forEach(action -> {
                ObjectId id = action2JobUseCase.findByActionId(action.getId(), tenantId).getId();
                action2JobUseCase.addChildToAction(id, zoonJob.getId(), tenantId, currentUser);
            });
        }

        if (zoonJob.getPermissions() != null) {
            zoonJob.getPermissions().forEach(permission -> {
                ObjectId id = permission2JobUseCase.findByPermissionId(permission.getId(), tenantId).getId();
                permission2JobUseCase.addChildToPermission(id, zoonJob.getId(), tenantId, currentUser);
            });
        }

        ObjectId newEntityId = job2EntityUseCase.findByJobId(zoonJob.getId(), tenantId).getChildrenIds().get(0);
        SinergiaJob createdZoonJob = findById(zoonJob.getId(), newEntityId, tenantId);
        createdZoonJob.setEntityId(newEntityId);
        publishCreateEvent(createdZoonJob, tenantId, currentUser);

        return createdZoonJob;
    }

    @Override
    public SinergiaJob update(SinergiaJob zoonJob, ObjectId zoonEntityId, String tenantId, String currentUser) {
        if (zoonJob == null) {
            throw new IllegalArgumentException("ZoonJob cannot be null");
        }
        if (zoonEntityId == null || zoonEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (zoonJob.getJobName() == null || zoonJob.getJobName().isEmpty()) {
            throw new IllegalArgumentException("ZoonJob name cannot be null or empty");
        }

        Job2Entity existingRelation = job2EntityUseCase.findByJobId(zoonJob.getId(), tenantId);
        if (!existingRelation.getChildrenIds().contains(zoonEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonJob with ID " + zoonJob.getId() + " not found in ZoonEntity with ID " + zoonEntityId, RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE);
        }

        Optional<SinergiaJob> byName = findByName(zoonJob.getJobName(), zoonEntityId, tenantId);

        if (byName.isPresent() && !byName.get().getId().equals(zoonJob.getId())) {
            throw new BusinessRuleViolationException("ZoonEntity already has a job with name " + zoonJob.getJobName(), ZOON_JOB_ALREADY_EXISTS_ERROR_CODE);
        }

        ObjectId oldJobId = zoonJob.getId();

        List<ObjectId> affectedZoonEntityIds = findAllChildZoonEntityIds(zoonEntityId, tenantId);
        affectedZoonEntityIds.add(zoonEntityId);

        ArrayList<ObjectId> newEntitiesWithJob = new ArrayList<>();

        Job2Entity oldRelation = job2EntityUseCase.findByJobId(oldJobId, tenantId);
        SinergiaJob existingZoonJob = retrieveUpdatedZoonJob(oldJobId, oldRelation.getChildrenIds().get(0), tenantId);
        zoonJob.setCreationUser(existingZoonJob.getCreationUser());
        zoonJob.setCreationDate(existingZoonJob.getCreationDate());
        zoonJob.setModificationDate(Date.from(Instant.now()));
        zoonJob.setModificationUser(currentUser);


        for (ObjectId childId : affectedZoonEntityIds) {
            SinergiaEntity oldoldZoonEntity = zoonEntityUseCase.findById(childId, tenantId);
            oldoldZoonEntity.getJobs().removeIf(job -> job.getId().equals(oldJobId));
            oldoldZoonEntity.getJobs().add(zoonJob);

            ObjectId newEntityId = zoonEntityUseCase.update(oldoldZoonEntity, tenantId, currentUser).getId();
            newEntitiesWithJob.add(newEntityId);
            // Relation id remains the same because job id is unchanged; no need to remove or recreate relations

            Job2ApplicationRole job2ApplicationRole = job2ApplicationRoleUseCase.findByJobIdAndEntityId(oldJobId, childId, tenantId);
            if (job2ApplicationRole != null) {
                // Nothing to change in relation when job id is stable; keep for compatibility
            }

            Job2Policy job2Policy = null;
            try {
                job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(oldJobId, childId, tenantId);
            } catch (ResourceNotFoundBusinessException ex) {
                // No Job2Policy relation exists for this entity; safely skip
            }
            if (job2Policy != null) {
                job2Policy.setJobId(zoonJob.getId());
                job2Policy.setEntityId(newEntityId);
                job2PolicyUseCase.update(job2Policy, tenantId, currentUser);
                zoonJob.setEntityId(newEntityId);
                updateJobInPolicies(job2Policy.getChildrenIds(), newEntitiesWithJob, affectedZoonEntityIds, zoonJob, oldJobId, tenantId, currentUser);
            }

        }

        zoonJob.getActions().forEach(action -> {
            ObjectId id = action2JobUseCase.findByActionId(action.getId(), tenantId).getId();
            if (action2JobUseCase.findById(id, tenantId).getChildrenIds().contains(oldJobId)) {
                action2JobUseCase.removeChildFromAction(id, oldJobId, tenantId, currentUser);
            }
            if (!action2JobUseCase.findById(id, tenantId).getChildrenIds().contains(zoonJob.getId())) {
                action2JobUseCase.addChildToAction(id, zoonJob.getId(), tenantId, currentUser);
            }
        });

        SinergiaJob updatedZoonJob = retrieveUpdatedZoonJob(zoonJob.getId(), newEntitiesWithJob.get(0), tenantId);
        updatedZoonJob.setEntityId(newEntitiesWithJob.get(0));



        publishUpdateEvent(updatedZoonJob, tenantId, currentUser);

        return updatedZoonJob;
    }

    @Override
    public SinergiaJob findById(ObjectId zoonJobId, ObjectId zoonEntityId, String tenantId) {
        if (zoonJobId == null || zoonJobId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        Job2Entity relation = job2EntityUseCase.findByJobId(zoonJobId, tenantId);
        SinergiaJob zoonJob = null;
        SinergiaEntity zoonEntity = zoonEntityUseCase.findById(zoonEntityId, tenantId);
        if (zoonEntity == null) {
            throw new ResourceNotFoundBusinessException("ZoonEntity with ID " + zoonEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        List<ObjectId> entityIds = relation.getChildrenIds();
        if (entityIds == null || entityIds.isEmpty() || !entityIds.contains(zoonEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonJob with ID " + zoonJobId + " not found in ZoonEntity with ID " + zoonEntityId, RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE);
        }

        zoonJob = zoonEntity.getJobs().stream().filter(job -> job.getId().equals(zoonJobId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonJob with ID " + zoonJobId + " not found in ZoonEntity with ID " + zoonEntityId, RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE));
        zoonJob.setEntityId(zoonEntityId);
        return zoonJob;
    }

    @Override
    public ObjectId deleteById(ObjectId zoonJobId, ObjectId zoonEntityId, String tenantId, String currentUser) {
        validateIds(zoonJobId, zoonEntityId);

        Job2Entity existingRelation = job2EntityUseCase.findByJobId(zoonJobId, tenantId);
        if (!existingRelation.getChildrenIds().contains(zoonEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonJob with ID " + zoonJobId + " not found in ZoonEntity with ID " + zoonEntityId, RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE);
        }

        SinergiaJob zoonJob = findById(zoonJobId, zoonEntityId, tenantId);

        List<ObjectId> affectedEntityIds = findAllChildZoonEntityIds(zoonEntityId, tenantId);
        affectedEntityIds.add(zoonEntityId);

        ObjectId newEntityId = null;

        for (ObjectId childId : new ArrayList<>(affectedEntityIds)) {
            SinergiaEntity oldEntity = zoonEntityUseCase.findById(childId, tenantId);
            oldEntity.getJobs().removeIf(job -> job.getId().equals(zoonJobId));
            SinergiaEntity updated = zoonEntityUseCase.update(oldEntity, tenantId, currentUser);

            Job2ApplicationRole job2ApplicationRole = job2ApplicationRoleUseCase.findByJobIdAndEntityId(zoonJobId, childId, tenantId);
            if (job2ApplicationRole != null) {
                job2ApplicationRoleUseCase.deleteById(job2ApplicationRole.getId(), tenantId, currentUser);
            }

            Job2Policy job2Policy = null;
            try {
                job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(zoonJobId, childId, tenantId);
            } catch (ResourceNotFoundBusinessException ex) {
                // No Job2Policy relation exists for this entity; safely skip
            }
            if (job2Policy != null) {
                job2PolicyUseCase.deleteById(job2Policy.getId(), tenantId, currentUser);
                deleteJobInPolicies(job2Policy.getChildrenIds(), zoonJobId, tenantId, currentUser);
            }

            if (childId.equals(zoonEntityId)) {
                newEntityId = updated.getId();
            }
        }

        if (job2EntityUseCase.findByJobId(zoonJobId, tenantId).getChildrenIds().isEmpty()) {
            job2EntityUseCase.deleteById(zoonJobId, tenantId, currentUser);
        }

        zoonJob.getActions().forEach(action -> {
            ObjectId id = action2JobUseCase.findByActionId(action.getId(), tenantId).getId();
            if (action2JobUseCase.findById(id, tenantId).getChildrenIds().contains(zoonJobId)) {
                action2JobUseCase.removeChildFromAction(id, zoonJobId, tenantId, currentUser);
            }
        });

        zoonJob.getPermissions().forEach(permission -> {
            ObjectId id = permission2JobUseCase.findByPermissionId(permission.getId(), tenantId).getId();
            if (permission2JobUseCase.findById(id, tenantId).getChildrenIds().contains(zoonJobId)) {
                permission2JobUseCase.removeChildFromPermission(id, zoonJobId, tenantId, currentUser);
            }
        });

        publishDeletionEvent(zoonJob, tenantId, currentUser);
        return newEntityId;
    }

    @Override
    public Optional<SinergiaJob> findByName(String name, ObjectId zoonEntityId, String tenantId) {
        if (isNullOrEmpty(name)) {
            throw new IllegalArgumentException("ZoonJob name cannot be null or empty");
        }
        if (zoonEntityId == null || zoonEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException("ZoonEntity ID cannot be null or empty");
        }

        SinergiaEntity zoonEntity = zoonEntityUseCase.findById(zoonEntityId, tenantId);
        if (zoonEntity == null) {
            throw new ResourceNotFoundBusinessException("ZoonEntity with ID " + zoonEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        return zoonEntity.getJobs().stream().filter(job -> job.getJobName().equals(name)).findFirst();
    }

    @Override
    public List<SinergiaJob> findByChildId(ObjectId zoonEntityId, String tenantId) {
        if (zoonEntityId == null || zoonEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaEntity zoonEntity = zoonEntityUseCase.findById(zoonEntityId, tenantId);
        if (zoonEntity == null) {
            throw new ResourceNotFoundBusinessException("ZoonEntity with ID " + zoonEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return Optional.ofNullable(zoonEntity.getJobs()).orElseGet(ArrayList::new);
    }

    @Override
    public List<SinergiaJobResponseDTO> findAll(String tenantId) {
        List<Job2Entity> job2EntityList = job2EntityUseCase.findAll(tenantId);

        // Cache per jobName, jobLabel ed entityName per evitare chiamate duplicate
        Map<ObjectId, String> jobNameCache = new HashMap<>();
        Map<ObjectId, String> jobLabelCache = new HashMap<>();
        Map<ObjectId, String> entityNameCache = new HashMap<>();

        return job2EntityList.stream().flatMap(job -> job.getChildrenIds().stream().map(entityId -> {
            ObjectId jobId = job.getJobId();
            String jobName = jobNameCache.computeIfAbsent(jobId, id -> getJobNameById(id, entityId, tenantId));
            String jobLabel = jobLabelCache.computeIfAbsent(jobId, id -> getJobLabelById(id, entityId, tenantId));

            String entityName = entityNameCache.computeIfAbsent(entityId, id -> zoonEntityUseCase.getEntityNameById(id, tenantId));

            return new SinergiaJobResponseDTO(jobId.toHexString(), jobName, jobLabel, entityId.toHexString(), entityName);
        })).toList();
    }

    @Override
    public String getJobNameById(ObjectId id, ObjectId zoonEntityId, String tenantId) {
        if (id == null || id.toHexString().isEmpty() || zoonEntityId == null || zoonEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaJob zoonJob = findById(id, zoonEntityId, tenantId);
        return zoonJob.getJobName();
    }

    @Override
    public String getJobLabelById(ObjectId id, ObjectId zoonEntityId, String tenantId) {
        if (id == null || id.toHexString().isEmpty() || zoonEntityId == null || zoonEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaJob zoonJob = findById(id, zoonEntityId, tenantId);
        return zoonJob.getLabel();
    }


    private List<ObjectId> findAllChildZoonEntityIds(ObjectId id, String tenantId) {
        return zoonEntityHierarchyListUseCase.findByEntityId(id, tenantId).getChildrenIds();
    }


    private void validateIds(ObjectId zoonJobId, ObjectId zoonEntityId) {
        if (zoonJobId == null || zoonJobId.toHexString().isEmpty()) {
            throw new IllegalArgumentException("ZoonJob ID cannot be null or empty");
        }
        if (zoonEntityId == null || zoonEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException("zoonEntityId ID cannot be null or empty");
        }
    }

    private boolean isNullOrEmpty(String value) {
        return value == null || value.isEmpty();
    }

    private SinergiaJob retrieveUpdatedZoonJob(ObjectId newJobId, ObjectId zoonEntityId, String tenantId) {
        // First try the provided entityId (expected happy path)
        SinergiaEntity zoonEntity = zoonEntityUseCase.findById(zoonEntityId, tenantId);
        if (zoonEntity != null) {
            Optional<SinergiaJob> inProvidedEntity = Optional.ofNullable(zoonEntity.getJobs())
                    .orElseGet(ArrayList::new)
                    .stream()
                    .filter(job -> job.getId().equals(newJobId))
                    .findFirst();
            if (inProvidedEntity.isPresent()) {
                return inProvidedEntity.get();
            }
        }

        // Fallback: resolve through Job2Entity relation in case the job was propagated to a different entity
        try {
            Job2Entity relation = job2EntityUseCase.findByJobId(newJobId, tenantId);
            if (relation != null && relation.getChildrenIds() != null) {
                for (ObjectId relatedEntityId : relation.getChildrenIds()) {
                    SinergiaEntity relatedEntity = zoonEntityUseCase.findById(relatedEntityId, tenantId);
                    if (relatedEntity == null) continue;
                    Optional<SinergiaJob> inRelatedEntity = Optional.ofNullable(relatedEntity.getJobs())
                            .orElseGet(ArrayList::new)
                            .stream()
                            .filter(job -> job.getId().equals(newJobId))
                            .findFirst();
                    if (inRelatedEntity.isPresent()) {
                        return inRelatedEntity.get();
                    }
                }
            }
        } catch (ResourceNotFoundBusinessException ignore) {
            // If relation is missing, we will throw a not found below with a clear message
        }

        throw new ResourceNotFoundBusinessException(
                "ZoonJob with ID " + newJobId + " not found in ZoonEntity " + zoonEntityId + " nor in any related entities",
                RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE);
    }


    private void publishCreateEvent(SinergiaJob createdZoonJob, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaJobEvent(this, createdZoonJob, "/createZoonJob", "ZoonJobCreated", tenantId, currentUser));
    }

    private void publishUpdateEvent(SinergiaJob updatedZoonJob, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaJobEvent(this, updatedZoonJob, "/updateZoonJob", "ZoonJobUpdated", tenantId, currentUser));
    }

    private void publishDeletionEvent(SinergiaJob deletedZoonJob, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaJobEvent(this, deletedZoonJob, "/deleteZoonJob", "ZoonJobDeleted", tenantId, currentUser));
    }


    private void createJob2EntityRelation(SinergiaJob zoonJob, String tenantId, String currentUser) {
        Job2EntityDocument newRelation = new Job2EntityDocument(zoonJob.getId(), new ArrayList<>());
        newRelation.setCreationUser(currentUser);
        newRelation.setCreationDate(Date.from(Instant.now()));
        newRelation.setModificationUser(currentUser);
        newRelation.setModificationDate(Date.from(Instant.now()));
        job2EntityUseCase.save(job2EntityToDocumentMapper.outputObj2DomainObj(newRelation), tenantId, currentUser);
    }

    private void updateJobInPolicies(List<ObjectId> policyIds, List<ObjectId> newEntityIds, List<ObjectId> affectedEntityIds, SinergiaJob zoonJob, ObjectId oldJobId, String tenantId, String currentUser) {
        for (ObjectId policyId : policyIds) {
            ArrayList<SinergiaPolicy> policies = new ArrayList<>(zoonPolicyUseCase.findByPolicyId(policyId, tenantId));
            for (SinergiaPolicy policy : policies) {
                policy.getAces().forEach(ace -> {
                    ArrayList<SinergiaJob> jobs = new ArrayList<>(ace.getJobs());
                    jobs.removeIf(job -> job.getId().equals(oldJobId));
                    jobs.add(zoonJob);
                    ace.setJobs(jobs);
                });
                zoonPolicyUseCase.update(policy, policy.getEntityId(), tenantId, currentUser, !affectedEntityIds.contains(policy.getEntityId()) && !newEntityIds.contains(policy.getEntityId()));
            }
        }
    }

    private void deleteJobInPolicies(List<ObjectId> policyIds, ObjectId oldJobId, String tenantId, String currentUser) {
        for (ObjectId policyId : policyIds) {
            ArrayList<SinergiaPolicy> policies = new ArrayList<>(zoonPolicyUseCase.findByPolicyId(policyId, tenantId));
            for (SinergiaPolicy policy : policies) {
                policy.getAces().forEach(ace -> {
                    ArrayList<SinergiaJob> jobs = new ArrayList<>(ace.getJobs());
                    jobs.removeIf(job -> job.getId().equals(oldJobId));
                    ace.setJobs(jobs);
                });
                zoonPolicyUseCase.update(policy, policy.getEntityId(), tenantId, currentUser, false);
            }
        }
    }
}
