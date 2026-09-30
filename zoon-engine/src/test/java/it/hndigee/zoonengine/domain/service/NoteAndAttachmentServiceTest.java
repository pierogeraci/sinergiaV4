package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.ItemUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonSDKUseCase;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.infrastructure.mapper.ItemDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

class NoteAndAttachmentServiceTest {

    @Test
    void getNotesAndAttachmentsReturnsEmptyListForLegacyItemWithoutAssetContainer() {
        ItemUseCase itemUseCase = mock(ItemUseCase.class);
        NoteAndAttachmentService service = new NoteAndAttachmentService(
                null, null, null, null, itemUseCase, null);

        ItemDocument legacyItem = new ItemDocument();
        legacyItem.setId(new ObjectId("64b64c3f1f2d4a0012345678"));
        legacyItem.setData(new LinkedHashMap<>(Map.of("zoonFileAsset", Map.of())));
        when(itemUseCase.getItemDocument("item-1", "tenant", "DocumentoInstances"))
                .thenReturn(legacyItem);

        assertThat(service.getNotesAndAttachments(
                "item-1", true, true, "tenant", "DocumentoInstances")).isEmpty();
    }

    @Test
    void createNoteResolvesTheReferencedItemUsingItsCurrentLogicalEntity() {
        ZoonSDKUseCase zoonSDKUseCase = mock(ZoonSDKUseCase.class);
        ZoonEntityUseCase zoonEntityUseCase = mock(ZoonEntityUseCase.class);
        ItemUseCase itemUseCase = mock(ItemUseCase.class);
        MongoDbOutputPort<ItemDocument> mongoDbOutputPort = mock(MongoDbOutputPort.class);
        ItemDocumentMapper itemDocumentMapper = mock(ItemDocumentMapper.class);
        NoteAndAttachmentService service = new NoteAndAttachmentService(
                zoonSDKUseCase, null, mongoDbOutputPort, zoonEntityUseCase, itemUseCase, itemDocumentMapper);

        ObjectId entityId = new ObjectId("64b64c3f1f2d4a0012345678");
        ItemDocument referencedItem = new ItemDocument();
        referencedItem.setZoonEntityModelId(entityId);
        referencedItem.setTenantId("master");
        referencedItem.setData(new LinkedHashMap<>(Map.of(
                "entityName", "Documento",
                "title", "Documento di prova")));

        ZoonEntity entity = mock(ZoonEntity.class);
        when(entity.getEntityName()).thenReturn("Documento");
        when(entity.getLabelSingle()).thenReturn(null);
        when(itemUseCase.getItemDocument("item-1", "master", "DocumentoInstances"))
                .thenReturn(referencedItem);
        when(zoonEntityUseCase.findByNameLastVersion("Documento", "master")).thenReturn(entity);

        ObjectId noteId = new ObjectId("64b64c3f1f2d4a0012345679");
        ItemDocument noteDocument = new ItemDocument();
        noteDocument.setId(noteId);
        noteDocument.setTenantId("master");
        noteDocument.setData(new LinkedHashMap<>(Map.of(
                "entityName", "zoonNote",
                "title", "Nota")));
        when(itemDocumentMapper.domainObj2OutputObject(any(Item.class))).thenReturn(noteDocument);
        when(mongoDbOutputPort.save(any(ItemDocument.class), eq("master"), eq("zoonNoteInstances")))
                .thenReturn(noteDocument);

        Item createdNote = mock(Item.class);
        when(createdNote.getId()).thenReturn(noteId);
        when(itemDocumentMapper.outputObj2DomainObj(noteDocument)).thenReturn(createdNote);
        when(itemUseCase.getItemDocument(noteId.toHexString(), "master", "zoonNoteInstances"))
                .thenReturn(noteDocument);

        Object result = service.createNote(
                "item-1",
                new LinkedHashMap<>(Map.of("title", "Nota", "description", "Test")),
                "master",
                Map.of("currentUser", "admin"),
                "DocumentoInstances");

        assertThat(result).isEqualTo(Map.of("itemId", createdNote.getId()));
        verify(zoonEntityUseCase).findByNameLastVersion("Documento", "master");
        assertThat(referencedItem.getData())
                .extractingByKey("zoonFileAsset")
                .isInstanceOf(Map.class);
    }
}