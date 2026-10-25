package it.csa.sinergia.engine.application.outputport;

import it.csa.sinergia.engine.domain.model.BpmnProcessUsage.EntityWorkflowReference;

import java.util.List;

/** Riferimenti delle configurazioni di Sinergia ai container dei processi BPMN. */
public interface BpmnProcessUsagePort {

    /**
     * Workflow delle versioni correnti delle entità (non ritirate) che usano il container. Le versioni
     * storiche delle entità non contano: nessun item nuovo può avviare un workflow da una versione ritirata,
     * e le istanze già avviate sono controllate su KIE.
     */
    List<EntityWorkflowReference> findCurrentEntityWorkflows(String databaseName, String containerId);
}
