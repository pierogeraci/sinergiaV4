package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La policy di un item chiuso è quella del nodo End, mai quella dell'ultimo task umano.
 */
class EndNodePolicyResolutionTest {

    private static final ObjectId TASK_POLICY = new ObjectId("000000000000000000000001");
    private static final ObjectId END_POLICY = new ObjectId("000000000000000000000002");
    private static final ObjectId OTHER_END_POLICY = new ObjectId("000000000000000000000003");

    private static SinergiaNode node(String uniqueId, String type, ObjectId policyId, String policyName) {
        SinergiaNode n = new SinergiaNode();
        n.setUniqueId(uniqueId);
        n.setType(type);
        n.setLabel(new Multilingual(uniqueId, uniqueId));
        n.setPolicyId(policyId);
        n.setPolicyName(policyName);
        return n;
    }

    private static TaskSummaryDocument lastTaskSummary() {
        TaskSummaryDocument doc = new TaskSummaryDocument();
        doc.setTaskId(7L);
        SinergiaNodeDocument taskNode = new SinergiaNodeDocument();
        taskNode.setPolicyId(TASK_POLICY);
        taskNode.setPolicyName("policy-task");
        taskNode.setType("HumanTaskNode");
        doc.setZoonWorkflowNode(taskNode);
        return doc;
    }

    @Test
    void reachedEndNodeProvidesItsOwnPolicy() {
        List<SinergiaNode> nodes = List.of(
                node("start", "StartNode", null, null),
                node("task", "HumanTaskNode", TASK_POLICY, "policy-task"),
                node("end", "EndNode", END_POLICY, "policy-end"));

        Optional<SinergiaNode> resolved = SinergiaWorkflowService.resolveTerminalPolicyNode(nodes, true, "end");

        assertThat(resolved).isPresent();
        assertThat(resolved.get().getPolicyId()).isEqualTo(END_POLICY);
    }

    @Test
    void multipleEndsKeepTheirOwnPolicies() {
        List<SinergiaNode> nodes = List.of(
                node("task", "HumanTaskNode", TASK_POLICY, "policy-task"),
                node("endApproved", "EndNode", END_POLICY, "policy-approved"),
                node("endRejected", "EndNode", OTHER_END_POLICY, "policy-rejected"));

        assertThat(SinergiaWorkflowService.resolveTerminalPolicyNode(nodes, true, "endApproved"))
                .map(SinergiaNode::getPolicyId).contains(END_POLICY);
        assertThat(SinergiaWorkflowService.resolveTerminalPolicyNode(nodes, true, "endRejected"))
                .map(SinergiaNode::getPolicyId).contains(OTHER_END_POLICY);
    }

    @Test
    void endCardKeepsTheReachedEndIdentifiersFromHistoryWhenDefinitionIsMissing() {
        TaskSummaryDocument card = lastTaskSummary();
        org.kie.server.api.model.instance.NodeInstance reached = org.kie.server.api.model.instance.NodeInstance.builder()
                .nodeId("_end_approved").name("Approvato").nodeType("EndNode").build();
        SinergiaNodeDocument endPolicy = new SinergiaNodeDocument();
        endPolicy.setPolicyId(END_POLICY);

        card.asEndCard(card, "Completed", reached, null, "profile", endPolicy);

        assertThat(card.getName()).isEqualTo("Approvato");
        assertThat(card.getZoonWorkflowNode().getUniqueId()).isEqualTo("_end_approved");
        assertThat(card.getZoonWorkflowNode().getLabel()).isEqualTo("Approvato");
        assertThat(card.getZoonWorkflowNode().getPolicyId()).isEqualTo(END_POLICY);
    }

    @Test
    void completedWithUnresolvedEndNodeHasNoPolicy() {
        List<SinergiaNode> nodes = List.of(node("end", "EndNode", END_POLICY, "policy-end"));

        assertThat(SinergiaWorkflowService.resolveTerminalPolicyNode(nodes, true, null)).isEmpty();
        assertThat(SinergiaWorkflowService.resolveTerminalPolicyNode(nodes, true, " ")).isEmpty();
        assertThat(SinergiaWorkflowService.resolveTerminalPolicyNode(nodes, true, "unknown")).isEmpty();
    }

    @Test
    void abortedUsesTheSharedPolicyOfConfiguredEndNodes() {
        List<SinergiaNode> nodes = List.of(
                node("task", "HumanTaskNode", TASK_POLICY, "policy-task"),
                node("endA", "EndNode", END_POLICY, "policy-end"),
                node("endB", "EndNode", END_POLICY, "policy-end"));

        Optional<SinergiaNode> resolved = SinergiaWorkflowService.resolveTerminalPolicyNode(nodes, false, null);

        assertThat(resolved).isPresent();
        assertThat(resolved.get().getPolicyId()).isEqualTo(END_POLICY);
    }

    @Test
    void abortedWithAmbiguousOrMissingEndPoliciesHasNoPolicy() {
        List<SinergiaNode> different = List.of(
                node("endA", "EndNode", END_POLICY, "a"),
                node("endB", "EndNode", OTHER_END_POLICY, "b"));
        List<SinergiaNode> missing = List.of(
                node("endA", "EndNode", END_POLICY, "a"),
                node("endB", "EndNode", null, null));
        List<SinergiaNode> noEnd = List.of(node("task", "HumanTaskNode", TASK_POLICY, "policy-task"));

        assertThat(SinergiaWorkflowService.resolveTerminalPolicyNode(different, false, null)).isEmpty();
        assertThat(SinergiaWorkflowService.resolveTerminalPolicyNode(missing, false, null)).isEmpty();
        assertThat(SinergiaWorkflowService.resolveTerminalPolicyNode(noEnd, false, null)).isEmpty();
    }

    @Test
    void endCardCarriesEndPolicyNotTheLastTaskPolicy() {
        TaskSummaryDocument card = lastTaskSummary();
        SinergiaNodeDocument endPolicy = new SinergiaNodeDocument();
        endPolicy.setPolicyId(END_POLICY);
        endPolicy.setPolicyName("policy-end");

        card.asEndCard(card, "Completed", null, null, "profile", endPolicy);

        assertThat(TaskSummaryDocument.isEndCard(card)).isTrue();
        assertThat(card.getZoonWorkflowNode().getPolicyId()).isEqualTo(END_POLICY);
        assertThat(card.getZoonWorkflowNode().getPolicyName()).isEqualTo("policy-end");
        assertThat(card.getZoonWorkflowNode().getType()).isEqualTo("EndNode");
    }

    @Test
    void endCardWithoutPolicyNodeDoesNotInheritTheLastTaskPolicy() {
        TaskSummaryDocument card = lastTaskSummary();

        card.asEndCard(card, "Completed", null, null, "profile", null);

        assertThat(card.getZoonWorkflowNode().getPolicyId()).isNull();
        assertThat(card.getZoonWorkflowNode().getPolicyName()).isNull();
    }

    @Test
    void abortedCardIsMarkedAsEndCardAndRegularTaskIsNot() {
        TaskSummaryDocument card = lastTaskSummary();
        assertThat(TaskSummaryDocument.isEndCard(card)).isFalse();
        assertThat(TaskSummaryDocument.isEndCard(null)).isFalse();

        card.asEndCard(card, "Aborted", null, null, "profile", null);

        assertThat(TaskSummaryDocument.isEndCard(card)).isTrue();
        assertThat(card.getStatus()).isEqualTo("Aborted");
        assertThat(card.getZoonWorkflowNode().getType()).isEqualTo("ProcessAbort");
    }
}
