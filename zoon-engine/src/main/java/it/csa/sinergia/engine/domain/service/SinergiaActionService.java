package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaActionEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.mapper.Action2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Action2EntityDocument;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class SinergiaActionService implements SinergiaActionUseCase {

    private final SinergiaEntityUseCase zoonEntityUseCase;
    private final SinergiaEntityHierarchyListUseCase zoonEntityHierarchyListUseCase;
    private final Action2EntityUseCase action2EntityUseCase;
    private final Action2JobUseCase action2JobUseCase;
    private final Job2EntityUseCase job2EntityUseCase;
    private final Job2PolicyUseCase job2PolicyUseCase;
    private final EventHandler eventOutputPort;
    private final Action2EntityToDocumentMapper action2EntityToDocumentMapper;

    public SinergiaActionService(SinergiaEntityUseCase zoonEntityUseCase, SinergiaEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, Action2EntityUseCase action2EntityUseCase, Action2JobUseCase action2JobUseCase, Job2EntityUseCase job2EntityUseCase, Job2PolicyUseCase job2PolicyUseCase, EventHandler eventOutputPort, Action2EntityToDocumentMapper action2EntityToDocumentMapper) {
        this.zoonEntityUseCase = zoonEntityUseCase;
        this.zoonEntityHierarchyListUseCase = zoonEntityHierarchyListUseCase;
        this.action2EntityUseCase = action2EntityUseCase;
        this.action2JobUseCase = action2JobUseCase;
        this.job2EntityUseCase = job2EntityUseCase;
        this.job2PolicyUseCase = job2PolicyUseCase;
        this.eventOutputPort = eventOutputPort;
        this.action2EntityToDocumentMapper = action2EntityToDocumentMapper;
    }


    /**
     * La regola è obbligatoria solo per le azioni CUSTOM: sono l'unico tipo che non ha un
     * comportamento built-in e che quindi, senza regola, non eseguirebbe nulla in runtime.
     * SALVA ed ELIMINA eseguono il percorso built-in quando la regola non è configurata,
     * e la regola scelta sull'azione quando c'è.
     */
    private void assertRuleIdConsistentWithType(SinergiaAction zoonAction) {
        if (zoonAction.getType() == SinergiaAction.ZoonActionType.CUSTOM && zoonAction.getRuleId() == null) {
            throw new IllegalArgumentException("BUSINESS_RULE_VIOLATION_ACTION_RULE_ID_REQUIRED");
        }
    }

    @Override
    public SinergiaAction save(SinergiaAction zoonAction, ObjectId entityId, String tenantId, String currentUser) {

        if (zoonAction == null) {
            throw new IllegalArgumentException("ZoonAction cannot be null");
        }
        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        assertRuleIdConsistentWithType(zoonAction);
        if (zoonAction.getId() == null) {
            zoonAction.setId(new ObjectId());
            zoonAction.setCreationUser(currentUser);
            zoonAction.setCreationDate(Date.from(Instant.now()));
        }

        zoonAction.setModificationUser(currentUser);
        zoonAction.setModificationDate(Date.from(Instant.now()));


        List<ObjectId> affectedEntityIds = findAllChildZoonEntityIds(entityId, tenantId);

        Action2EntityDocument newRelation = new Action2EntityDocument(zoonAction.getId(), new ArrayList<>());

        action2EntityUseCase.save(action2EntityToDocumentMapper.outputObj2DomainObj(newRelation), tenantId, currentUser);

        for (ObjectId oldEntityId : affectedEntityIds) {
            SinergiaEntity oldZoonEntity = zoonEntityUseCase.findById(oldEntityId, tenantId);

            if (oldZoonEntity.getActions().stream().anyMatch(action -> action.getName().equals(zoonAction.getName()))) {
                throw new BusinessRuleViolationException("ZoonEntity already has a action with name " + zoonAction.getName(), BUSINESS_RULE_VIOLATION_ACTION_ALREADY_EXSISTS_ERROR_CODE);
            }

            oldZoonEntity.getActions().add(zoonAction);
            SinergiaEntity updatedZoonEntity = zoonEntityUseCase.update(oldZoonEntity, tenantId, currentUser);
            if (updatedZoonEntity == null) {
                throw new BusinessRuleViolationException("Failed to update ZoonEntity with ID " + entityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
            }
        }



        SinergiaEntity oldZoonEntity = zoonEntityUseCase.findById(entityId, tenantId);

        if (oldZoonEntity.getActions().stream().anyMatch(action -> action.getName().equals(zoonAction.getName()))) {
            throw new BusinessRuleViolationException("ZoonEntity already has a action with name " + zoonAction.getName(), BUSINESS_RULE_VIOLATION_ACTION_ALREADY_EXSISTS_ERROR_CODE);
        }
        

        oldZoonEntity.getActions().add(zoonAction);


        SinergiaEntity updatedZoonEntity = zoonEntityUseCase.update(oldZoonEntity, tenantId, currentUser);
        if (updatedZoonEntity == null) {
            throw new BusinessRuleViolationException("Failed to update ZoonEntity with ID " + entityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
        }

        Action2Job newAction2JobRelation = new Action2Job(new ObjectId(), zoonAction.getId(), new ArrayList<>());
        action2JobUseCase.create(newAction2JobRelation, tenantId, currentUser);

        ObjectId newZoonEntityId = updatedZoonEntity.getId();
        SinergiaAction createdZoonAction = findById(zoonAction.getId(), newZoonEntityId, tenantId);


        createdZoonAction.setEntityId(newZoonEntityId);
        publishCreateEvent(createdZoonAction, tenantId, currentUser);

        return createdZoonAction;
    }

    @Override
    public SinergiaAction update(SinergiaAction zoonAction, ObjectId entityId, String tenantId, String currentUser) {
        if (zoonAction == null) {
            throw new IllegalArgumentException("ZoonAction cannot be null");
        }
        assertRuleIdConsistentWithType(zoonAction);
        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaAction existingZoonAction = findById(zoonAction.getId(), entityId, tenantId);
        Action2Entity existingRelation = action2EntityUseCase.findByActionId(zoonAction.getId(), tenantId);
        if (!existingRelation.getEntityIds().contains(entityId)) {
            throw new ResourceNotFoundBusinessException("ZoonAction with ID " + zoonAction.getId() + " not found in ZoonEntity with ID " + entityId, RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }



        ObjectId oldActionId = zoonAction.getId();
        zoonAction.setId(new ObjectId());
        zoonAction.setCreationUser(currentUser);
        zoonAction.setCreationDate(existingZoonAction.getCreationDate());
        zoonAction.setModificationUser(currentUser);
        zoonAction.setModificationDate(Date.from(Instant.now()));

        List<ObjectId> affectedZoonEntityIds = findAllChildZoonEntityIds(entityId, tenantId);
        affectedZoonEntityIds.add(entityId);

        Action2EntityDocument newRelation = new Action2EntityDocument(zoonAction.getId(), new ArrayList<>());

        action2EntityUseCase.save(action2EntityToDocumentMapper.outputObj2DomainObj(newRelation), tenantId, currentUser);

        Action2Job newAction2JobRelation = new Action2Job(new ObjectId(), zoonAction.getId(), new ArrayList<>());
        action2JobUseCase.create(newAction2JobRelation, tenantId, currentUser);

        Action2Entity oldRelation = action2EntityUseCase.findByActionId(oldActionId, tenantId);
        HashMap<ObjectId, ObjectId> updatedIds = new HashMap<>();

        ObjectId newEntityId = null;

        for (ObjectId childId : affectedZoonEntityIds) {
            SinergiaEntity oldZoonEntity = zoonEntityUseCase.findById(childId, tenantId);
            oldZoonEntity.getActions().removeIf(action -> action.getId().equals(oldActionId));
            oldZoonEntity.getActions().add(zoonAction);

            if (oldZoonEntity.getJobs() != null) {
                Action2Job action2Job = action2JobUseCase.findByActionId(oldActionId, tenantId);
                Action2Job newAction2Job = action2JobUseCase.findByActionId(zoonAction.getId(), tenantId);
                oldZoonEntity.getJobs().forEach(job -> {if (job.getActions() != null && job.getActions().stream().anyMatch(action -> action.getId().equals(oldActionId))) {
                        job.getActions().removeIf(action -> action.getId().equals(oldActionId));
                        job.getActions().add(zoonAction);
                        ObjectId oldJobId = job.getId();
                        if (!updatedIds.containsKey(job.getId())) {
                            job.setId(new ObjectId());
                            updatedIds.put(oldJobId, job.getId());
                            ObjectId oldJob2EntityId = job2EntityUseCase.findByJobId(oldJobId, tenantId).getId();
                            ObjectId newJob2EntityId = job2EntityUseCase.save(new Job2Entity(new ObjectId(), job.getId(), new ArrayList<>()), tenantId, currentUser).getId();
                            try {
                                job2EntityUseCase.removeEntityFromJob(oldJob2EntityId, childId, tenantId, currentUser);
                            } catch (ResourceNotFoundBusinessException ignored) {
                                // Entity was not associated to the old job; nothing to remove.
                            }
                            job2EntityUseCase.addEntityToJob(newJob2EntityId, childId, tenantId, currentUser);
                        } else {
                            job.setId(updatedIds.get(job.getId()));
                            ObjectId oldJob2EntityId = job2EntityUseCase.findByJobId(oldJobId, tenantId).getId();
                            ObjectId newJob2EntityId = job2EntityUseCase.findByJobId(job.getId(), tenantId).getId();
                            try {
                                job2EntityUseCase.removeEntityFromJob(oldJob2EntityId, childId, tenantId, currentUser);
                            } catch (ResourceNotFoundBusinessException ignored) {
                                // Entity was not associated to the old job; nothing to remove.
                            }
                            job2EntityUseCase.addEntityToJob(newJob2EntityId, childId, tenantId, currentUser);
                        }
                        List<ObjectId> policyIds;
                        try {
                            policyIds = job2PolicyUseCase.findByJobIdAndEntityId(oldJobId, childId, tenantId).getChildrenIds();
                        } catch (ResourceNotFoundBusinessException rnfe) {
                            policyIds = new ArrayList<>();
                        }
                        job2PolicyUseCase.create(new Job2Policy(new ObjectId(), job.getId(), childId, policyIds), tenantId, currentUser);

                        if (action2Job.getChildrenIds().contains(oldJobId)) {
                            action2JobUseCase.removeChildFromAction(action2Job.getId(), oldJobId, tenantId, currentUser);
                        }
                        if (!newAction2Job.getChildrenIds().contains(job.getId())) {
                            action2JobUseCase.addChildToAction(newAction2Job.getId(), job.getId(), tenantId, currentUser);
                        }
                    }
                });
            }

            // Fix: propagate the updated action (label + new ID) also inside
            // entity.policies[].aces[].jobs[].actions[], which is the path that
            // ItemService.getActionsItemDTO traverses when building item responses.
            // Without this, the client would continue to see the stale label even
            // after the admin saves the action in the admin UI.
            if (oldZoonEntity.getPolicies() != null) {
                for (SinergiaPolicy policy : oldZoonEntity.getPolicies()) {
                    if (policy.getAces() != null) {
                        for (SinergiaAce ace : policy.getAces()) {
                            if (ace.getJobs() != null) {
                                for (SinergiaJob aceJob : ace.getJobs()) {
                                    // Sync the job ID to the new one assigned above
                                    if (updatedIds.containsKey(aceJob.getId())) {
                                        aceJob.setId(updatedIds.get(aceJob.getId()));
                                    }
                                    // Replace the stale action with the updated one
                                    // Match by ID or by name: the ACE-embedded copy may carry an
                                    // action ID from an even older version (each update assigns a
                                    // new ID), so the name is the only stable key.
                                    if (aceJob.getActions() != null && aceJob.getActions().stream().anyMatch(a -> (a.getId() != null && a.getId().equals(oldActionId)) || (a.getName() != null && a.getName().equals(zoonAction.getName())))) {
                                        aceJob.getActions().removeIf(a -> (a.getId() != null && a.getId().equals(oldActionId)) || (a.getName() != null && a.getName().equals(zoonAction.getName())));
                                        aceJob.getActions().add(zoonAction);
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (oldZoonEntity.getId().equals(childId)) {
                newEntityId = zoonEntityUseCase.update(oldZoonEntity, tenantId, currentUser).getId();
            } else {
                zoonEntityUseCase.update(oldZoonEntity, tenantId, currentUser);
            }

            if (oldRelation.getEntityIds().contains(childId)) {
                action2EntityUseCase.removeEntityFromAction(oldRelation.getId(), childId, tenantId, currentUser);
            }
        }

        SinergiaAction updatedZoonAction = retrieveUpdatedZoonAction(zoonAction.getId(), newEntityId, tenantId);
        publishUpdateEvent(updatedZoonAction, tenantId, currentUser);

        updatedZoonAction.setEntityId(newEntityId);

        return updatedZoonAction;
    }

    @Override
    public SinergiaAction findById(ObjectId zoonActionId, ObjectId entityId, String tenantId) {
        if (zoonActionId == null || zoonActionId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        Action2Entity relation = action2EntityUseCase.findByActionId(zoonActionId, tenantId);
        // Check if the entity exists
        SinergiaEntity zoonEntity = zoonEntityUseCase.findById(entityId, tenantId);
        if (zoonEntity == null) {
            throw new ResourceNotFoundBusinessException("ZoonEntity with ID " + entityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        List<ObjectId> entityIds = relation.getEntityIds();
        if (entityIds == null || entityIds.isEmpty() || !entityIds.contains(entityId)) {
            throw new ResourceNotFoundBusinessException("ZoonAction with ID " + zoonActionId + " not found in ZoonEntity with ID " + entityId, RESOURCE_ZOON_ACTION_NOT_FOUND_ERROR_CODE);
        }

        SinergiaAction zoonAction = zoonEntity.getActions().stream().filter(action -> action.getId().equals(zoonActionId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonAction with ID " + zoonActionId + " not found in ZoonEntity", RESOURCE_ZOON_ACTION_NOT_FOUND_ERROR_CODE));
        zoonAction.setEntityId(entityId);

        return zoonAction;
    }

    @Override
    public void deleteById(ObjectId zoonActionId, ObjectId entityId, String tenantId, String currentUser) {
        if (zoonActionId == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        Action2Entity existingRelation = action2EntityUseCase.findByActionId(zoonActionId, tenantId);
        if (!existingRelation.getEntityIds().contains(entityId)) {
            throw new ResourceNotFoundBusinessException("ZoonAction with ID " + zoonActionId + " not found in ZoonEntity with ID " + entityId, RESOURCE_ZOON_ACTION_NOT_FOUND_ERROR_CODE);
        }

        SinergiaAction zoonAction = findById(zoonActionId, entityId, tenantId);

        List<ObjectId> affectedEntityIds = findAllChildZoonEntityIds(entityId, tenantId);
        affectedEntityIds.add(entityId);

        HashMap<ObjectId, ObjectId> updatedIds = new HashMap<>();

        for (ObjectId childId : new ArrayList<>(affectedEntityIds)) {
            SinergiaEntity oldZoonEntity = zoonEntityUseCase.findById(childId, tenantId);
            oldZoonEntity.getActions().removeIf(action -> action.getId().equals(zoonActionId));

            if (oldZoonEntity.getJobs() != null) {
                Action2Job action2Job = action2JobUseCase.findByActionId(zoonActionId, tenantId);
                oldZoonEntity.getJobs().forEach(job -> {
                    if (job.getActions() != null && job.getActions().stream().anyMatch(action -> action.getId().equals(zoonActionId))) {
                        job.getActions().removeIf(action -> action.getId().equals(zoonActionId));
                        ObjectId oldJobId = job.getId();
                        if (!updatedIds.containsKey(job.getId())) {
                            job.setId(new ObjectId());
                            updatedIds.put(oldJobId, job.getId());
                            ObjectId oldJob2EntityId = job2EntityUseCase.findByJobId(oldJobId, tenantId).getId();
                            ObjectId newJob2EntityId = job2EntityUseCase.save(new Job2Entity(new ObjectId(), job.getId(), new ArrayList<>()), tenantId, currentUser).getId();
                            job2EntityUseCase.removeEntityFromJob(oldJob2EntityId, childId, tenantId, currentUser);
                            job2EntityUseCase.addEntityToJob(newJob2EntityId, childId, tenantId, currentUser);
                        }
                        else {
                            job.setId(updatedIds.get(job.getId()));
                            ObjectId oldJob2EntityId = job2EntityUseCase.findByJobId(oldJobId, tenantId).getId();
                            ObjectId newJob2EntityId = job2EntityUseCase.findByJobId(job.getId(), tenantId).getId();
                            job2EntityUseCase.removeEntityFromJob(oldJob2EntityId, childId, tenantId, currentUser);
                            job2EntityUseCase.addEntityToJob(newJob2EntityId, childId, tenantId, currentUser);
                        }
                        if (action2Job.getChildrenIds().contains(oldJobId)) {
                            action2JobUseCase.removeChildFromAction(action2Job.getId(), oldJobId, tenantId, currentUser);
                        }
                    }
                    if (action2JobUseCase.findById(action2Job.getId(), tenantId).getChildrenIds().isEmpty()) {
                        action2JobUseCase.deleteById(action2Job.getId(), tenantId, currentUser);
                    }
                });
            }

            zoonEntityUseCase.update(oldZoonEntity, tenantId, currentUser);
        }

        if (action2EntityUseCase.findByActionId(zoonActionId, tenantId).getEntityIds().isEmpty()) {
            action2EntityUseCase.deleteById(zoonActionId, tenantId, currentUser);
        }

        publishDeletionEvent(zoonAction, tenantId, currentUser);
    }

    @Override
    public SinergiaAction findByName(String name, ObjectId entityId, String tenantId) {
        if (isNullOrEmpty(name)) {
            throw new IllegalArgumentException(ZOON_ACTION_NAME_NULL_ERROR_CODE);
        }
        if (entityId == null || entityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaEntity zoonEntity = zoonEntityUseCase.findById(entityId, tenantId);
        Optional<SinergiaAction> optionalZoonAction = zoonEntity.getActions().stream()
                .filter(action -> action.getName().equals(name))
                .findFirst();
        if (optionalZoonAction.isEmpty()) {
            throw new ResourceNotFoundBusinessException("ZoonEntity with ID " + entityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        return optionalZoonAction.get();
    }

    private List<ObjectId> findAllChildZoonEntityIds(ObjectId entityId, String tenantId) {
        return zoonEntityHierarchyListUseCase.findByEntityId(entityId, tenantId).getChildrenIds();
    }

    private SinergiaAction retrieveUpdatedZoonAction(ObjectId newActionId, ObjectId zoonEntityId, String tenantId) {
        SinergiaEntity entity = zoonEntityUseCase.findById(zoonEntityId, tenantId);
        return entity.getActions().stream()
                .filter(action -> action.getId().equals(newActionId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonAction with ID " + newActionId + " not found in ZoonEntity", RESOURCE_ZOON_ACTION_NOT_FOUND_ERROR_CODE));
    }

    private void publishCreateEvent(SinergiaAction createdZoonAction, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaActionEvent(
                this,
                createdZoonAction,
                "/createZoonAction",
                "ZoonActionCreated",
                tenantId,
                currentUser
        ));
    }

    private void publishUpdateEvent(SinergiaAction updatedZoonAction, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaActionEvent(
                this,
                updatedZoonAction,
                "/updateZoonAction",
                "ZoonActionUpdated",
                tenantId,
                currentUser
        ));
    }

    private void publishDeletionEvent(SinergiaAction zoonActionDTO, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaActionEvent(
                this,
                zoonActionDTO,
                "/deleteZoonAction",
                "ZoonActionDeleted",
                tenantId,
                currentUser
        ));
    }

    private boolean isNullOrEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
