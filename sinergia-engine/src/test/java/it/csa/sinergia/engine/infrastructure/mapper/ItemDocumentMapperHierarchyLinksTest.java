package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ItemDocumentMapperHierarchyLinksTest {

    private final ItemDocumentMapper mapper = new ItemDocumentMapper();

    @Test
    void mapsLinkedFolderIdsBothWays() {
        ObjectId firstFolder = new ObjectId("6ab77c8b58b78b52e447cd3b");
        ObjectId secondFolder = new ObjectId("6ab77c8b58b78b52e447cd3c");
        ItemDTO dto = new ItemDTO();
        dto.setSinergiaLinkedFolderIds(List.of(firstFolder, secondFolder));

        ItemDocument document = mapper.domainObj2OutputObject(new Item(dto));
        Item loaded = mapper.outputObj2DomainObj(document);

        assertThat(document.getSinergiaLinkedFolderIds()).containsExactly(firstFolder, secondFolder);
        assertThat(loaded.getSinergiaLinkedFolderIds()).containsExactly(firstFolder, secondFolder);
    }

    @Test
    void mapsMissingLegacyFieldAsAnEmptyList() {
        ItemDocument legacyDocument = new ItemDocument();
        legacyDocument.setSinergiaLinkedFolderIds(null);

        Item loaded = mapper.outputObj2DomainObj(legacyDocument);

        assertThat(loaded.getSinergiaLinkedFolderIds()).isEmpty();
    }
}
