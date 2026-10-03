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

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    private final Job2EntityUseCase job2EntityUseCase;
    private final Job2ApplicationRoleUseCase job2ApplicationRoleUseCase;
    private final Job2PolicyUseCase job2PolicyUseCase;
    private final Action2JobUseCase action2JobUseCase;
    private final Permission2JobUseCase permission2JobUseCase;
    private final SinergiaPolicyUseCase zoonPolicyUseCase;
    private final EventHandler eventOutputPort;
    private final Job2EntityToDocumentMapper job2EntityToDocumentMapper;

    public SinergiaJobService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Job2EntityUseCase job2EntityUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase, Job2PolicyUseCase job2PolicyUseCase, Action2JobUseCase action2JobUseCase, Permission2JobUseCase permission2JobUseCase, SinergiaPolicyUseCase zoonPolicyUseCase, EventHandler eventOutputPort, Job2EntityToDocumentMapper job2EntityToDocumentMapper) {
        this.sinergiaEntityUseCase = sinergiaEntityUseCase;
        this.sinergiaEntityHierarchyListUseCase = sinergiaEntityHierarchyListUseCase;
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
    public SinergiaJob create(SinergiaJob zoonJob, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        if (zoonJob == null) {
            throw new IllegalArgumentException("ZoonJob cannot be null");
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException("SinergiaEntity ID cannot be null or empty");
        }
        if (zoonJob.getJobName() == null || zoonJob.getJobName().isEmpty()) {
            throw new IllegalArgumentException("ZoonJob name cannot be null or empty");
        }

        List<ObjectId> affectedSinergiaEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);
        affectedSinergiaEntityIds.add(sinergiaEntityId);

        if (zoonJob.getId() == null) {
            zoonJob.setId(new ObjectId());
        }

        zoonJob.setCreationUser(currentUser);
        zoonJob.setCreationDate(Date.from(Instant.now()));
        zoonJob.setModificationDate(Date.from(Instant.now()));
        zoonJob.setModificationUser(currentUser);

        createJob2EntityRelation(zoonJob, tenantId, currentUser);

        for (ObjectId oldEntityId : affectedSinergiaEntityIds) {
            SinergiaEntity oldEntity = sinergiaEntityUseCase.findById(oldEntityId, tenantId);

            if (oldEntity.getJobs().stream().anyMatch(job -> (job).getJobName().equals(zoonJob.getJobName()))) {
                throw new BusinessRuleViolationException("SinergiaEntity already has a job with name " + zoonJob.getJobName(), RESOURCE_ZOON_JOB_NAME_ALREADY_EXIST);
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
            SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(oldEntity, tenantId, currentUser);
            if (updatedSinergiaEntity == null) {
                throw new BusinessRuleViolationException("Failed to update SinergiaEntity with ID " + sinergiaEntityId, FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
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
    public SinergiaJob update(SinergiaJob zoonJob, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        if (zoonJob == null) {
            throw new IllegalArgumentException("ZoonJob cannot be null");
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (zoonJob.getJobName() == null || zoonJob.getJobName().isEmpty()) {
            throw new IllegalArgumentException("ZoonJob name cannot be null or empty");
        }

        Job2Entity existingRelation = job2EntityUseCase.findByJobId(zoonJob.getId(), tenantId);
        if (!existingRelation.getChildrenIds().contains(sinergiaEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonJob with ID " + zoonJob.getId() + " not found in SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE);
        }

        Optional<SinergiaJob> byName = findByName(zoonJob.getJobName(), sinergiaEntityId, tenantId);

        if (byName.isPresent() && !byName.get().getId().equals(zoonJob.getId())) {
            throw new BusinessRuleViolationException("SinergiaEntity already has a job with name " + zoonJob.getJobName(), ZOON_JOB_ALREADY_EXISTS_ERROR_CODE);
        }

        ObjectId oldJobId = zoonJob.getId();

        List<ObjectId> affectedSinergiaEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);
        affectedSinergiaEntityIds.add(sinergiaEntityId);

        ArrayList<ObjectId> newEntitiesWithJob = new ArrayList<>();

        Job2Entity oldRelation = job2EntityUseCase.findByJobId(oldJobId, tenantId);
        SinergiaJob existingZoonJob = retrieveUpdatedZoonJob(oldJobId, oldRelation.getChildrenIds().get(0), tenantId);
        zoonJob.setCreationUser(existingZoonJob.getCreationUser());
        zoonJob.setCreationDate(existingZoonJob.getCreationDate());
        zoonJob.setModificationDate(Date.from(Instant.now()));
        zoonJob.setModificationUser(currentUser);


        for (ObjectId childId : affectedSinergiaEntityIds) {
            SinergiaEntity oldoldSinergiaEntity = sinergiaEntityUseCase.findById(childId, tenantId);
            oldoldSinergiaEntity.getJobs().removeIf(job -> job.getId().equals(oldJobId));
            oldoldSinergiaEntity.getJobs().add(zoonJob);

            ObjectId newEntityId = sinergiaEntityUseCase.update(oldoldSinergiaEntity, tenantId, currentUser).getId();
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
                updateJobInPolicies(job2Policy.getChildrenIds(), newEntitiesWithJob, affectedSinergiaEntityIds, zoonJob, oldJobId, tenantId, currentUser);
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
    public SinergiaJob findById(ObjectId zoonJobId, ObjectId sinergiaEntityId, String tenantId) {
        if (zoonJobId == null || zoonJobId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        Job2Entity relation = job2EntityUseCase.findByJobId(zoonJobId, tenantId);
        SinergiaJob zoonJob = null;
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        List<ObjectId> entityIds = relation.getChildrenIds();
        if (entityIds == null || entityIds.isEmpty() || !entityIds.contains(sinergiaEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonJob with ID " + zoonJobId + " not found in SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE);
        }

        zoonJob = sinergiaEntity.getJobs().stream().filter(job -> job.getId().equals(zoonJobId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonJob with ID " + zoonJobId + " not found in SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE));
        zoonJob.setEntityId(sinergiaEntityId);
        return zoonJob;
    }

    @Override
    public ObjectId deleteById(ObjectId zoonJobId, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        validateIds(zoonJobId, sinergiaEntityId);

        Job2Entity existingRelation = job2EntityUseCase.findByJobId(zoonJobId, tenantId);
        if (!existingRelation.getChildrenIds().contains(sinergiaEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonJob with ID " + zoonJobId + " not found in SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE);
        }

        SinergiaJob zoonJob = findById(zoonJobId, sinergiaEntityId, tenantId);

        List<ObjectId> affectedEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);
        affectedEntityIds.add(sinergiaEntityId);

        ObjectId newEntityId = null;

        for (ObjectId childId : new ArrayList<>(affectedEntityIds)) {
            SinergiaEntity oldEntity = sinergiaEntityUseCase.findById(childId, tenantId);
            oldEntity.getJobs().removeIf(job -> job.getId().equals(zoonJobId));
            SinergiaEntity updated = sinergiaEntityUseCase.update(oldEntity, tenantId, currentUser);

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

            if (childId.equals(sinergiaEntityId)) {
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
    public Optional<SinergiaJob> findByName(String name, ObjectId sinergiaEntityId, String tenantId) {
        if (isNullOrEmpty(name)) {
            throw new IllegalArgumentException("ZoonJob name cannot be null or empty");
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException("SinergiaEntity ID cannot be null or empty");
        }

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        return sinergiaEntity.getJobs().stream().filter(job -> job.getJobName().equals(name)).findFirst();
    }

    @Override
    public List<SinergiaJob> findByChildId(ObjectId sinergiaEntityId, String tenantId) {
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return Optional.ofNullable(sinergiaEntity.getJobs()).orElseGet(ArrayList::new);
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

            String entityName = entityNameCache.computeIfAbsent(entityId, id -> sinergiaEntityUseCase.getEntityNameById(id, tenantId));

            return new SinergiaJobResponseDTO(jobId.toHexString(), jobName, jobLabel, entityId.toHexString(), entityName);
        })).toList();
    }

    @Override
    public String getJobNameById(ObjectId id, ObjectId sinergiaEntityId, String tenantId) {
        if (id == null || id.toHexString().isEmpty() || sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaJob zoonJob = findById(id, sinergiaEntityId, tenantId);
        return zoonJob.getJobName();
    }

    @Override
    public String getJobLabelById(ObjectId id, ObjectId sinergiaEntityId, String tenantId) {
        if (id == null || id.toHexString().isEmpty() || sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaJob zoonJob = findById(id, sinergiaEntityId, tenantId);
        return zoonJob.getLabel();
    }


    private List<ObjectId> findAllChildSinergiaEntityIds(ObjectId id, String tenantId) {
        return sinergiaEntityHierarchyListUseCase.findByEntityId(id, tenantId).getChildrenIds();
    }


    private void validateIds(ObjectId zoonJobId, ObjectId sinergiaEntityId) {
        if (zoonJobId == null || zoonJobId.toHexString().isEmpty()) {
            throw new IllegalArgumentException("ZoonJob ID cannot be null or empty");
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException("sinergiaEntityId ID cannot be null or empty");
        }
    }

    private boolean isNullOrEmpty(String value) {
        return value == null || value.isEmpty();
    }

    private SinergiaJob retrieveUpdatedZoonJob(ObjectId newJobId, ObjectId sinergiaEntityId, String tenantId) {
        // First try the provided entityId (expected happy path)
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity != null) {
            Optional<SinergiaJob> inProvidedEntity = Optional.ofNullable(sinergiaEntity.getJobs())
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
                    SinergiaEntity relatedEntity = sinergiaEntityUseCase.findById(relatedEntityId, tenantId);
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
                "ZoonJob with ID " + newJobId + " not found in SinergiaEntity " + sinergiaEntityId + " nor in any related entities",
                RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE);
    }


    private void publishCreateEvent(SinergiaJob createdZoonJob, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaJobEvent(this, createdZoonJob, "/createZoonJob", "SinergiaJobCreated", tenantId, currentUser));
    }

    private void publishUpdateEvent(SinergiaJob updatedZoonJob, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaJobEvent(this, updatedZoonJob, "/updateZoonJob", "SinergiaJobUpdated", tenantId, currentUser));
    }

    private void publishDeletionEvent(SinergiaJob deletedZoonJob, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaJobEvent(this, deletedZoonJob, "/deleteZoonJob", "SinergiaJobDeleted", tenantId, currentUser));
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
