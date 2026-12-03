package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.WorkflowInUseException;
import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class WorkflowConfigurationIntegrityTest {
    @Test
    void bulk_entity_save_cannot_remove_or_replace_workflows_but_can_change_default() {
        SinergiaWorkflow old = new SinergiaWorkflow();
        old.setId(new ObjectId());
        old.setProcess(new SinergiaProcess("unique-container", new ObjectId(), "process", List.of()));
        SinergiaWorkflow copy = new SinergiaWorkflow();
        copy.setId(old.getId());
        copy.setProcess(old.getProcess());
        // Audit and entity-version enrichment are server-owned, not runtime configuration.
        copy.setCreationUser("not-used");
        WorkflowConfigurationIntegrity.requireUnchanged(List.of(old), List.of(copy));
        assertThatThrownBy(() -> WorkflowConfigurationIntegrity.requireUnchanged(List.of(old), List.of()))
                .isInstanceOf(WorkflowInUseException.class);
        copy.setProcess(new SinergiaProcess("replacement", new ObjectId(), "process", List.of()));
        assertThatThrownBy(() -> WorkflowConfigurationIntegrity.requireUnchanged(List.of(old), List.of(copy)))
                .isInstanceOf(WorkflowInUseException.class);
    }

    @Test
    void server_derived_node_data_does_not_count_as_a_workflow_change() {
        ObjectId policyId = new ObjectId();
        ObjectId nodeId = new ObjectId();
        // Entità letta dal database: i nodi sono arricchiti con nome e chiave della policy.
        SinergiaNode stored = node(nodeId, policyId);
        stored.setPolicyName("plUpdate");
        stored.setPolicyKey(policyId.toHexString());
        stored.setRuleName("ruleName");
        stored.setLabel(new Multilingual("", ""));
        SinergiaWorkflow persisted = workflow(new ObjectId(), stored);

        // Payload dell'Admin: la chiave della policy non viaggia, l'etichetta vuota arriva nulla.
        SinergiaNode received = node(nodeId, policyId);
        received.setPolicyName("plUpdate");
        received.setLabel(new Multilingual(null, null));
        SinergiaWorkflow request = workflow(persisted.getId(), received);
        request.setDataBindings(null);
        request.setModificationUser("someone-else");

        assertThatCode(() -> WorkflowConfigurationIntegrity.requireUnchanged(List.of(persisted), List.of(request)))
                .doesNotThrowAnyException();
    }

    @Test
    void real_node_changes_are_still_rejected() {
        ObjectId policyId = new ObjectId();
        ObjectId nodeId = new ObjectId();
        SinergiaWorkflow persisted = workflow(new ObjectId(), node(nodeId, policyId));

        SinergiaWorkflow otherPolicy = workflow(persisted.getId(), node(nodeId, new ObjectId()));
        assertThatThrownBy(() -> WorkflowConfigurationIntegrity.requireUnchanged(List.of(persisted), List.of(otherPolicy)))
                .isInstanceOf(WorkflowInUseException.class);

        SinergiaWorkflow withoutNodes = workflow(persisted.getId());
        assertThatThrownBy(() -> WorkflowConfigurationIntegrity.requireUnchanged(List.of(persisted), List.of(withoutNodes)))
                .isInstanceOf(WorkflowInUseException.class);

        SinergiaNode ruleChanged = node(nodeId, policyId);
        ruleChanged.setRuleId(new ObjectId());
        SinergiaWorkflow otherRule = workflow(persisted.getId(), ruleChanged);
        assertThatThrownBy(() -> WorkflowConfigurationIntegrity.requireUnchanged(List.of(persisted), List.of(otherRule)))
                .isInstanceOf(WorkflowInUseException.class);

        SinergiaWorkflow otherBindings = workflow(persisted.getId(), node(nodeId, policyId));
        otherBindings.setDataBindings(List.of(new SinergiaDataBinding("amount", "importo")));
        assertThatThrownBy(() -> WorkflowConfigurationIntegrity.requireUnchanged(List.of(persisted), List.of(otherBindings)))
                .isInstanceOf(WorkflowInUseException.class);
    }

    private static SinergiaNode node(ObjectId id, ObjectId policyId) {
        SinergiaNode node = new SinergiaNode();
        node.setId(id);
        node.setJbpmId(1);
        node.setUniqueId("_node");
        node.setType("HumanTaskNode");
        node.setPolicyId(policyId);
        return node;
    }

    private static SinergiaWorkflow workflow(ObjectId id, SinergiaNode... nodes) {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(id);
        workflow.setName("wf");
        workflow.setLabel("wf");
        workflow.setProcess(new SinergiaProcess("container", new ObjectId("6b06cbca2b9f4e5a2a1ec975"),
                "process", List.of(nodes)));
        workflow.setDataBindings(List.of());
        return workflow;
    }
}
