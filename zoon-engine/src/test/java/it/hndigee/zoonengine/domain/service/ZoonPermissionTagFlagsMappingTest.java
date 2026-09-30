package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.mapper.ComponentMapper;
import it.hndigee.zoonengine.application.mapper.ZoonPermissionMapper;
import it.hndigee.zoonengine.domain.ZoonPermission;
import it.hndigee.zoonengine.infrastructure.mapper.ComponentToDocumentMapper;
import it.hndigee.zoonengine.infrastructure.mapper.ZoonPermissionToDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonPermissionDocument;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonPermissionDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Il permesso virtuale "tag" non è un componente dell'entità: viaggia come coppia di flag
 * booleani sul permesso. Questi test verificano che la configurazione fatta in Admin UI
 * sopravviva alla serializzazione REST e alla persistenza Mongo (il permesso è incorporato
 * nel documento dell'entità, quindi segue il normale versionamento dell'entità).
 */
class ZoonPermissionTagFlagsMappingTest {

    private final ZoonPermissionMapper restMapper = new ZoonPermissionMapper(new ComponentMapper());
    private final ZoonPermissionToDocumentMapper documentMapper =
            new ZoonPermissionToDocumentMapper(new ComponentToDocumentMapper());

    @Test
    @DisplayName("REST -> dominio -> REST: i flag tag sopravvivono al round trip del DTO")
    void restRoundTripKeepsTagFlags() {
        ZoonPermissionDTO request = new ZoonPermissionDTO();
        request.setId(new ObjectId().toHexString());
        request.setName("permessi_documento");
        request.setLabel("Permessi Documento");
        request.setEntityId(new ObjectId().toHexString());
        request.setTagAddable(true);
        request.setTagRemovable(true);

        ZoonPermission domain = restMapper.inputRequestObj2DomainObj(request);
        assertThat(domain.isTagAddable()).isTrue();
        assertThat(domain.isTagRemovable()).isTrue();

        ZoonPermissionDTO response = restMapper.domainObj2InputRequestObj(domain);
        assertThat(response.isTagAddable()).isTrue();
        assertThat(response.isTagRemovable()).isTrue();
    }

    @Test
    @DisplayName("dominio -> documento -> dominio: i flag tag sopravvivono alla persistenza")
    void documentRoundTripKeepsTagFlags() {
        ZoonPermission domain = new ZoonPermission();
        domain.setId(new ObjectId());
        domain.setName("permessi_documento");
        domain.setTagAddable(true);
        domain.setTagRemovable(false);

        ZoonPermissionDocument document = documentMapper.domainObj2OutputObject(domain);
        assertThat(document.isTagAddable()).isTrue();
        assertThat(document.isTagRemovable()).isFalse();

        ZoonPermission reloaded = documentMapper.outputObj2DomainObj(document);
        assertThat(reloaded.isTagAddable()).isTrue();
        assertThat(reloaded.isTagRemovable()).isFalse();
    }

    @Test
    @DisplayName("permesso preesistente senza i flag: nessun permesso tag concesso retroattivamente")
    void legacyPermissionGrantsNoTagPermission() {
        // Un documento salvato prima dell'introduzione del permesso tag non contiene i campi:
        // il tipo primitivo li porta a false, quindi il permesso resta negato per default.
        ZoonPermissionDocument legacyDocument = new ZoonPermissionDocument();
        legacyDocument.setId(new ObjectId());
        legacyDocument.setName("permessi_documento");

        ZoonPermission domain = documentMapper.outputObj2DomainObj(legacyDocument);

        assertThat(domain.isTagAddable()).isFalse();
        assertThat(domain.isTagRemovable()).isFalse();
    }
}
