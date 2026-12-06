package it.csa.sinergia.engine.application.outputport;

import java.util.Collection;

/** Verifica d'integrità senza filtri ACE né esclusione delle pratiche cancellate logicamente. */
public interface WorkflowItemUsagePort {
    boolean hasOpenItems(String tenantId, String entityName, String containerId, String processId);

    /** Come hasOpenItems, escludendo soltanto le pratiche senza alcun riepilogo o ID di istanza. */
    boolean hasStartedOpenItems(String tenantId, String entityName, String containerId, String processId);

    /**
     * Vero se almeno una pratica dell'entità (con questo container e processo) è legata a una delle istanze
     * di processo indicate. KIE non conosce l'entità: il legame passa dal riepilogo del task della pratica.
     */
    boolean referencesProcessInstances(String tenantId, String entityName, String containerId, String processId,
                                       Collection<Long> processInstanceIds);
}
