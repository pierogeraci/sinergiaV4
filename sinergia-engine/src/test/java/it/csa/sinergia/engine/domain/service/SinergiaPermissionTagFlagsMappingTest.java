package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.mapper.ComponentMapper;
import it.csa.sinergia.engine.application.mapper.SinergiaPermissionMapper;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.infrastructure.mapper.ComponentToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaPermissionToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaPermissionDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaPermissionDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Il permesso virtuale "tag" non è un componente dell'entità: viaggia come coppia di flag
 * booleani sul permesso. Questi test verificano che la configurazione fatta in Admin UI
 * sopravviva alla serializzazione REST e alla persistenza Mongo (il permesso è incorporato
 * nel documento dell'entità, quindi segue il normale versionamento dell'entità).
 */
class SinergiaPermissionTagFlagsMappingTest {

    private final SinergiaPermissionMapper restMapper = new SinergiaPermissionMapper(new ComponentMapper());
    private final SinergiaPermissionToDocumentMapper documentMapper =
            new SinergiaPermissionToDocumentMapper(new ComponentToDocumentMapper());

    @Test
    @DisplayName("REST -> dominio -> REST: i flag tag sopravvivono al round trip del DTO")
    void restRoundTripKeepsTagFlags() {
        SinergiaPermissionDTO request = new SinergiaPermissionDTO();
        request.setId(new ObjectId().toHexString());
        request.setName("permessi_documento");
        request.setLabel("Permessi Documento");
        request.setEntityId(new ObjectId().toHexString());
        request.setTagAddable(true);
        request.setTagRemovable(true);

        SinergiaPermission domain = restMapper.inputRequestObj2DomainObj(request);
        assertThat(domain.isTagAddable()).isTrue();
        assertThat(domain.isTagRemovable()).isTrue();

        SinergiaPermissionDTO response = restMapper.domainObj2InputRequestObj(domain);
        assertThat(response.isTagAddable()).isTrue();
        assertThat(response.isTagRemovable()).isTrue();
    }

    @Test
    @DisplayName("dominio -> documento -> dominio: i flag tag sopravvivono alla persistenza")
    void documentRoundTripKeepsTagFlags() {
        SinergiaPermission domain = new SinergiaPermission();
        domain.setId(new ObjectId());
        domain.setName("permessi_documento");
        domain.setTagAddable(true);
        domain.setTagRemovable(false);
        Date creationDate = new Date(1_700_000_000_000L);
        Date modificationDate = new Date(1_700_000_100_000L);
        domain.setCreationUser("creatore");
        domain.setCreationDate(creationDate);
        domain.setModificationUser("modificatore");
        domain.setModificationDate(modificationDate);

        SinergiaPermissionDocument document = documentMapper.domainObj2OutputObject(domain);
        assertThat(document.isTagAddable()).isTrue();
        assertThat(document.isTagRemovable()).isFalse();
        assertThat(document.getCreationUser()).isEqualTo("creatore");
        assertThat(document.getCreationDate()).isEqualTo(creationDate);
        assertThat(document.getModificationUser()).isEqualTo("modificatore");
        assertThat(document.getModificationDate()).isEqualTo(modificationDate);

        SinergiaPermission reloaded = documentMapper.outputObj2DomainObj(document);
        assertThat(reloaded.isTagAddable()).isTrue();
        assertThat(reloaded.isTagRemovable()).isFalse();
        assertThat(reloaded.getCreationUser()).isEqualTo("creatore");
        assertThat(reloaded.getCreationDate()).isEqualTo(creationDate);
        assertThat(reloaded.getModificationUser()).isEqualTo("modificatore");
        assertThat(reloaded.getModificationDate()).isEqualTo(modificationDate);
    }

    @Test
    @DisplayName("permesso preesistente senza i flag: nessun permesso tag concesso retroattivamente")
    void legacyPermissionGrantsNoTagPermission() {
        // Un documento salvato prima dell'introduzione del permesso tag non contiene i campi:
        // il tipo primitivo li porta a false, quindi il permesso resta negato per default.
        SinergiaPermissionDocument legacyDocument = new SinergiaPermissionDocument();
        legacyDocument.setId(new ObjectId());
        legacyDocument.setName("permessi_documento");

        SinergiaPermission domain = documentMapper.outputObj2DomainObj(legacyDocument);

        assertThat(domain.isTagAddable()).isFalse();
        assertThat(domain.isTagRemovable()).isFalse();
    }
}
