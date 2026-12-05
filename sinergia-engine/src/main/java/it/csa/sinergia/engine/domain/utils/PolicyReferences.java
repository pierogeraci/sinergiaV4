package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.PolicyIdentity;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import org.bson.types.ObjectId;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Riferimenti alle policy salvati nei nodi di workflow e nei riepiloghi delle istanze.
 *
 * <p>L'id di una policy cambia a ogni modifica (versionamento), il nome no e la chiave stabile
 * nemmeno. Gli item conservano la fotografia del riferimento al momento dell'ultimo passo del
 * workflow: questa classe la riconduce alla policy <em>corrente</em> della stessa entità.
 * I permessi applicati sono sempre quelli correnti; in assenza di corrispondenza univoca
 * l'esito è vuoto e il chiamante nega l'accesso.</p>
 */
public final class PolicyReferences {

    /** Ricerca della policy in una versione storica (anche chiusa) della stessa entità. */
    @FunctionalInterface
    public interface HistoricalPolicyLookup {
        Optional<PolicyIdentity> find(String entityName, ObjectId policyId, String tenantId);
    }

    private PolicyReferences() {
    }

    /**
     * Policy corrente indicata dal riferimento. Ordine: id corrente, chiave stabile (autorevole:
     * se presente e non trovata non si ricade sul nome, così una policy eliminata e ricreata con
     * lo stesso nome non eredita gli item della precedente), nome; per i soli riferimenti legacy
     * con il solo id, il nome o la chiave ricavati dalla versione storica che conteneva quell'id.
     */
    public static Optional<SinergiaPolicy> resolve(SinergiaEntity entity, ObjectId policyId, String policyKey,
                                                   String policyName, String tenantId, HistoricalPolicyLookup history) {
        if (entity == null) {
            return Optional.empty();
        }
        List<SinergiaPolicy> policies = entity.getPolicies() != null ? entity.getPolicies() : List.of();
        Optional<SinergiaPolicy> current = resolveAmong(policies, policyId, policyKey, policyName);
        if (current.isPresent() || policyId == null || !isBlank(policyKey) || !isBlank(policyName)) {
            return current;
        }
        // La chiave stabile nasce dal primo id della policy: un riferimento con il solo id che
        // coincide con la chiave di una policy corrente indica proprio quella (gli ObjectId sono
        // univoci), senza bisogno dello storico.
        Optional<SinergiaPolicy> byOriginalId = single(policies.stream()
                .filter(Objects::nonNull)
                .filter(policy -> !isBlank(policy.getKey()) && policy.getKey().equals(policyId.toHexString()))
                .toList());
        if (byOriginalId.isPresent() || history == null || isBlank(entity.getEntityName())) {
            return byOriginalId;
        }
        return history.find(entity.getEntityName(), policyId, tenantId)
                .flatMap(identity -> resolveAmong(policies, null, identity.key(), identity.name()));
    }

    /**
     * Identità unica ricavata dalle copie storiche di uno stesso id di policy. Le copie salvate
     * prima dell'introduzione delle chiavi non hanno la chiave: è un metadato mancante, non una
     * policy diversa. Esito: il nome comune e l'unica chiave valorizzata (o nessuna). Nomi
     * diversi o più chiavi valorizzate diverse sono un conflitto reale: nessuna identità.
     */
    public static Optional<PolicyIdentity> consolidateHistorical(Collection<PolicyIdentity> copies) {
        if (copies == null) {
            return Optional.empty();
        }
        Set<String> names = new LinkedHashSet<>();
        Set<String> keys = new LinkedHashSet<>();
        for (PolicyIdentity copy : copies) {
            if (copy == null || isBlank(copy.name())) {
                continue;
            }
            names.add(copy.name());
            if (!isBlank(copy.key())) {
                keys.add(copy.key());
            }
        }
        if (names.size() != 1 || keys.size() > 1) {
            return Optional.empty();
        }
        return Optional.of(new PolicyIdentity(names.iterator().next(), keys.isEmpty() ? null : keys.iterator().next()));
    }

    /** Risoluzione fra le policy indicate, senza storico. Ambiguità = nessun risultato. */
    public static Optional<SinergiaPolicy> resolveAmong(List<SinergiaPolicy> policies, ObjectId policyId,
                                                        String policyKey, String policyName) {
        if (policies == null || policies.isEmpty()) {
            return Optional.empty();
        }
        if (policyId != null) {
            List<SinergiaPolicy> byId = policies.stream()
                    .filter(Objects::nonNull)
                    .filter(policy -> policyId.equals(policy.getId()))
                    .toList();
            if (byId.size() == 1) {
                return Optional.of(byId.get(0));
            }
        }
        if (!isBlank(policyKey)) {
            return single(policies.stream()
                    .filter(Objects::nonNull)
                    .filter(policy -> policyKey.equals(policy.effectiveKey()))
                    .toList());
        }
        if (!isBlank(policyName)) {
            return single(policies.stream()
                    .filter(Objects::nonNull)
                    .filter(policy -> policyName.equals(policy.getName()))
                    .toList());
        }
        return Optional.empty();
    }

    /**
     * Allinea in memoria una definizione: le policy senza chiave ricevono quella effettiva (id
     * corrente) e i nodi di workflow che puntano a una policy dell'entità ricevono nome e chiave,
     * così ogni fotografia scritta sugli item resta risolvibile dopo una modifica della policy.
     */
    public static void normalize(SinergiaEntity entity) {
        if (entity == null || entity.getPolicies() == null) {
            return;
        }
        entity.getPolicies().stream()
                .filter(Objects::nonNull)
                .filter(policy -> isBlank(policy.getKey()))
                .forEach(policy -> policy.setKey(policy.effectiveKey()));
        if (entity.getWorkflows() == null) {
            return;
        }
        entity.getWorkflows().stream()
                .filter(Objects::nonNull)
                .filter(workflow -> workflow.getProcess() != null && workflow.getProcess().getNodes() != null)
                .flatMap(workflow -> workflow.getProcess().getNodes().stream())
                .filter(Objects::nonNull)
                .forEach(node -> enrichNode(node, entity.getPolicies()));
    }

    /**
     * Le policy arrivate senza chiave (per esempio dal salvataggio dell'intera entità) riprendono
     * quella della policy persistita con lo stesso id o, in mancanza, con lo stesso nome (unico
     * nell'entità e immutabile).
     */
    public static void preserveKeys(List<SinergiaPolicy> policies, List<SinergiaPolicy> persisted) {
        if (policies == null || persisted == null || persisted.isEmpty()) {
            return;
        }
        for (SinergiaPolicy policy : policies) {
            if (policy == null || !isBlank(policy.getKey())) {
                continue;
            }
            Optional<SinergiaPolicy> previous = resolveAmong(persisted, policy.getId(), null, null)
                    .or(() -> isBlank(policy.getName()) ? Optional.empty()
                            : resolveAmong(persisted, null, null, policy.getName()));
            previous.map(SinergiaPolicy::effectiveKey).ifPresent(policy::setKey);
        }
    }

    private static void enrichNode(SinergiaNode node, List<SinergiaPolicy> policies) {
        if (node.getPolicyId() == null) {
            return;
        }
        resolveAmong(policies, node.getPolicyId(), null, null).ifPresent(policy -> {
            node.setPolicyName(policy.getName());
            node.setPolicyKey(policy.effectiveKey());
        });
    }

    private static Optional<SinergiaPolicy> single(List<SinergiaPolicy> matches) {
        return matches.size() == 1 ? Optional.of(matches.get(0)) : Optional.empty();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
