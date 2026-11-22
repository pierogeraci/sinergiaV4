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
    void folderEntityEntriesKeepKeyAndLabelsWithoutDuplicates() {
        Map<String, Object> labels = Map.of("it", "Archivio");
        List<?> catalog = List.of(
                Map.of("key", "Legacy", "labelMultilingual", Map.of("it", "Legacy")),
                Map.of("key", "Archivio", "sinergiaFolder", true, "labelMultilingual", labels),
                Map.of("key", "Archivio", "sinergiaFolder", true));
        List<Map<String, Object>> entries = ItemServiceImpl.folderEntityEntries(catalog);
        assertEquals(1, entries.size());
        assertEquals("Archivio", entries.get(0).get("key"));
        assertEquals(labels, entries.get(0).get("labelMultilingual"));
        assertEquals(List.of(), ItemServiceImpl.folderEntityEntries(List.of(Map.of("key", "Legacy"))));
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

    @Test
    void sumsContentTypeCounts() {
        assertEquals(0L, ItemServiceImpl.sumContentTypeCounts(List.of()));
        assertEquals(7L, ItemServiceImpl.sumContentTypeCounts(List.of(
                Map.of("entityName", "Documento", "count", 5),
                Map.of("entityName", "Cartella", "count", 2L))));
    }

    @Test
    void rejectsMalformedContentTypes() {
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.sumContentTypeCounts(null));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.sumContentTypeCounts(List.of("x")));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.sumContentTypeCounts(
                List.of(Map.of("entityName", "Documento"))));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.sumContentTypeCounts(
                List.of(Map.of("count", -1))));
    }

    private static final Map<String, Object> NODE = Map.of("id", "1", "sinergiaFolder", true);

    private static List<Map<String, Object>> types() {
        return List.of(Map.of("entityName", "Cartella", "count", 2),
                Map.of("entityName", "Documento", "count", 5));
    }

    @Test
    void splitsCountsIntoFoldersAndItems() {
        Map<Object, Object> r = ItemServiceImpl.splitCounts(NODE, types(), Map.of("Cartella", true, "Documento", false));
        assertEquals(7L, r.get(ItemServiceImpl.CHILD_COUNT));
        assertEquals(2L, r.get(ItemServiceImpl.FOLDER_COUNT));
        assertEquals(5L, r.get(ItemServiceImpl.ITEM_COUNT));
        assertFalse(NODE.containsKey(ItemServiceImpl.FOLDER_COUNT));
    }

    @Test
    void keepsTotalButNotSplitWithoutClassification() {
        Map<Object, Object> r = ItemServiceImpl.splitCounts(NODE, types(), null);
        assertEquals(7L, r.get(ItemServiceImpl.CHILD_COUNT));
        assertNull(r.get(ItemServiceImpl.FOLDER_COUNT));
        assertNull(r.get(ItemServiceImpl.ITEM_COUNT));
    }

    @Test
    void unknownCountHasAllThreeNull() {
        Map<Object, Object> r = ItemServiceImpl.withChildCounts(NODE, null, null, null);
        assertTrue(r.containsKey(ItemServiceImpl.CHILD_COUNT));
        assertNull(r.get(ItemServiceImpl.CHILD_COUNT));
    }

    @Test
    void unclassifiedEntityFailsInsteadOfGuessing() {
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.splitCounts(NODE, types(), Map.of("Cartella", true)));
    }

    @Test
    void collectsDistinctEntityNamesSkippingUnknownNodes() {
        List<List<?>> perNode = new java.util.ArrayList<>();
        perNode.add(types());
        perNode.add(null);
        perNode.add(List.of(Map.of("entityName", "Documento", "count", 1)));
        assertEquals(List.of("Cartella", "Documento"), ItemServiceImpl.contentTypeEntityNames(perNode));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.contentTypeEntityNames(
                List.of(List.of(Map.of("count", 1)))));
    }

    @Test
    void readsFolderFlagsAndRejectsIncompleteConfigurations() {
        Object configs = List.of(Map.of("name", "Cartella", "sinergiaFolder", true),
                Map.of("name", "Documento", "sinergiaFolder", false));
        assertEquals(Map.of("Cartella", true, "Documento", false),
                ItemServiceImpl.folderFlags(configs, List.of("Cartella", "Documento")));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderFlags(configs, List.of("Altro")));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderFlags(null, List.of("A")));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderFlags(
                List.of(Map.of("name", "A")), List.of("A")));
    }

    private static List<Object> nodes(String... ids) {
        return java.util.Arrays.stream(ids).<Object>map(id -> Map.of("id", id)).collect(java.util.stream.Collectors.toList());
    }

    @Test
    void readsPagesUntilTwoConsecutiveEmptyPages() {
        List<Integer> requested = new java.util.ArrayList<>();
        ItemServiceImpl.RootsRead read = ItemServiceImpl.readRoots(page -> {
            requested.add(page);
            return page == 0 ? nodes("1") : page == 1 ? nodes() : page == 2 ? nodes("2") : nodes();
        }, 10);
        assertEquals(List.of(0, 1, 2, 3, 4), requested);
        assertEquals(nodes("1", "2"), read.nodes);
        assertFalse(read.truncated);
    }

    @Test
    void reportsTruncationWhenTheLastAllowedPageStillHasRoots() {
        ItemServiceImpl.RootsRead read = ItemServiceImpl.readRoots(page -> nodes("p" + page), 3);
        assertEquals(nodes("p0", "p1", "p2"), read.nodes);
        assertTrue(read.truncated);
    }

    @Test
    void doesNotReportTruncationWhenTheLastAllowedPageIsEmpty() {
        ItemServiceImpl.RootsRead read = ItemServiceImpl.readRoots(page -> page == 0 ? nodes("1") : nodes(), 2);
        assertEquals(nodes("1"), read.nodes);
        assertFalse(read.truncated);
    }

    @Test
    void singlePageLimitIsTruncatedOnlyWhenItReturnsRoots() {
        assertTrue(ItemServiceImpl.readRoots(page -> nodes("1"), 1).truncated);
        assertFalse(ItemServiceImpl.readRoots(page -> nodes(), 1).truncated);
    }

    @Test
    void failsOnMalformedPageOrReaderError() {
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.readRoots(page -> "x", 2));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.readRoots(page -> null, 2));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.readRoots(page -> {
            if (page == 1) throw new IllegalStateException("core down");
            return nodes("1");
        }, 3));
    }

    @Test
    void recognisesFolderNodesAndRejectsMalformedOnes() {
        assertTrue(ItemServiceImpl.isFolderNode(Map.of("id", "1", "sinergiaFolder", true)));
        assertFalse(ItemServiceImpl.isFolderNode(Map.of("id", "1", "sinergiaFolder", false)));
        assertFalse(ItemServiceImpl.isFolderNode(Map.of("id", "1")));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.isFolderNode("x"));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.isFolderNode(Map.of("sinergiaFolder", true)));
    }

    @Test
    void validatesObjectIds() {
        ItemServiceImpl.requireObjectId("6ac75af8980959629e359a00", "id");
        assertThrows(it.csa.sinergia.utils.exceptions.BadRequestException.class, () -> ItemServiceImpl.requireObjectId("abc", "id"));
        assertThrows(it.csa.sinergia.utils.exceptions.BadRequestException.class, () -> ItemServiceImpl.requireObjectId(null, "id"));
    }

    private static Map<String, Object> itemWith(Object... actions) {
        return Map.of("entityName", "Cartella", "containerId", "c1", "actions", List.of(actions));
    }

    @Test
    void picksTheSingleDeleteAction() {
        Object item = itemWith(Map.of("name", "Salva", "actionType", "SALVA"),
                Map.of("name", "Elimina", "actionType", "ELIMINA"));
        assertEquals("Elimina", ItemServiceImpl.singleDeleteAction(item));
    }

    @Test
    void deleteActionMissingOrAmbiguousIsAConflict() {
        assertThrows(it.csa.sinergia.utils.exceptions.ConflictException.class, () -> ItemServiceImpl.singleDeleteAction(
                itemWith(Map.of("name", "Salva", "actionType", "SALVA"))));
        assertThrows(it.csa.sinergia.utils.exceptions.ConflictException.class, () -> ItemServiceImpl.singleDeleteAction(
                itemWith(Map.of("name", "A", "actionType", "ELIMINA"), Map.of("name", "B", "actionType", "ELIMINA"))));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.singleDeleteAction(Map.of("entityName", "X")));
    }

    @Test
    void readsItemIdentityAndRequiresDeletedFlag() {
        assertEquals("Cartella", ItemServiceImpl.itemEntityName(itemWith()));
        assertEquals("c1", ItemServiceImpl.containerIdOf(itemWith()));
        assertEquals("", ItemServiceImpl.containerIdOf(Map.of("entityName", "X")));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.itemEntityName(Map.of()));
        ItemServiceImpl.requireDeleted(Map.of("deleted", true));
        assertThrows(it.csa.sinergia.utils.exceptions.ConflictException.class, () -> ItemServiceImpl.requireDeleted(Map.of("deleted", false)));
        assertThrows(it.csa.sinergia.utils.exceptions.ConflictException.class, () -> ItemServiceImpl.requireDeleted(null));
    }

    private static Map<String, Object> hit(String id, String entity, String... ancestors) {
        return Map.of("data", Map.of("itemId", id), "entityName", entity, "title", "T" + id,
                "sinergiaAncestors", List.of(ancestors));
    }

    private static Map<String, Object> crumb(String id, String entity) {
        return Map.of("id", id, "entityName", entity, "title", "T" + id);
    }

    @Test
    void folderSearchResultCarriesTheAncestorPath() {
        Map<Object, Object> r = ItemServiceImpl.folderSearchResult(hit("c", "Sub", "a", "b"),
                List.of(crumb("a", "Archivio"), crumb("b", "Sub"), crumb("c", "Sub")), List.of("Archivio"));
        assertEquals("c", r.get("id"));
        assertEquals("Tc", r.get("title"));
        assertEquals(List.of(crumb("a", "Archivio"), crumb("b", "Sub")), r.get("path"));
    }

    @Test
    void rootResultHasEmptyPath() {
        Map<Object, Object> r = ItemServiceImpl.folderSearchResult(hit("a", "Archivio"),
                List.of(crumb("a", "Archivio")), List.of("Archivio"));
        assertEquals(List.of(), r.get("path"));
    }

    @Test
    void partialOrMismatchedPathIsExcluded() {
        assertNull(ItemServiceImpl.folderSearchResult(hit("c", "Sub", "a", "b"),
                List.of(crumb("b", "Sub"), crumb("c", "Sub")), List.of("Archivio", "Sub")));
        assertNull(ItemServiceImpl.folderSearchResult(hit("c", "Sub", "a", "b"),
                List.of(crumb("a", "Archivio"), crumb("x", "Sub"), crumb("c", "Sub")), List.of("Archivio")));
    }

    @Test
    void folderUnderAHiddenRootEntityIsExcluded() {
        assertNull(ItemServiceImpl.folderSearchResult(hit("c", "Sub", "a"),
                List.of(crumb("a", "registry"), crumb("c", "Sub")), List.of("Archivio")));
    }

    @Test
    void malformedSearchResultsFail() {
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderHit("x"));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderHit(Map.of("data", Map.of())));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderHit(
                Map.of("data", Map.of("itemId", "a"), "sinergiaAncestors", List.of(Map.of("timestamp", 1)))));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.folderSearchResult(hit("a", "A"), null, List.of("A")));
    }

    @Test
    void insertableTypesKeepsOnlyNonFolderOptions() {
        Object options = List.of(
                Map.of("entityName", "fascicolo", "sinergiaFolder", true),
                Map.of("entityName", "document", "sinergiaFolder", false),
                Map.of("entityName", "nota"),
                Map.of("entityName", "document", "sinergiaFolder", false));
        assertEquals(List.of("document", "nota"), ItemServiceImpl.insertableTypes(options));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.insertableTypes(null));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.insertableTypes(List.of(Map.of("sinergiaFolder", false))));
    }

    @Test
    void currentParentIdReadsHexOrRoot() {
        java.util.HashMap<String, Object> root = new java.util.HashMap<>();
        root.put("sinergiaParentId", null);
        assertNull(ItemServiceImpl.currentParentId(root));
        assertEquals("6ac75af8980959629e359a00",
                ItemServiceImpl.currentParentId(Map.of("sinergiaParentId", "6ac75af8980959629e359a00")));
        assertThrows(IllegalStateException.class,
                () -> ItemServiceImpl.currentParentId(Map.of("sinergiaParentId", Map.of("timestamp", 1))));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.currentParentId("x"));
    }
}
