package it.csa.sinergia.engine.application.outputport;

/** Verifica d'integrità senza filtri ACE né esclusione delle pratiche cancellate logicamente. */
public interface WorkflowItemUsagePort {
    boolean hasOpenItems(String tenantId, String entityName, String containerId, String processId);
}
