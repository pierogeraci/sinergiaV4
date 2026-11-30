package it.csa.sinergia.engine.domain.model.search;

import org.bson.types.ObjectId;

/**
 * Exact candidate count for one visibility signature. No stored ACE snapshots are trusted:
 * the service resolves this signature against the current entity policies.
 */
public record ItemVisibilityCount(String entityName, boolean workflowFree, ObjectId policyId,
                                  String policyName, String policyKey, long count) {

    /** Firma senza chiave stabile (fotografie scritte prima dell'introduzione della chiave). */
    public ItemVisibilityCount(String entityName, boolean workflowFree, ObjectId policyId,
                               String policyName, long count) {
        this(entityName, workflowFree, policyId, policyName, null, count);
    }
}
