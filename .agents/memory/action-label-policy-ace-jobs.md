---
name: Action label policy/ACE/jobs stale copy
description: When an action label is updated in admin UI, the label embedded in entity.policies[].aces[].jobs[].actions[] is NOT updated — causing the client to see stale labels.
---

## Rule
`ZoonActionService.update()` must propagate the new action (updated label + new ObjectId) into
`entity.policies[].aces[].jobs[].actions[]`, in addition to `entity.jobs[]` and `entity.actions[]`.

**Why:**  
`ItemService.getActionsItemDTO` (called when building any item response) reads actions through  
`getJobListFromAceList(policyAces)` → `policy.getAces().forEach(ace -> ace.getJobs())`.  
That is the `policies → aces → jobs → actions` path, NOT `entity.getJobs()`.  
Before the fix, `entity.jobs[].actions[].labelIT` was updated but  
`entity.policies[].aces[].jobs[].actions[].labelIT` still had the old value.  
Result: every item GET returned the stale label to the client.

**How to apply:**  
After the `oldZoonEntity.getJobs().forEach(...)` loop in `ZoonActionService.update()`,  
iterate `oldZoonEntity.getPolicies() → aces → jobs` and:
1. Sync each ace-job ID to the new ID (using the `updatedIds` HashMap populated by the jobs loop).
2. Replace the action with `oldActionId` with the new `zoonAction` object.

**MongoDB one-time fix:**  
If the stale data already exists in MongoDB, patch it directly:
```javascript
db.ZoonEntityModel.updateOne(
  {_id: <entity v1 id>, latestVersion: true},
  {$set: {'policies.0.aces.0.jobs.0.actions.0.labelIT': 'newLabel',
          'policies.0.aces.0.jobs.0.actions.0.labelEN': 'newLabel'}}
)
```
Or more robustly, copy from `entity.jobs[0].actions[0].labelIT`.
