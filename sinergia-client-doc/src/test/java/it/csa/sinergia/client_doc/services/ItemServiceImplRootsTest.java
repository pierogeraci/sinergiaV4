package it.csa.sinergia.client_doc.services;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ItemServiceImplRootsTest {
    @Test
    void keepsOnlyFolderEntitiesInCatalogOrderWithoutDuplicates() {
        Object catalog = List.of(
                Map.of("key", "Documento", "sinergiaFolder", false),
                Map.of("key", "Progetto", "sinergiaFolder", true),
                Map.of("key", "Legacy"),
                Map.of("key", "Archivio", "sinergiaFolder", true),
                Map.of("key", "Progetto", "sinergiaFolder", true));
        assertEquals(List.of("Progetto", "Archivio"), ItemServiceImpl.folderEntityNames(catalog));
    }

    @Test
    void rejectsUnexpectedCatalogShapes() {
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderEntityNames(null));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderEntityNames(Map.of()));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderEntityNames(List.of("x")));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderEntityNames(
                List.of(Map.of("key", "A", "sinergiaFolder", "true"))));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderEntityNames(
                List.of(Map.of("sinergiaFolder", true))));
    }

    @Test
    void mergesRootsSkippingLeavesAndDuplicates() {
        Map<String, Object> a = Map.of("id", "1", "entityName", "Progetto", "sinergiaFolder", true);
        Map<String, Object> leaf = Map.of("id", "2", "entityName", "Documento", "sinergiaFolder", false);
        Map<String, Object> b = Map.of("id", "3", "entityName", "Archivio", "sinergiaFolder", true);
        List<Object> merged = ItemServiceImpl.mergeRoots(List.of(List.of(a, leaf), List.of(a, b)));
        assertEquals(List.of(a, b), merged);
    }

    @Test
    void mergeFailsOnMalformedResponses() {
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.mergeRoots(List.of("x")));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.mergeRoots(List.of(List.of("x"))));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.mergeRoots(
                List.of(List.of(Map.of("sinergiaFolder", true)))));
    }
}
