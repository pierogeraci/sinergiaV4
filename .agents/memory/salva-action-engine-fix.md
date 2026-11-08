---
name: SALVA action authorization and data-preservation design
description: Durable authorization scope rules for ActionService and the merged-save pattern for existing items.
---

## Server-side authorization scope

**Rule:** Authorize via the workflow-context policy that actually governs the item:
1. New item (no MongoDB ID): start-node policy ACEs/jobs — same scope as getNewEntityCustom.
2. Existing item, in JBpm workflow (persisted taskSummary has a workflow node): workflow-node policy from the persisted document.
3. Existing item, no JBpm state (SALVA-persisted, no taskSummary): start-node policy again.
4. Fallback to entity-level policies only when start-node ACEs are completely empty.

**Why:** The request DTO never carries a populated taskSummary. Branching on workflowTaskId from the DTO falls through to entity-level policies when taskSummary is null — broken access control. Load the persisted document first for a trusted authorization context.

**How to apply:** Branch on item.getId() != null (MongoDB ObjectId present). Load persisted document with findByIdNotDeleted and cache it for reuse in the SALVA path.

## Merge-save pattern for existing items

**Rule:** For existing SALVA items (item.getId() != null), merge only the editable data fields from the request DTO into the persisted document — never replace it wholesale. Keep taskSummary, creationUser, creationDate, and other server-owned fields from the persisted document.

**Why:** The request DTO never carries taskSummary or creation metadata. A full replacement from the DTO would silently erase JBpm workflow state and creation audit fields, corrupting subsequent authorization and audit trail.

**How to apply:** Load persisted document → call getData().putAll(fromRequest.getData()) → save the merged document.

## ng serve watch mode in Replit

**Rule:** After TypeScript source changes, restart the infrastructure workflow to guarantee fresh ng serve compilation. File-watcher alone may silently serve stale bundles.
