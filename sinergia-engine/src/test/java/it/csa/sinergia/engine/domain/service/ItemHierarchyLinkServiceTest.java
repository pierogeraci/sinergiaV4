package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** M2: collega/scollega di un item a cartelle aggiuntive. */
class ItemHierarchyLinkServiceTest {

    private static final String TENANT = "t";
    private static final Map<String, Object> USER = Map.of("currentUser", "u");

    private MongoDbOutputPort<ItemDocument> mongo;
    private SinergiaEntityUseCase entities;
    private ItemUseCase items;
    private ItemHierarchyMoveService service;
    private final ObjectId itemId = new ObjectId();
    private final ObjectId folderId = new ObjectId();
    private ItemDocument item;
    private ItemDocument folder;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        mongo = mock(MongoDbOutputPort.class);
        entities = mock(SinergiaEntityUseCase.class);
        items = mock(ItemUseCase.class);
        service = new ItemHierarchyMoveService(mongo, new ItemDocumentMapper(), entities, items);
        ReflectionTestUtils.setField(service, "maxLinkedFolders", 2);

        SinergiaEntity docEntity = entity("Documento", false, null);
        SinergiaEntity folderEntity = entity("Archivio", true, "Documento");
        when(entities.findAllSinergiaEntityModel(TENANT)).thenReturn(List.of(docEntity, folderEntity));
        when(entities.findByNameLastVersion("Documento", TENANT)).thenReturn(docEntity);
        when(entities.findByNameLastVersion("Archivio", TENANT)).thenReturn(folderEntity);

        item = document(itemId, "Documento");
        folder = document(folderId, "Archivio");
        when(mongo.findByIdNotDeleted(eq(itemId), eq(TENANT), eq("DocumentoInstances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(item));
        when(mongo.findByIdNotDeleted(eq(folderId), eq(TENANT), eq("ArchivioInstances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(folder));
        when(mongo.findByIdNotDeleted(any(), anyString(), anyString(), eq(ItemDocument.class)))
                .thenAnswer(inv -> {
                    ObjectId id = inv.getArgument(0);
                    if (id.equals(itemId) && "DocumentoInstances".equals(inv.getArgument(2))) return Optional.of(item);
                    if (id.equals(folderId) && "ArchivioInstances".equals(inv.getArgument(2))) return Optional.of(folder);
                    return Optional.empty();
                });
        ItemPermissionsDTO perms = new ItemPermissionsDTO();
        perms.addAddable("Documento");
        perms.addRemovable("Documento");
        when(items.getEffectiveItemPermissions(anyString(), eq(TENANT), anyString(), any())).thenReturn(perms);
        when(items.isItemAccessible(anyString(), anyString(), eq(TENANT), any())).thenReturn(true);
    }

    @Test
    void links_with_a_single_atomic_add() {
        service.linkItemToFolder(itemId.toHexString(), folderId.toHexString(), TENANT, USER);
        verify(mongo).addIdToField(eq(itemId), eq(folderId), eq("sinergiaLinkedFolderIds"), eq(TENANT),
                eq("DocumentoInstances"), eq("u"));
    }

    @Test
    void linking_twice_is_idempotent() {
        item.setSinergiaLinkedFolderIds(new ArrayList<>(List.of(folderId)));
        service.linkItemToFolder(itemId.toHexString(), folderId.toHexString(), TENANT, USER);
        verify(mongo, never()).addIdToField(any(), any(), anyString(), anyString(), anyString(), any());
    }

    @Test
    void a_folder_cannot_be_linked() {
        ObjectId other = new ObjectId();
        ItemDocument otherFolder = document(other, "Archivio");
        when(mongo.findByIdNotDeleted(eq(other), eq(TENANT), eq("ArchivioInstances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(otherFolder));
        assertThatThrownBy(() -> service.linkItemToFolder(other.toHexString(), folderId.toHexString(), TENANT, USER))
                .isInstanceOf(BusinessRuleViolationException.class);
        verify(mongo, never()).addIdToField(any(), any(), anyString(), anyString(), anyString(), any());
    }

    @Test
    void target_must_be_a_folder() {
        ObjectId otherDoc = new ObjectId();
        when(mongo.findByIdNotDeleted(eq(otherDoc), eq(TENANT), eq("DocumentoInstances"), eq(ItemDocument.class)))
                .thenReturn(Optional.of(document(otherDoc, "Documento")));
        assertThatThrownBy(() -> service.linkItemToFolder(itemId.toHexString(), otherDoc.toHexString(), TENANT, USER))
                .isInstanceOf(BusinessRuleViolationException.class);
        verify(mongo, never()).addIdToField(any(), any(), anyString(), anyString(), anyString(), any());
    }

    @Test
    void primary_parent_cannot_be_linked_again() {
        item.setSinergiaParentId(folderId);
        assertThatThrownBy(() -> service.linkItemToFolder(itemId.toHexString(), folderId.toHexString(), TENANT, USER))
                .isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void limit_is_enforced() {
        item.setSinergiaLinkedFolderIds(new ArrayList<>(List.of(new ObjectId(), new ObjectId())));
        assertThatThrownBy(() -> service.linkItemToFolder(itemId.toHexString(), folderId.toHexString(), TENANT, USER))
                .isInstanceOf(BusinessRuleViolationException.class);
        verify(mongo, never()).addIdToField(any(), any(), anyString(), anyString(), anyString(), any());
    }

    @Test
    void missing_addable_permission_blocks() {
        when(items.getEffectiveItemPermissions(anyString(), eq(TENANT), anyString(), any()))
                .thenReturn(new ItemPermissionsDTO());
        assertThatThrownBy(() -> service.linkItemToFolder(itemId.toHexString(), folderId.toHexString(), TENANT, USER))
                .isInstanceOf(BusinessRuleViolationException.class);
        verify(mongo, never()).addIdToField(any(), any(), anyString(), anyString(), anyString(), any());
    }

    @Test
    void inaccessible_item_blocks() {
        when(items.isItemAccessible(anyString(), anyString(), eq(TENANT), any())).thenReturn(false);
        assertThatThrownBy(() -> service.linkItemToFolder(itemId.toHexString(), folderId.toHexString(), TENANT, USER))
                .isInstanceOf(BusinessRuleViolationException.class);
        verify(mongo, never()).addIdToField(any(), any(), anyString(), anyString(), anyString(), any());
    }

    @Test
    void unlinks_with_a_single_atomic_pull() {
        item.setSinergiaLinkedFolderIds(new ArrayList<>(List.of(folderId)));
        service.unlinkItemFromFolder(itemId.toHexString(), folderId.toHexString(), TENANT, USER);
        verify(mongo).removeIdFromField(eq(itemId), eq(folderId), eq("sinergiaLinkedFolderIds"), eq(TENANT),
                eq("DocumentoInstances"), eq("u"));
    }

    @Test
    void unlinking_a_missing_link_is_a_noop() {
        service.unlinkItemFromFolder(itemId.toHexString(), folderId.toHexString(), TENANT, USER);
        verify(mongo, never()).removeIdFromField(any(), any(), anyString(), anyString(), anyString(), any());
    }

    @Test
    void unlink_requires_removable_permission() {
        item.setSinergiaLinkedFolderIds(new ArrayList<>(List.of(folderId)));
        when(items.getEffectiveItemPermissions(anyString(), eq(TENANT), anyString(), any()))
                .thenReturn(new ItemPermissionsDTO());
        assertThatThrownBy(() -> service.unlinkItemFromFolder(itemId.toHexString(), folderId.toHexString(), TENANT, USER))
                .isInstanceOf(BusinessRuleViolationException.class);
        verify(mongo, never()).removeIdFromField(any(), any(), anyString(), anyString(), anyString(), any());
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
