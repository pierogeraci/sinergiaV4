package it.csa.sinergia.client_doc.services;

import it.csa.sinergia.client_doc.utils.RequestScopedExecutor;
import it.csa.sinergia.utils.exceptions.BadRequestException;
import it.csa.sinergia.utils.exceptions.ConflictException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** «Togli dalla cartella» e ricerca dei candidati con i collegamenti a più cartelle. */
class ItemServiceImplLinksTest {

    private static final String ITEM = "6acf62c5ee43796406937615";
    private static final String PRIMARY = "6ac7c3e0980959629e36f982";
    private static final String LINKED = "6ac88abf980959629e370c5a";
    private static final String OTHER = "6ac88ad1980959629e370c5b";

    @Test
    void removeFromALinkedFolderOnlyRemovesTheLink() {
        List<String> unlinked = new ArrayList<>();
        Object result = service(PRIMARY, List.of(Map.of("id", LINKED)), unlinked)
                .removeFromHierarchyFolder(ITEM, LINKED, "pai", "LINK");
        assertEquals(Map.of("removed", "LINK"), result);
        assertEquals(List.of(LINKED), unlinked);
    }

    @Test
    void removeFromAFolderThatDoesNotContainTheItemIsAConflict() {
        List<String> unlinked = new ArrayList<>();
        assertThrows(ConflictException.class, () -> service(PRIMARY, List.of(Map.of("id", LINKED)), unlinked)
                .removeFromHierarchyFolder(ITEM, OTHER, "pai", null));
        assertTrue(unlinked.isEmpty());
    }

    @Test
    void removeIsRefusedWhenThePlacementIsNotTheOneTheUserConfirmed() {
        List<String> unlinked = new ArrayList<>();
        ItemServiceImpl service = service(PRIMARY, List.of(Map.of("id", LINKED)), unlinked);
        assertThrows(ConflictException.class, () -> service.removeFromHierarchyFolder(ITEM, LINKED, "pai", "PRIMARY"));
        assertThrows(ConflictException.class, () -> service.removeFromHierarchyFolder(ITEM, PRIMARY, "pai", "LINK"));
        assertThrows(BadRequestException.class, () -> service.removeFromHierarchyFolder(ITEM, LINKED, "pai", "x"));
        assertTrue(unlinked.isEmpty());
    }

    @Test
    void rejectsInvalidRequests() {
        ItemServiceImpl service = service(PRIMARY, List.of(), new ArrayList<>());
        assertThrows(BadRequestException.class, () -> service.removeFromHierarchyFolder(ITEM, "x", "pai", null));
        assertThrows(BadRequestException.class, () -> service.removeFromHierarchyFolder(ITEM, LINKED, " ", null));
        assertThrows(BadRequestException.class, () -> service.linkHierarchyItem(ITEM, ITEM));
        assertThrows(BadRequestException.class, () -> service.unlinkHierarchyItem("x", LINKED));
        assertThrows(BadRequestException.class, () -> service.getHierarchyLinkedFolders("x"));
    }

    @Test
    void malformedLinkedFoldersFailInsteadOfBeingIgnored() {
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.linkedFolderIds(Map.of()));
        assertThrows(IllegalStateException.class, () -> ItemServiceImpl.linkedFolderIds(List.of(Map.of("id", 7))));
        assertEquals(List.of(LINKED), ItemServiceImpl.linkedFolderIds(List.of(Map.of("id", LINKED))));
    }

    @Test
    @SuppressWarnings("unchecked")
    void presentCriteriaKeepTheQueryAndAddAMandatoryNonRecursiveFolderScope() {
        Map<String, Object> search = ItemServiceImpl.insertPresentCriteria("pai", "roma", 1, LINKED);
        List<Map<String, Object>> filters = (List<Map<String, Object>>) search.get("filters");
        assertEquals(2, filters.size());
        assertEquals("sinergiaFolderInsertSearch", filters.get(0).get("fieldName"));
        assertEquals("sinergiaFolderScope", filters.get(1).get("fieldName"));
        assertEquals("AND_MANDATORY", filters.get(1).get("logicalCondition"));
        assertEquals(Map.of("folderIds", List.of(LINKED), "includeSubfolders", false), filters.get(1).get("value"));
        assertEquals(List.of("pai"), search.get("entityList"));
        assertEquals(1, search.get("pageNumber"));
    }

    private static ItemServiceImpl service(String primary, List<?> linkedFolders, List<String> unlinked) {
        return new ItemServiceImpl(null, new RequestScopedExecutor(2), 4) {
            @Override
            public Object getItemById(String itemId, String collectionName) {
                Map<String, Object> item = new HashMap<>();
                item.put("sinergiaParentId", primary);
                return item;
            }

            @Override
            public Object getHierarchyLinkedFolders(String itemId) {
                requireObjectId(itemId, "itemId");
                return linkedFolders;
            }

            @Override
            public Object unlinkHierarchyItem(String itemId, String folderId) {
                requireObjectId(itemId, "itemId");
                unlinked.add(folderId);
                return null;
            }
        };
    }
}
