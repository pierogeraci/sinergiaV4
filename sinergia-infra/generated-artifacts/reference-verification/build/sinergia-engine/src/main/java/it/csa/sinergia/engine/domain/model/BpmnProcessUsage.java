package it.csa.sinergia.engine.domain.model;

import java.util.List;

/**
 * Uso di una versione pubblicata: workflow di entità correnti che puntano al suo container e istanze KIE
 * attive o sospese. La versione si può ritirare solo se entrambi sono vuoti.
 */
public record BpmnProcessUsage(
        String containerId,
        boolean containerPresent,
        long activeInstances,
        List<EntityWorkflowReference> entityWorkflows) {

    /** Workflow configurato su una versione corrente di un'entità. */
    public record EntityWorkflowReference(String entityId, String entityName, String entityLabel, String workflowName) {
    }

    public BpmnProcessUsage {
        entityWorkflows = entityWorkflows == null ? List.of() : List.copyOf(entityWorkflows);
    }

    public boolean unpublishable() {
        return entityWorkflows.isEmpty() && activeInstances == 0;
    }
}
