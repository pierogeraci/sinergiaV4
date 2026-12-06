package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.ItemHierarchyRepairResult;
import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** M5: spostamento con collegamenti e riparazione dei collegamenti. */
class ItemHierarchyMoveLinksTest {

    private static final String TENANT = "t";
    private static final Map<String, Object> USER = Map.of("currentUser", "u");

    private MongoDbOutputPort<ItemDocument> mongo;
    private ItemHierarchyMoveService service;
    private final ObjectId itemId = new ObjectId();
    private final ObjectId primaryId = new ObjectId();
    private final ObjectId linkedId = new ObjectId();
    private ItemDocument item;
    private ItemDocument primary;
    private ItemDocument linked;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        mongo = mock(MongoDbOutputPort.class);
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        ItemUseCase items = mock(ItemUseCase.class);
        service = new ItemHierarchyMoveService(mongo, new ItemDocumentMapper(), entities, items);
        ReflectionTestUtils.setField(service, "hierarchyMaxDepth", 10);

        SinergiaEntity docEntity = entity("Documento", false, null);
        SinergiaEntity folderEntity = entity("Archivio", true, "Documento");
        when(entities.findAllSinergiaEntityModel(TENANT)).thenReturn(List.of(docEntity, folderEntity));
        when(entities.findByNameLastVersion("Documento", TENANT)).thenReturn(docEntity);
        when(entities.findByNameLastVersion("Archivio", TENANT)).thenReturn(folderEntity);

        primary = document(primaryId, "Archivio");
        linked = document(linkedId, "Archivio");
        item = document(itemId, "Documento");
        item.setSinergiaParentId(primaryId);
        item.setSinergiaAncestors(new ArrayList<>(List.of(primaryId)));
        item.setSinergiaLinkedFolderIds(new ArrayList<>(List.of(linkedId)));
        when(mongo.findByIdNotDeleted(any(), anyString(), anyString(), eq(ItemDocument.class))).thenAnswer(inv -> {
            ObjectId id = inv.getArgument(0);
            String coll = inv.getArgument(2);
            if (id.equals(itemId) && "DocumentoInstances".equals(coll)) return Optional.of(item);
            if (id.equals(primaryId) && "ArchivioInstances".equals(coll)) return Optional.of(primary);
            if (id.equals(linkedId) && "ArchivioInstances".equals(coll)) return Optional.of(linked);
            return Optional.empty();
        });
        ItemPermissionsDTO perms = new ItemPermissionsDTO();
        perms.addAddable("Documento");
        perms.addRemovable("Documento");
        when(items.getEffectiveItemPermissions(anyString(), eq(TENANT), anyString(), any())).thenReturn(perms);
        SearchResults<ItemDocument> empty = new SearchResults<>();
        empty.setItems(List.of());
        when(mongo.search(any(), eq(TENANT), anyString(), eq(ItemDocument.class))).thenReturn(empty);
    }

    @Test
    void moving_into_a_linked_folder_promotes_it_and_drops_the_link() {
        service.moveItem(itemId.toHexString(), linkedId.toHexString(), TENANT, USER);
        ArgumentCaptor<ItemDocument> saved = ArgumentCaptor.forClass(ItemDocument.class);
        verify(mongo).update(saved.capture(), eq(TENANT), eq("DocumentoInstances"));
        assertThat(saved.getValue().getSinergiaParentId()).isEqualTo(linkedId);
        assertThat(saved.getValue().getSinergiaLinkedFolderIds()).isEmpty();
    }

    @Test
    void moving_into_an_unlinked_folder_keeps_other_links() {
        item.setSinergiaLinkedFolderIds(new ArrayList<>(List.of(new ObjectId())));
        List<ObjectId> before = new ArrayList<>(item.getSinergiaLinkedFolderIds());
        ItemDocument other = document(linkedId, "Archivio");
        // sposta alla radice: i collegamenti non cambiano
        service.moveItem(itemId.toHexString(), null, TENANT, USER);
        ArgumentCaptor<ItemDocument> saved = ArgumentCaptor.forClass(ItemDocument.class);
        verify(mongo).update(saved.capture(), eq(TENANT), eq("DocumentoInstances"));
        assertThat(saved.getValue().getSinergiaLinkedFolderIds()).isEqualTo(before);
        assertThat(other).isNotNull();
    }

    @Test
    void repair_removes_missing_duplicate_and_primary_links() {
        ObjectId deleted = new ObjectId();
        item.setSinergiaLinkedFolderIds(new ArrayList<>(List.of(linkedId, linkedId, primaryId, deleted)));
        SearchResults<ItemDocument> docs = new SearchResults<>();
        docs.setItems(List.of(item, primary, linked));
        when(mongo.search(any(), eq(TENANT), eq("DocumentoInstances"), eq(ItemDocument.class))).thenReturn(docs);
        SearchResults<ItemDocument> folders = new SearchResults<>();
        folders.setItems(List.of(primary, linked));
        when(mongo.search(any(), eq(TENANT), eq("ArchivioInstances"), eq(ItemDocument.class))).thenReturn(folders);

        ItemHierarchyRepairResult result = service.repairHierarchyChains(TENANT);

        assertThat(result.getLinkRepairedItems()).isEqualTo(1);
        assertThat(result.getLinksRemoved()).isEqualTo(3);
        assertThat(item.getSinergiaLinkedFolderIds()).containsExactly(linkedId);
        verify(mongo).update(eq(item), eq(TENANT), eq("DocumentoInstances"));
    }

    @Test
    void repair_leaves_clean_links_untouched() {
        SearchResults<ItemDocument> docs = new SearchResults<>();
        docs.setItems(List.of(item, primary, linked));
        when(mongo.search(any(), eq(TENANT), eq("DocumentoInstances"), eq(ItemDocument.class))).thenReturn(docs);
        ItemHierarchyRepairResult result = service.repairHierarchyChains(TENANT);
        assertThat(result.getLinksRemoved()).isZero();
        verify(mongo, never()).update(eq(item), eq(TENANT), eq("DocumentoInstances"));
    }

    @Test
    void cascade_delete_removes_links_to_deleted_folders_in_every_collection() {
        ItemDocument child = document(new ObjectId(), "Archivio");
        child.setSinergiaAncestors(new ArrayList<>(List.of(primaryId)));
        SearchResults<ItemDocument> descendants = new SearchResults<>();
        descendants.setItems(List.of(child));
        when(mongo.search(any(), eq(TENANT), eq("ArchivioInstances"), eq(ItemDocument.class))).thenReturn(descendants);

        int deleted = service.deleteItemHierarchy(primaryId.toHexString(), true, TENANT, USER);

        assertThat(deleted).isEqualTo(2);
        org.mockito.InOrder order = org.mockito.Mockito.inOrder(mongo);
        order.verify(mongo).logicalDelete(eq(primaryId), eq(TENANT), eq("ArchivioInstances"), eq("u"));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<java.util.Collection<ObjectId>> ids = ArgumentCaptor.forClass(java.util.Collection.class);
        order.verify(mongo).removeIdsFromFieldInAllDocuments(ids.capture(), eq("sinergiaLinkedFolderIds"), eq(TENANT),
                eq("DocumentoInstances"));
        assertThat(ids.getValue()).containsExactlyInAnyOrder(primaryId, child.getId());
        verify(mongo).removeIdsFromFieldInAllDocuments(any(), eq("sinergiaLinkedFolderIds"), eq(TENANT),
                eq("ArchivioInstances"));
    }

    @Test
    void partial_link_cleanup_is_reported_after_the_delete() {
        when(mongo.removeIdsFromFieldInAllDocuments(any(), anyString(), eq(TENANT), eq("DocumentoInstances")))
                .thenThrow(new IllegalStateException("down"));
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> service.deleteItemHierarchy(linkedId.toHexString(), false, TENANT, USER))
                .isInstanceOf(it.csa.sinergia.engine.domain.exception.HierarchyLinkCleanupException.class);
        verify(mongo).logicalDelete(eq(linkedId), eq(TENANT), eq("ArchivioInstances"), eq("u"));
        // le altre collezioni vengono comunque pulite
        verify(mongo).removeIdsFromFieldInAllDocuments(any(), anyString(), eq(TENANT), eq("ArchivioInstances"));
    }

    private static ItemDocument document(ObjectId id, String entityName) {
        ItemDocument d = new ItemDocument();
        d.setId(id);
        d.setData(new LinkedHashMap<>(Map.of("entityName", entityName)));
        return d;
    }

    private static SinergiaEntity entity(String name, boolean folder, String byReferenceContent) {
        SinergiaEntity e = new SinergiaEntity();
        e.setId(new ObjectId());
        e.setEntityName(name);
        e.setSinergiaFolder(folder);
        if (byReferenceContent != null) {
            SinergiaContent c = new SinergiaContent();
            c.setByReference(true);
            Reference r = new Reference();
            r.setName(byReferenceContent);
            c.setContent(r);
            e.setContents(new ArrayList<>(List.of(c)));
        }
        return e;
    }
}
