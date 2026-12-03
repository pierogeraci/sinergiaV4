package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.WorkflowInUseException;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaDataBinding;
import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.domain.model.SinergiaProcess;
import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;

import java.util.List;
import java.util.Objects;

/**
 * Il salvataggio aggregato dell'entità non deve aggirare le verifiche del CRUD workflow.
 *
 * <p>Il confronto considera solo la configurazione che l'utente può cambiare (identità, processo,
 * passi con policy e regola collegate, binding). Le informazioni che il server ricalcola a ogni
 * lettura (nome e chiave della policy, nome della regola) e i dati di audit sono esclusi: il
 * payload dell'Admin non li trasporta tutti e un confronto completo segnalerebbe sempre una
 * modifica inesistente.
 */
public final class WorkflowConfigurationIntegrity {
    private WorkflowConfigurationIntegrity() {}

    public static void requireUnchanged(List<SinergiaWorkflow> persisted, List<SinergiaWorkflow> requested) {
        List<SinergiaWorkflow> before = persisted == null ? List.of() : persisted;
        List<SinergiaWorkflow> after = requested == null ? List.of() : requested;
        boolean same = before.size() == after.size() && before.stream().allMatch(old ->
                old != null && after.stream().filter(w -> sameWorkflow(old, w)).count() == 1);
        if (!same) {
            throw new WorkflowInUseException("Modificare i workflow dalle rispettive schede, "
                    + "dove viene verificato l'utilizzo da parte delle pratiche aperte.",
                    "WORKFLOW_DEDICATED_ENDPOINT_REQUIRED");
        }
    }

    private static boolean sameWorkflow(SinergiaWorkflow old, SinergiaWorkflow w) {
        return w != null
                && Objects.equals(old.getId(), w.getId())
                && Objects.equals(old.getName(), w.getName())
                && Objects.equals(old.getLabel(), w.getLabel())
                && sameProcess(old.getProcess(), w.getProcess())
                && Objects.equals(bindings(old.getDataBindings()), bindings(w.getDataBindings()));
    }

    private static boolean sameProcess(SinergiaProcess old, SinergiaProcess p) {
        if (old == null || p == null) {
            return old == p;
        }
        if (!Objects.equals(old.getId(), p.getId())
                || !Objects.equals(old.getContainer(), p.getContainer())
                || !Objects.equals(old.getJbpmId(), p.getJbpmId())) {
            return false;
        }
        List<SinergiaNode> before = nodes(old.getNodes());
        List<SinergiaNode> after = nodes(p.getNodes());
        return before.size() == after.size() && before.stream().allMatch(node ->
                node != null && after.stream().filter(n -> sameNode(node, n)).count() == 1);
    }

    /** Nome/chiave della policy e nome della regola sono ricalcolati dal server: non contano. */
    private static boolean sameNode(SinergiaNode old, SinergiaNode n) {
        return n != null
                && Objects.equals(old.getId(), n.getId())
                && Objects.equals(old.getJbpmId(), n.getJbpmId())
                && Objects.equals(old.getUniqueId(), n.getUniqueId())
                && Objects.equals(old.getType(), n.getType())
                && Objects.equals(old.getPolicyId(), n.getPolicyId())
                && Objects.equals(old.getRuleId(), n.getRuleId())
                && sameLabel(old.getLabel(), n.getLabel());
    }

    private static boolean sameLabel(Multilingual a, Multilingual b) {
        return Objects.equals(text(a == null ? null : a.getIt()), text(b == null ? null : b.getIt()))
                && Objects.equals(text(a == null ? null : a.getEn()), text(b == null ? null : b.getEn()));
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static List<SinergiaNode> nodes(List<SinergiaNode> nodes) {
        return nodes == null ? List.of() : nodes;
    }

    private static List<SinergiaDataBinding> bindings(List<SinergiaDataBinding> bindings) {
        return bindings == null ? List.of() : bindings;
    }
}
