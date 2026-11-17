package it.csa.sinergia.engine.infrastructure.workflow;

import org.junit.jupiter.api.Test;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.instance.NodeInstance;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Nello storico KIE {@code NodeInstance.nodeId} è lo UniqueId BPMN (testo), mentre
 * {@code NodeDefinition.id} è un Long interno: l'End raggiunto va collegato per uniqueId.
 */
class EndNodeDefinitionMatchTest {

    private static NodeDefinition definition(long id, String uniqueId, String name, String type) {
        return NodeDefinition.builder().id(id).uniqueId(uniqueId).name(name).type(type).build();
    }

    private static NodeInstance reached(String nodeId, String name, String type) {
        return NodeInstance.builder().nodeId(nodeId).name(name).nodeType(type).build();
    }

    private final List<NodeDefinition> nodes = List.of(
            definition(1L, "_start", "Start", "StartNode"),
            definition(2L, "_review", "Revisione", "HumanTaskNode"),
            definition(3L, "_end_ok", "Approvato", "EndNode"),
            definition(4L, "_end_ko", "Respinto", "EndNode"));

    @Test
    void matchesTheTextualNodeIdAgainstTheUniqueIdNotTheNumericId() {
        assertThat(JbpmWorkflowEngine.matchEndDefinition(reached("_end_ko", "", "EndNode"), nodes, 33L))
                .map(NodeDefinition::getId).contains(4L);
        // Un nodeId uguale in forma testuale all'id numerico non deve selezionare quel nodo.
        assertThat(JbpmWorkflowEngine.matchEndDefinition(reached("3", "", "EndNode"), nodes, 33L)).isEmpty();
    }

    @Test
    void distinctEndsResolveToDistinctDefinitions() {
        assertThat(JbpmWorkflowEngine.matchEndDefinition(reached("_end_ok", "Approvato", "EndNode"), nodes, 33L))
                .map(NodeDefinition::getUniqueId).contains("_end_ok");
        assertThat(JbpmWorkflowEngine.matchEndDefinition(reached("_end_ko", "Respinto", "EndNode"), nodes, 33L))
                .map(NodeDefinition::getUniqueId).contains("_end_ko");
    }

    @Test
    void nameAndTypeFallbackOnlyWhenUnambiguous() {
        assertThat(JbpmWorkflowEngine.matchEndDefinition(reached(null, "Respinto", "EndNode"), nodes, 33L))
                .map(NodeDefinition::getUniqueId).contains("_end_ko");

        List<NodeDefinition> unnamedEnds = List.of(
                definition(3L, "_end_ok", "", "EndNode"),
                definition(4L, "_end_ko", "", "EndNode"));
        assertThat(JbpmWorkflowEngine.matchEndDefinition(reached(null, "", "EndNode"), unnamedEnds, 33L)).isEmpty();

        List<NodeDefinition> sameName = List.of(
                definition(3L, "_end_ok", "Fine", "EndNode"),
                definition(4L, "_end_ko", "Fine", "EndNode"));
        assertThat(JbpmWorkflowEngine.matchEndDefinition(reached(null, "Fine", "EndNode"), sameName, 33L)).isEmpty();
    }

    @Test
    void duplicatedUniqueIdIsNeverChosen() {
        List<NodeDefinition> duplicated = List.of(
                definition(3L, "_end", "A", "EndNode"),
                definition(4L, "_end", "B", "EndNode"));
        assertThat(JbpmWorkflowEngine.matchEndDefinition(reached("_end", "A", "EndNode"), duplicated, 33L)).isEmpty();
    }
}
