package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.ItemUseCase;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
}