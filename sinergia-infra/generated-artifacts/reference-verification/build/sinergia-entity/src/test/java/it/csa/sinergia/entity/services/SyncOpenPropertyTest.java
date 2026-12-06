package it.csa.sinergia.entity.services;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SyncOpenPropertyTest {

    private static Map<String, Object> payload(Object open) {
        Map<String, Object> structureChild = new java.util.HashMap<>();
        structureChild.put("name", "figlio");
        structureChild.put("parentName", "gruppo");
        return Map.of("openPropertyName", open == null ? "" : open,
                "properties", List.of(Map.of("name", "titolo"), structureChild));
    }

    @Test
    void emptyMeansNoChoice() {
        assertNull(SyncServiceImpl.resolveOpenPropertyName("doc", payload("")));
    }

    @Test
    void topLevelFieldIsAccepted() {
        assertEquals("titolo", SyncServiceImpl.resolveOpenPropertyName("doc", payload("titolo")));
    }

    @Test
    void unknownFieldIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> SyncServiceImpl.resolveOpenPropertyName("doc", payload("assente")));
    }

    @Test
    void calculatedTableOnlyFieldCannotBecomeTheOpenLink() {
        assertThrows(IllegalArgumentException.class,
                () -> SyncServiceImpl.resolveOpenPropertyName("doc", Map.of(
                        "openPropertyName", "folders",
                        "properties", List.of(Map.of("name", "folders", "tableOnly", true)))));
    }

    @Test
    void structuredChildIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> SyncServiceImpl.resolveOpenPropertyName("doc", payload("figlio")));
    }
}
