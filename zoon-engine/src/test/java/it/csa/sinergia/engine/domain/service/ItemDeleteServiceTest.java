package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbFileManagementOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * La cancellazione built-in di un item deve portare via anche ciò che senza di lui non ha più
 * senso: versioni dei file, asset embedded e allegati. Le note, che possono essere condivise con
 * altri item, vanno solo scollegate finché restano altri riferimenti.
 */
class ItemDeleteServiceTest {

    private static final String TENANT_ID = "mockTenantId";
    private static final String ENTITY_NAME = "Documento";

    private SinergiaSDKUseCase sinergiaSDKUseCase;
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private MongoDbFileManagementOutputPort<?> fileManagementOutputPort;
    private ItemDeleteService service;

    private final ObjectId itemId = new ObjectId();
    private final ObjectId attachmentId = new ObjectId();
    private final ObjectId assetId = new ObjectId();
    private final ObjectId noteId = new ObjectId();

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        sinergiaSDKUseCase = mock(SinergiaSDKUseCase.class);
        mongoDbOutputPort = mock(MongoDbOutputPort.class);
        fileManagementOutputPort = mock(MongoDbFileManagementOutputPort.class);
        when(sinergiaSDKUseCase.deleteItem(any(), anyMap())).thenReturn(true);
        when(mongoDbOutputPort.deleteById(any(), anyString(), anyString())).thenReturn(true);
        service = new ItemDeleteService(sinergiaSDKUseCase, mongoDbOutputPort, fileManagementOutputPort);
    }

    private Item item() {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("itemId", itemId.toHexString());
        data.put("entityName", ENTITY_NAME);
        ItemDTO itemDTO = new ItemDTO();
        itemDTO.setData(data);
        Item item = new Item(itemDTO);
        item.setTenantId(TENANT_ID);
        item.setCurrentUserInfo(Map.of("currentUser", "tester"));
        return item;
    }

    private ItemDocument documentWithLinkedResources() {
        ItemDocument document = new ItemDocument();
        document.setId(itemId);

        LinkedHashMap<String, Object> attachment = new LinkedHashMap<>();
        attachment.put("itemId", attachmentId.toHexString());
        attachment.put("entityName", "sinergiaAttachment");
        LinkedHashMap<String, Object> note = new LinkedHashMap<>();
        note.put("itemId", noteId.toHexString());
        note.put("entityName", "sinergiaNote");
        LinkedHashMap<String, Object> asset = new LinkedHashMap<>();
        asset.put("itemId", assetId.toHexString());
        asset.put("entityName", "documentoAsset");

        LinkedHashMap<String, Object> assetGroup = new LinkedHashMap<>();
        assetGroup.put("assetList", new ArrayList<>(List.of(attachment, note)));
        LinkedHashMap<String, Object> contentGroup = new LinkedHashMap<>();
        contentGroup.put("assetList", new ArrayList<>(List.of(asset)));

        LinkedHashMap<String, Object> sinergiaFileAsset = new LinkedHashMap<>();
        sinergiaFileAsset.put("asset", assetGroup);
        sinergiaFileAsset.put("documentoAsset", contentGroup);

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("sinergiaFileAsset", sinergiaFileAsset);
        document.setData(data);
        return document;
    }

    private ItemDocument noteDocument(List<Object> linkedItems) {
        ItemDocument note = new ItemDocument();
        note.setId(noteId);
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("items", new ArrayList<>(linkedItems));
        note.setData(data);
        return note;
    }

    private Map<String, Object> reference(String id) {
        return Map.of("itemId", id);
    }

    @Test
    @DisplayName("Cancella item, allegati, asset embedded e i relativi file")
    void deletesItemAttachmentsAndAssets() {
        when(mongoDbOutputPort.findByIdNotDeleted(eq(itemId), anyString(), anyString(), any()))
                .thenReturn(Optional.of(documentWithLinkedResources()));
        when(mongoDbOutputPort.findByIdNotDeleted(eq(noteId), anyString(), anyString(), any()))
                .thenReturn(Optional.of(noteDocument(List.of(reference(itemId.toHexString())))));

        boolean deleted = service.deleteItemWithLinkedResources(item(), item().getCurrentUserInfo());

        assertThat(deleted).isTrue();
        verify(sinergiaSDKUseCase).deleteItem(any(), anyMap());
        verify(mongoDbOutputPort).deleteById(attachmentId, TENANT_ID, "sinergiaAttachmentInstances");
        verify(mongoDbOutputPort).deleteById(assetId, TENANT_ID, "documentoAssetInstances");
        verify(fileManagementOutputPort).deleteAllFilesByItemId(itemId.toHexString(), TENANT_ID);
        verify(fileManagementOutputPort).deleteAllFilesByItemId(attachmentId.toHexString(), TENANT_ID);
        verify(fileManagementOutputPort).deleteAllFilesByItemId(assetId.toHexString(), TENANT_ID);
    }

    @Test
    @DisplayName("La nota collegata solo a questo item viene cancellata")
    void deletesNoteWhenNoOtherItemReferencesIt() {
        when(mongoDbOutputPort.findByIdNotDeleted(eq(itemId), anyString(), anyString(), any()))
                .thenReturn(Optional.of(documentWithLinkedResources()));
        when(mongoDbOutputPort.findByIdNotDeleted(eq(noteId), anyString(), anyString(), any()))
                .thenReturn(Optional.of(noteDocument(List.of(reference(itemId.toHexString())))));

        service.deleteItemWithLinkedResources(item(), item().getCurrentUserInfo());

        verify(mongoDbOutputPort).deleteById(noteId, TENANT_ID, "sinergiaNoteInstances");
        verify(mongoDbOutputPort, never()).upsert(any(), eq(TENANT_ID), eq("sinergiaNoteInstances"));
    }

    @Test
    @DisplayName("La nota condivisa con altri item perde solo il riferimento")
    void unlinksSharedNoteInsteadOfDeletingIt() {
        String otherItemId = new ObjectId().toHexString();
        when(mongoDbOutputPort.findByIdNotDeleted(eq(itemId), anyString(), anyString(), any()))
                .thenReturn(Optional.of(documentWithLinkedResources()));
        ItemDocument note = noteDocument(List.of(reference(itemId.toHexString()), reference(otherItemId)));
        when(mongoDbOutputPort.findByIdNotDeleted(eq(noteId), anyString(), anyString(), any()))
                .thenReturn(Optional.of(note));

        service.deleteItemWithLinkedResources(item(), item().getCurrentUserInfo());

        verify(mongoDbOutputPort, never()).deleteById(eq(noteId), anyString(), anyString());
        verify(mongoDbOutputPort).upsert(note, TENANT_ID, "sinergiaNoteInstances");
        List<?> remaining = (List<?>) note.getData().get("items");
        assertThat(remaining).hasSize(1);
        assertThat(((Map<?, ?>) remaining.get(0)).get("itemId")).isEqualTo(otherItemId);
    }

    @Test
    @DisplayName("Una pulizia parziale non viene presentata come cancellazione riuscita")
    void reportsPartialCleanupAsFailure() {
        when(mongoDbOutputPort.findByIdNotDeleted(eq(itemId), anyString(), anyString(), any()))
                .thenReturn(Optional.of(documentWithLinkedResources()));
        when(mongoDbOutputPort.findByIdNotDeleted(eq(noteId), anyString(), anyString(), any()))
                .thenReturn(Optional.empty());
        doThrow(new IllegalStateException("GridFS down"))
                .when(fileManagementOutputPort).deleteAllFilesByItemId(attachmentId.toHexString(), TENANT_ID);

        assertThatThrownBy(() -> service.deleteItemWithLinkedResources(item(), item().getCurrentUserInfo()))
                .isInstanceOf(TechnicalException.class)
                .hasMessageContaining(attachmentId.toHexString());
    }

    @Test
    @DisplayName("Se l'item non viene cancellato, le risorse collegate restano intatte")
    void keepsLinkedResourcesWhenItemDeletionFails() {
        when(mongoDbOutputPort.findByIdNotDeleted(eq(itemId), anyString(), anyString(), any()))
                .thenReturn(Optional.of(documentWithLinkedResources()));
        when(sinergiaSDKUseCase.deleteItem(any(), anyMap())).thenReturn(false);

        boolean deleted = service.deleteItemWithLinkedResources(item(), item().getCurrentUserInfo());

        assertThat(deleted).isFalse();
        verify(mongoDbOutputPort, never()).deleteById(any(), anyString(), anyString());
        verify(fileManagementOutputPort, never()).deleteAllFilesByItemId(anyString(), anyString());
    }
}
