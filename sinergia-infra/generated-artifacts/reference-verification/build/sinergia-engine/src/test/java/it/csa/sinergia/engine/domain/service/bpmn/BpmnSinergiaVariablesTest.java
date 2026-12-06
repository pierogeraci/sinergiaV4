package it.csa.sinergia.engine.domain.service.bpmn;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BpmnSinergiaVariablesTest {

    private static String bpmn(String beforeProcess, String insideProcess) {
        return "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" id=\"d\" targetNamespace=\"http://x\">"
                + beforeProcess + "<bpmn2:process id=\"p\" isExecutable=\"true\">" + insideProcess
                + "<bpmn2:startEvent id=\"s\"/></bpmn2:process></bpmn2:definitions>";
    }

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    @Test
    void missingVariablesAreDeclaredBeforeTheFlowElements() {
        var result = BpmnSinergiaVariables.apply(bpmn("", ""));
        assertEquals(BpmnSinergiaVariables.NAMES, result.added());
        for (String name : BpmnSinergiaVariables.NAMES) {
            assertTrue(result.bpmn().contains("<bpmn2:property id=\"" + name + "\""), name);
            assertTrue(result.bpmn().contains("<bpmn2:itemDefinition id=\"_" + name + "Item\" structureRef=\"String\"/>"), name);
        }
        assertTrue(result.bpmn().indexOf("<bpmn2:property") < result.bpmn().indexOf("<bpmn2:startEvent"));
        assertTrue(result.bpmn().indexOf("<bpmn2:itemDefinition") < result.bpmn().indexOf("<bpmn2:process"));
    }

    @Test
    void existingVariablesKeepTheirTypeAndAreNeverDuplicated() {
        String input = bpmn("<bpmn2:itemDefinition id=\"_esitoItem\" structureRef=\"Integer\"/>",
                "<bpmn2:property id=\"esito\" itemSubjectRef=\"_esitoItem\" name=\"esito\"/>"
                        + "<bpmn2:property id=\"_x\" name=\"sinergiaItemId\"/>");
        var result = BpmnSinergiaVariables.apply(input);
        assertEquals(List.of("sinergiaEntityName", "sinergiaCollection", "sinergiaTenantId"), result.added());
        assertEquals(1, count(result.bpmn(), "id=\"esito\""));
        assertEquals(0, count(result.bpmn(), "<bpmn2:property id=\"sinergiaItemId\""));
        assertTrue(result.bpmn().contains("structureRef=\"Integer\""));
    }

    @Test
    void idempotentAndUntouchedWhenComplete() {
        String once = BpmnSinergiaVariables.apply(bpmn("", "")).bpmn();
        var twice = BpmnSinergiaVariables.apply(once);
        assertTrue(twice.added().isEmpty());
        assertSame(once, twice.bpmn());
    }

    @Test
    void itemDefinitionIdClashingWithAnotherElementGetsADifferentId() {
        var result = BpmnSinergiaVariables.apply(bpmn("<bpmn2:signal id=\"_esitoItem\" name=\"x\"/>", ""));
        assertTrue(result.bpmn().contains("id=\"_esitoItem2\""));
        assertEquals(1, count(result.bpmn(), "id=\"_esitoItem\""));
    }
}
