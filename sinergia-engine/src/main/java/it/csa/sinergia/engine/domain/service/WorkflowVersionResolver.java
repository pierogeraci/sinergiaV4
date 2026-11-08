package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;

import java.util.List;
import java.util.Objects;

/** Il default governa solo la creazione; le istanze esistenti sono legate al proprio processo. */
final class WorkflowVersionResolver {
    private WorkflowVersionResolver() {}

    static SinergiaWorkflow forInstance(SinergiaEntity entity, String containerId, String processId) {
        if (containerId == null || containerId.isBlank() || processId == null || processId.isBlank()) {
            throw new IllegalArgumentException("Workflow instance identity is missing");
        }
        List<SinergiaWorkflow> matches = entity.getWorkflows() == null ? List.of()
                : entity.getWorkflows().stream()
                .filter(Objects::nonNull)
                .filter(w -> w.getProcess() != null
                        && containerId.equals(w.getProcess().getContainer())
                        && processId.equals(w.getProcess().getJbpmId()))
                .toList();
        if (matches.size() != 1) {
            // Nessun ripiego sul default: potrebbe assegnare nodi, policy o binding di un'altra versione.
            throw new IllegalArgumentException("Workflow configuration for the persisted process is missing or ambiguous");
        }
        return matches.get(0);
    }
}
