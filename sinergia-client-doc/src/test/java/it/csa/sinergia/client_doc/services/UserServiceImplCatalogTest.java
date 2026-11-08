package it.csa.sinergia.client_doc.services;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceImplCatalogTest {
    @Test
    void excludesFoldersAndPreservesOtherEntriesAndOrder() {
        Map<String, Object> document = Map.of("key", "documento", "sinergiaFolder", false);
        Map<String, Object> folder = Map.of("key", "cartella", "sinergiaFolder", true);
        Map<String, Object> legacy = Map.of("key", "legacy");
        List<?> original = Arrays.asList(document, folder, legacy);

        assertEquals(Arrays.asList(document, legacy), UserServiceImpl.nonFolderEntities(original));
        assertEquals(3, original.size());
    }

    @Test
    void supportsEmptyCatalogsAndAllFolderCatalogs() {
        assertTrue(UserServiceImpl.nonFolderEntities(List.of()).isEmpty());
        assertTrue(UserServiceImpl.nonFolderEntities(
                List.of(Map.of("key", "cartella", "sinergiaFolder", true))).isEmpty());
    }

    @Test
    void rejectsUnexpectedCatalogShapes() {
        assertThrows(IllegalStateException.class, () -> UserServiceImpl.nonFolderEntities(null));
        assertThrows(IllegalStateException.class, () -> UserServiceImpl.nonFolderEntities(Map.of()));
        assertThrows(IllegalStateException.class,
                () -> UserServiceImpl.nonFolderEntities(List.of("not-an-entity")));
    }

    @Test
    void rejectsMalformedFolderFlagsRatherThanExposingUnknownEntries() {
        assertThrows(IllegalStateException.class, () -> UserServiceImpl.nonFolderEntities(
                List.of(Map.of("key", "cartella", "sinergiaFolder", "true"))));
    }
}
