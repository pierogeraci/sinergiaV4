package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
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
        legacyItem.setData(new LinkedHashMap<>(Map.of("sinergiaFileAsset", Map.of())));
        when(itemUseCase.getItemDocument("item-1", "tenant", "DocumentoInstances"))
                .thenReturn(legacyItem);

        assertThat(service.getNotesAndAttachments(
                "item-1", true, true, "tenant", "DocumentoInstances")).isEmpty();
    }

    @Test
    void createNoteResolvesTheReferencedItemUsingItsCurrentLogicalEntity() {
        SinergiaSDKUseCase sinergiaSDKUseCase = mock(SinergiaSDKUseCase.class);
        SinergiaEntityUseCase sinergiaEntityUseCase = mock(SinergiaEntityUseCase.class);
        ItemUseCase itemUseCase = mock(ItemUseCase.class);
        MongoDbOutputPort<ItemDocument> mongoDbOutputPort = mock(MongoDbOutputPort.class);
        ItemDocumentMapper itemDocumentMapper = mock(ItemDocumentMapper.class);
        NoteAndAttachmentService service = new NoteAndAttachmentService(
                sinergiaSDKUseCase, null, mongoDbOutputPort, sinergiaEntityUseCase, itemUseCase, itemDocumentMapper);

        ObjectId entityId = new ObjectId("64b64c3f1f2d4a0012345678");
        ItemDocument referencedItem = new ItemDocument();
        referencedItem.setSinergiaEntityModelId(entityId);
        referencedItem.setTenantId("master");
        referencedItem.setData(new LinkedHashMap<>(Map.of(
                "entityName", "Documento",
                "title", "Documento di prova")));

        SinergiaEntity entity = mock(SinergiaEntity.class);
        when(entity.getEntityName()).thenReturn("Documento");
        when(entity.getLabelSingle()).thenReturn(null);
        when(itemUseCase.getItemDocument("item-1", "master", "DocumentoInstances"))
                .thenReturn(referencedItem);
        when(sinergiaEntityUseCase.findByNameLastVersion("Documento", "master")).thenReturn(entity);

        ObjectId noteId = new ObjectId("64b64c3f1f2d4a0012345679");
        ItemDocument noteDocument = new ItemDocument();
        noteDocument.setId(noteId);
        noteDocument.setTenantId("master");
        noteDocument.setData(new LinkedHashMap<>(Map.of(
                "entityName", "sinergiaNote",
                "title", "Nota")));
        when(itemDocumentMapper.domainObj2OutputObject(any(Item.class))).thenReturn(noteDocument);
        when(mongoDbOutputPort.save(any(ItemDocument.class), eq("master"), eq("sinergiaNoteInstances")))
                .thenReturn(noteDocument);

        Item createdNote = mock(Item.class);
        when(createdNote.getId()).thenReturn(noteId);
        when(itemDocumentMapper.outputObj2DomainObj(noteDocument)).thenReturn(createdNote);
        when(itemUseCase.getItemDocument(noteId.toHexString(), "master", "sinergiaNoteInstances"))
                .thenReturn(noteDocument);

        Object result = service.createNote(
                "item-1",
                new LinkedHashMap<>(Map.of("title", "Nota", "description", "Test")),
                "master",
                Map.of("currentUser", "admin"),
                "DocumentoInstances");

        assertThat(result).isEqualTo(Map.of("itemId", createdNote.getId().toHexString()));
        verify(sinergiaEntityUseCase).findByNameLastVersion("Documento", "master");
        assertThat(referencedItem.getData())
                .extractingByKey("sinergiaFileAsset")
                .isInstanceOf(Map.class);
    }
}