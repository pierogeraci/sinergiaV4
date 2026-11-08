package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.WorkflowInUseException;
import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;

import java.util.List;
import java.util.Objects;

/** Il salvataggio aggregato dell'entità non deve aggirare le verifiche del CRUD workflow. */
public final class WorkflowConfigurationIntegrity {
    private WorkflowConfigurationIntegrity() {}

    public static void requireUnchanged(List<SinergiaWorkflow> persisted, List<SinergiaWorkflow> requested) {
        List<SinergiaWorkflow> before = persisted == null ? List.of() : persisted;
        List<SinergiaWorkflow> after = requested == null ? List.of() : requested;
        boolean same = before.size() == after.size() && before.stream().allMatch(old ->
                old != null && after.stream().filter(w -> w != null
                        && Objects.equals(old.getId(), w.getId())
                        && Objects.equals(old.getName(), w.getName())
                        && Objects.equals(old.getLabel(), w.getLabel())
                        && Objects.equals(old.getProcess(), w.getProcess())
                        && Objects.equals(old.getDataBindings(), w.getDataBindings())).count() == 1);
        if (!same) {
            throw new WorkflowInUseException("Modificare i workflow dalle rispettive schede, "
                    + "dove viene verificato l'utilizzo da parte delle pratiche aperte.",
                    "WORKFLOW_DEDICATED_ENDPOINT_REQUIRED");
        }
    }
}
