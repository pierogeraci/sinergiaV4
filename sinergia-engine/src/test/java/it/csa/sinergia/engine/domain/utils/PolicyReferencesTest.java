package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.PolicyIdentity;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import it.csa.sinergia.engine.domain.model.SinergiaProcess;
import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Riferimenti alle policy conservati sugli item: l'id cambia a ogni modifica dei permessi, quindi
 * la policy corrente va ritrovata per chiave, nome o storico, senza mai indovinare.
 */
class PolicyReferencesTest {

    private static final String TENANT = "master";

    private static SinergiaPolicy policy(String name, String key) {
        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setId(new ObjectId());
        policy.setName(name);
        policy.setKey(key);
        return policy;
    }

    private static SinergiaEntity entity(SinergiaPolicy... policies) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName("folder");
        entity.setPolicies(new ArrayList<>(List.of(policies)));
        return entity;
    }

    private static PolicyReferences.HistoricalPolicyLookup noHistory() {
        return (name, id, tenant) -> Optional.empty();
    }

    @Test
    @DisplayName("l'id corrente vince su chiave e nome")
    void currentIdWins() {
        SinergiaPolicy a = policy("a", "ka");
        SinergiaPolicy b = policy("b", "kb");
        assertThat(PolicyReferences.resolve(entity(a, b), a.getId(), "kb", "b", TENANT, noHistory())).contains(a);
    }

    @Test
    @DisplayName("id ritirato: la chiave stabile ritrova la policy modificata")
    void retiredIdResolvedByKey() {
        SinergiaPolicy current = policy("policy_cartella", "chiave-1");
        SinergiaPolicy other = policy("altra", "chiave-2");
        assertThat(PolicyReferences.resolve(entity(current, other), new ObjectId(), "chiave-1", null, TENANT, noHistory()))
                .contains(current);
    }

    @Test
    @DisplayName("chiave presente ma assente: niente ricaduta sul nome (policy ricreata con lo stesso nome)")
    void keyIsAuthoritative() {
        SinergiaPolicy recreated = policy("policy_cartella", "chiave-nuova");
        assertThat(PolicyReferences.resolve(entity(recreated), new ObjectId(), "chiave-vecchia", "policy_cartella",
                TENANT, noHistory())).isEmpty();
    }

    @Test
    @DisplayName("policy legacy senza chiave: la chiave effettiva è l'id corrente")
    void legacyEffectiveKeyIsId() {
        SinergiaPolicy legacy = policy("p", null);
        assertThat(PolicyReferences.resolve(entity(legacy), new ObjectId(), legacy.getId().toHexString(), null,
                TENANT, noHistory())).contains(legacy);
    }

    @Test
    @DisplayName("id ritirato con nome: ricaduta sul nome")
    void retiredIdResolvedByName() {
        SinergiaPolicy current = policy("policy_cartella", null);
        assertThat(PolicyReferences.resolve(entity(current), new ObjectId(), null, "policy_cartella", TENANT, noHistory()))
                .contains(current);
    }

    @Test
    @DisplayName("solo id ritirato: il nome si ricava dalla versione storica, i permessi restano quelli correnti")
    void legacyIdOnlyResolvedThroughHistory() {
        SinergiaPolicy current = policy("policy_cartella", null);
        SinergiaPolicy other = policy("altra", null);
        ObjectId oldId = new ObjectId("6b0d632d4e1f422352d86e5b");
        AtomicInteger calls = new AtomicInteger();
        PolicyReferences.HistoricalPolicyLookup history = (name, id, tenant) -> {
            calls.incrementAndGet();
            assertThat(name).isEqualTo("folder");
            assertThat(tenant).isEqualTo(TENANT);
            return oldId.equals(id) ? Optional.of(new PolicyIdentity("policy_cartella", null)) : Optional.empty();
        };
        assertThat(PolicyReferences.resolve(entity(current, other), oldId, null, null, TENANT, history)).contains(current);
        assertThat(PolicyReferences.resolve(entity(current, other), new ObjectId(), null, null, TENANT, history)).isEmpty();
        assertThat(calls).hasValue(2);
    }

    @Test
    @DisplayName("lo storico si consulta solo per riferimenti con il solo id")
    void historyOnlyForIdOnlyReferences() {
        SinergiaPolicy current = policy("policy_cartella", null);
        PolicyReferences.HistoricalPolicyLookup failing = (name, id, tenant) -> {
            throw new AssertionError("storico non atteso");
        };
        assertThat(PolicyReferences.resolve(entity(current), new ObjectId(), null, "sconosciuta", TENANT, failing)).isEmpty();
        assertThat(PolicyReferences.resolve(entity(current), current.getId(), null, null, TENANT, failing)).contains(current);
    }

    @Test
    @DisplayName("storico con chiave: la chiave è autorevole")
    void historyWithKey() {
        SinergiaPolicy current = policy("rinominata?", "k1");
        PolicyReferences.HistoricalPolicyLookup history =
                (name, id, tenant) -> Optional.of(new PolicyIdentity("policy_cartella", "k1"));
        assertThat(PolicyReferences.resolve(entity(current), new ObjectId(), null, null, TENANT, history)).contains(current);
    }

    @Test
    @DisplayName("ambiguità o riferimento vuoto: nessuna policy, mai la prima o l'unica")
    void ambiguityAndEmptyDeny() {
        SinergiaPolicy a = policy("doppia", null);
        SinergiaPolicy b = policy("doppia", null);
        assertThat(PolicyReferences.resolve(entity(a, b), new ObjectId(), null, "doppia", TENANT, noHistory())).isEmpty();
        SinergiaPolicy only = policy("unica", null);
        assertThat(PolicyReferences.resolve(entity(only), null, null, null, TENANT, noHistory())).isEmpty();
        assertThat(PolicyReferences.resolve(null, only.getId(), null, null, TENANT, noHistory())).isEmpty();
    }

    @Test
    @DisplayName("normalize assegna la chiave effettiva e arricchisce i nodi con nome e chiave")
    void normalizeEnrichesNodes() {
        SinergiaPolicy legacy = policy("policy_cartella", null);
        SinergiaPolicy keyed = policy("altra", "k-altra");
        SinergiaNode first = new SinergiaNode();
        first.setPolicyId(legacy.getId());
        SinergiaNode second = new SinergiaNode();
        second.setPolicyId(keyed.getId());
        SinergiaNode orphan = new SinergiaNode();
        orphan.setPolicyId(new ObjectId());
        SinergiaProcess process = new SinergiaProcess();
        process.setNodes(new ArrayList<>(List.of(first, second, orphan)));
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setProcess(process);
        SinergiaEntity entity = entity(legacy, keyed);
        entity.setWorkflows(new ArrayList<>(List.of(workflow)));

        PolicyReferences.normalize(entity);

        assertThat(legacy.getKey()).isEqualTo(legacy.getId().toHexString());
        assertThat(keyed.getKey()).isEqualTo("k-altra");
        assertThat(first.getPolicyName()).isEqualTo("policy_cartella");
        assertThat(first.getPolicyKey()).isEqualTo(legacy.getId().toHexString());
        assertThat(second.getPolicyKey()).isEqualTo("k-altra");
        assertThat(orphan.getPolicyName()).isNull();
        assertThat(orphan.getPolicyKey()).isNull();
    }

    @Test
    @DisplayName("preserveKeys riprende la chiave persistita per id o per nome, senza sovrascrivere")
    void preserveKeys() {
        SinergiaPolicy persistedA = policy("a", "ka");
        SinergiaPolicy persistedLegacy = policy("b", null);
        SinergiaPolicy incomingA = policy("a", null);
        incomingA.setId(persistedA.getId());
        SinergiaPolicy incomingB = policy("b", null);
        SinergiaPolicy incomingWithKey = policy("a", "gia-presente");
        SinergiaPolicy incomingNew = policy("nuova", null);

        PolicyReferences.preserveKeys(List.of(incomingA, incomingB, incomingWithKey, incomingNew),
                List.of(persistedA, persistedLegacy));

        assertThat(incomingA.getKey()).isEqualTo("ka");
        assertThat(incomingB.getKey()).isEqualTo(persistedLegacy.getId().toHexString());
        assertThat(incomingWithKey.getKey()).isEqualTo("gia-presente");
        assertThat(incomingNew.getKey()).isNull();
    }

    @Test
    @DisplayName("riferimento con il solo id uguale alla chiave di una policy corrente: risolto senza storico")
    void idOnlyMatchingCurrentKey() {
        ObjectId originalId = new ObjectId();
        SinergiaPolicy current = policy("plStart", originalId.toHexString());
        SinergiaPolicy other = policy("altra", new ObjectId().toHexString());
        PolicyReferences.HistoricalPolicyLookup failing = (name, id, tenant) -> {
            throw new AssertionError("storico non atteso");
        };
        assertThat(PolicyReferences.resolve(entity(current, other), originalId, null, null, TENANT, failing)).contains(current);
    }

    @Test
    @DisplayName("storico: copie senza chiave e copie con la stessa chiave sono la stessa policy")
    void historicalCopiesWithAndWithoutKeyConsolidate() {
        List<PolicyIdentity> copies = List.of(
                new PolicyIdentity("plStart", null),
                new PolicyIdentity("plStart", "k1"),
                new PolicyIdentity("plStart", null),
                new PolicyIdentity("plStart", "k1"));
        assertThat(PolicyReferences.consolidateHistorical(copies)).contains(new PolicyIdentity("plStart", "k1"));
        assertThat(PolicyReferences.consolidateHistorical(List.of(new PolicyIdentity("plStart", null))))
                .contains(new PolicyIdentity("plStart", null));
    }

    @Test
    @DisplayName("storico: chiavi valorizzate diverse o nomi diversi restano un conflitto (negato)")
    void historicalRealConflictsDeny() {
        assertThat(PolicyReferences.consolidateHistorical(List.of(
                new PolicyIdentity("plStart", "k1"), new PolicyIdentity("plStart", "k2")))).isEmpty();
        assertThat(PolicyReferences.consolidateHistorical(List.of(
                new PolicyIdentity("plStart", null), new PolicyIdentity("plEnd", null)))).isEmpty();
        assertThat(PolicyReferences.consolidateHistorical(List.of(
                new PolicyIdentity("plStart", "k1"), new PolicyIdentity("plEnd", "k1")))).isEmpty();
        assertThat(PolicyReferences.consolidateHistorical(List.of())).isEmpty();
    }

    @Test
    @DisplayName("storico consolidato con chiave: policy ricreata con lo stesso nome ma chiave nuova resta negata")
    void consolidatedKeyNotMatchingRecreatedPolicy() {
        SinergiaPolicy recreated = policy("plStart", new ObjectId().toHexString());
        PolicyIdentity identity = PolicyReferences.consolidateHistorical(List.of(
                new PolicyIdentity("plStart", null), new PolicyIdentity("plStart", "chiave-vecchia"))).orElseThrow();
        PolicyReferences.HistoricalPolicyLookup history = (name, id, tenant) -> Optional.of(identity);
        assertThat(PolicyReferences.resolve(entity(recreated), new ObjectId(), null, null, TENANT, history)).isEmpty();
    }
}
