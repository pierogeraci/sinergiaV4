package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ItemTitleUseCase;
import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.ItemValidationUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbFileManagementOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Verifica che il salvataggio persista il titolo generico dell'item ({@code data.title}),
 * senza il quale ordinamento e ricerca per titolo lavorerebbero su un campo vuoto.
 */
class ItemSaveServiceTest {

    private static final String TENANT_ID = "mockTenantId";
    private static final String ENTITY_NAME = "Documento";
    private static final String COLLECTION_NAME = ENTITY_NAME + "Instances";

    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private ItemValidationUseCase itemValidationUseCase;
    private ItemTitleUseCase itemTitleUseCase;
    private ItemUseCase itemUseCase;
    private ItemSaveService service;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        mongoDbOutputPort = mock(MongoDbOutputPort.class);
        itemValidationUseCase = mock(ItemValidationUseCase.class);
        itemTitleUseCase = mock(ItemTitleUseCase.class);
        itemUseCase = mock(ItemUseCase.class);
        when(mongoDbOutputPort.save(any(), anyString(), anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        service = new ItemSaveService(mongoDbOutputPort, new ItemDocumentMapper(),
                mock(SinergiaEntityUseCase.class), itemValidationUseCase, itemTitleUseCase,
                mock(MongoDbFileManagementOutputPort.class), itemUseCase);
    }

    @Test
    void new_item_never_persists_a_forged_folders_value() {
        service.save(resolvedEntity(ENTITY_NAME),
                item(new LinkedHashMap<>(Map.of("folders", "forged/path"))));
        assertThat(savedDocument().getData()).doesNotContainKey("folders");
    }

    @Test
    void new_item_cannot_be_created_with_server_owned_folder_links() {
        ItemDTO dto = new ItemDTO();
        dto.setData(new LinkedHashMap<>(Map.of("entityName", ENTITY_NAME)));
        dto.setSinergiaLinkedFolderIds(List.of(new ObjectId()));
        Item item = new Item(dto);
        item.setContexVariable(TENANT_ID, null, null, Map.of("currentUser", "mockUser"));

        service.save(resolvedEntity(ENTITY_NAME), item);

        assertThat(savedDocument().getSinergiaLinkedFolderIds()).isEmpty();
    }

    @Test
    void updating_an_item_preserves_server_owned_folder_links() {
        ObjectId id = new ObjectId();
        ObjectId linkedFolder = new ObjectId();
        ItemDocument persisted = new ItemDocument();
        persisted.setId(id);
        persisted.setSinergiaLinkedFolderIds(List.of(linkedFolder));
        when(mongoDbOutputPort.findByIdNotDeleted(eq(id), eq(TENANT_ID), eq(COLLECTION_NAME), eq(ItemDocument.class)))
                .thenReturn(Optional.of(persisted));

        service.save(resolvedEntity(ENTITY_NAME), item(new LinkedHashMap<>(Map.of("itemId", id.toHexString()))));

        assertThat(savedDocument().getSinergiaLinkedFolderIds()).containsExactly(linkedFolder);
    }

    @Test
    void updating_an_item_removes_forged_and_old_virtual_folders_values() {
        ObjectId id = new ObjectId();
        ItemDocument persisted = new ItemDocument();
        persisted.setId(id);
        persisted.getData().put("folders", "old/path");
        when(mongoDbOutputPort.findByIdNotDeleted(eq(id), eq(TENANT_ID), eq(COLLECTION_NAME), eq(ItemDocument.class)))
                .thenReturn(Optional.of(persisted));
        service.save(resolvedEntity(ENTITY_NAME), item(new LinkedHashMap<>(Map.of(
                "itemId", id.toHexString(), "folders", "forged/path"))));
        assertThat(savedDocument().getData()).doesNotContainKey("folders");
    }

    @Test
    void an_explicit_legacy_business_property_named_folders_is_not_removed() {
        SinergiaEntity entity = resolvedEntity(ENTITY_NAME);
        var property = new it.csa.sinergia.engine.domain.model.SinergiaProperty();
        property.setPropertyName("folders");
        entity.setProperties(new java.util.ArrayList<>(List.of(property)));
        service.save(entity, item(new LinkedHashMap<>(Map.of("folders", "business value"))));
        assertThat(savedDocument().getData()).containsEntry("folders", "business value");
    }

    @Test
    void parent_save_preserves_notes_and_attachments_created_after_the_form_loaded() {
        Map<String, Object> note = Map.of("entityName", "sinergiaNote", "itemId", "note");
        Map<String, Object> attachment = Map.of("entityName", "sinergiaAttachment", "itemId", "attachment");
        ItemDocument saved = saveTechnicalSnapshot(List.of(note, attachment), List.of());
        assertThat(technicalList(saved)).isEqualTo(List.of(note, attachment));
        assertThat(saved.getData().get("titolo")).isEqualTo("Edited parent");
    }

    @Test
    void parent_save_does_not_resurrect_a_deleted_note_or_attachment() {
        Map<String, Object> note = Map.of("entityName", "sinergiaNote", "itemId", "deleted-note");
        Map<String, Object> attachment = Map.of("entityName", "sinergiaAttachment", "itemId", "deleted-attachment");
        assertThat(technicalList(saveTechnicalSnapshot(List.of(), List.of(note, attachment)))).isEqualTo(List.of());
    }

    @Test
    void parent_save_preserves_the_current_note_content_instead_of_the_stale_copy() {
        Map<String, Object> current = Map.of("entityName", "sinergiaNote", "itemId", "note", "title", "New title");
        Map<String, Object> old = Map.of("entityName", "sinergiaNote", "itemId", "note", "title", "Old title");
        assertThat(technicalList(saveTechnicalSnapshot(List.of(current), List.of(old)))).isEqualTo(List.of(current));
    }

    @Test
    void parent_save_still_accepts_nontechnical_embedded_assets() {
        Map<String, Object> note = Map.of("entityName", "sinergiaNote", "itemId", "note");
        Map<String, Object> embedded = Map.of("entityName", "documentoAsset", "itemId", "embedded");
        assertThat(technicalList(saveTechnicalSnapshot(List.of(note), List.of(embedded)))).isEqualTo(List.of(embedded, note));
    }

    private ItemDocument saveTechnicalSnapshot(List<?> persistedReferences, List<?> requestedReferences) {
        ObjectId id = new ObjectId();
        ItemDocument persisted = new ItemDocument();
        persisted.setId(id);
        persisted.getData().put("sinergiaFileAsset", Map.of("asset", Map.of("assetList", persistedReferences)));
        when(mongoDbOutputPort.findByIdNotDeleted(eq(id), eq(TENANT_ID), eq(COLLECTION_NAME), eq(ItemDocument.class)))
                .thenReturn(Optional.of(persisted));
        LinkedHashMap<String, Object> incoming = new LinkedHashMap<>();
        incoming.put("itemId", id.toHexString());
        incoming.put("titolo", "Edited parent");
        incoming.put("sinergiaFileAsset", Map.of("asset", Map.of("assetList", requestedReferences)));
        service.save(new SinergiaEntity(), item(incoming));
        return savedDocument();
    }

    private Object technicalList(ItemDocument document) {
        Map<?, ?> assets = (Map<?, ?>) document.getData().get("sinergiaFileAsset");
        Map<?, ?> asset = (Map<?, ?>) assets.get("asset");
        return asset.get("assetList");
    }

    private Item item(LinkedHashMap<String, Object> data) {
        data.put("entityName", ENTITY_NAME);
        ItemDTO itemDTO = new ItemDTO();
        itemDTO.setData(data);
        Item item = new Item(itemDTO);
        item.setContexVariable(TENANT_ID, null, null, Map.of("currentUser", "mockUser"));
        return item;
    }

    private ItemDocument savedDocument() {
        ArgumentCaptor<ItemDocument> captor = ArgumentCaptor.forClass(ItemDocument.class);
        verify(mongoDbOutputPort).save(captor.capture(), eq(TENANT_ID), eq(COLLECTION_NAME));
        return captor.getValue();
    }

    @Test
    @DisplayName("Item nuovo: il titolo calcolato viene scritto nel documento salvato")
    void should_persist_the_resolved_title() {
        when(itemTitleUseCase.resolveTitle(any(), any())).thenReturn("Contratto 2026");

        service.save(resolvedEntity(ENTITY_NAME), item(new LinkedHashMap<>()));

        assertThat(savedDocument().getData().get("title")).isEqualTo("Contratto 2026");
    }

    @Test
    @DisplayName("Rename: il titolo salvato è quello ricalcolato, non quello rimandato dal client")
    void should_overwrite_the_title_coming_from_the_request() {
        ObjectId itemId = new ObjectId();
        ItemDocument persisted = new ItemDocument();
        persisted.setId(itemId);
        persisted.getData().put("title", "Contratto vecchio");
        when(mongoDbOutputPort.findByIdNotDeleted(eq(itemId), eq(TENANT_ID), eq(COLLECTION_NAME), eq(ItemDocument.class)))
                .thenReturn(Optional.of(persisted));
        when(itemTitleUseCase.resolveTitle(any(), any())).thenReturn("Contratto rinominato");

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("itemId", itemId.toHexString());
        data.put("title", "Contratto vecchio");
        service.save(new SinergiaEntity(), item(data));

        assertThat(savedDocument().getData().get("title")).isEqualTo("Contratto rinominato");
    }

    @Test
    @DisplayName("Titolo non ricavabile: il campo resta vuoto invece di conservare quello precedente")
    void should_clear_the_title_when_it_cannot_be_resolved() {
        ObjectId itemId = new ObjectId();
        ItemDocument persisted = new ItemDocument();
        persisted.setId(itemId);
        persisted.getData().put("title", "Contratto vecchio");
        when(mongoDbOutputPort.findByIdNotDeleted(eq(itemId), eq(TENANT_ID), eq(COLLECTION_NAME), eq(ItemDocument.class)))
                .thenReturn(Optional.of(persisted));
        when(itemTitleUseCase.resolveTitle(any(), any())).thenReturn(null);

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("itemId", itemId.toHexString());
        service.save(new SinergiaEntity(), item(data));

        assertThat(savedDocument().getData().get("title")).isNull();
    }

    @Test
    @DisplayName("Salvataggio: i preferiti degli altri profili sopravvivono al flag inviato dal client")
    void should_not_let_the_client_flag_overwrite_the_stored_favorites() {
        ObjectId itemId = new ObjectId();
        // Due profili diversi hanno marcato l'item come preferito.
        Map<String, Object> profileA = Map.of("itemId", "profileA", "entityName", "profile");
        Map<String, Object> profileB = Map.of("itemId", "profileB", "entityName", "profile");
        List<Map<String, Object>> storedFavorites = List.of(profileA, profileB);

        ItemDocument persisted = new ItemDocument();
        persisted.setId(itemId);
        persisted.getData().put("favorite", storedFavorites);
        when(mongoDbOutputPort.findByIdNotDeleted(eq(itemId), eq(TENANT_ID), eq(COLLECTION_NAME), eq(ItemDocument.class)))
                .thenReturn(Optional.of(persisted));
        when(itemTitleUseCase.resolveTitle(any(), any())).thenReturn("Contratto 2026");

        // Il client rimanda il solo flag scalare del proprio profilo, come lo ha ricevuto dalla search.
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("itemId", itemId.toHexString());
        data.put("favorite", "1");
        data.put("descrizione", "campo modificato dall'utente");
        service.save(new SinergiaEntity(), item(data));

        ItemDocument saved = savedDocument();
        assertThat(saved.getData().get("favorite")).isEqualTo(storedFavorites);
        // Il resto del payload deve comunque essere salvato.
        assertThat(saved.getData().get("descrizione")).isEqualTo("campo modificato dall'utente");
    }

    @Test
    @DisplayName("Salvataggio: un item senza preferiti resta senza preferiti, non prende il flag del client")
    void should_ignore_the_client_flag_when_nothing_was_stored() {
        ObjectId itemId = new ObjectId();
        ItemDocument persisted = new ItemDocument();
        persisted.setId(itemId);
        persisted.getData().put("favorite", "0");
        when(mongoDbOutputPort.findByIdNotDeleted(eq(itemId), eq(TENANT_ID), eq(COLLECTION_NAME), eq(ItemDocument.class)))
                .thenReturn(Optional.of(persisted));
        when(itemTitleUseCase.resolveTitle(any(), any())).thenReturn("Contratto 2026");

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("itemId", itemId.toHexString());
        data.put("favorite", "1");
        service.save(new SinergiaEntity(), item(data));

        assertThat(savedDocument().getData().get("favorite")).isEqualTo("0");
    }

    @Test
    @DisplayName("La regola di validazione vede il titolo che verrà salvato")
    void should_resolve_the_title_before_validation() {
        when(itemTitleUseCase.resolveTitle(any(), any())).thenReturn("Contratto 2026");
        AtomicReference<Object> titleSeenByValidation = new AtomicReference<>();
        doAnswer(invocation -> {
            Item validated = invocation.getArgument(1);
            titleSeenByValidation.set(validated.getItemDTO().getData().get("title"));
            return null;
        }).when(itemValidationUseCase).validate(any(), any());

        service.save(resolvedEntity(ENTITY_NAME), item(new LinkedHashMap<>()));

        assertThat(titleSeenByValidation.get()).isEqualTo("Contratto 2026");
    }

    private static SinergiaEntity resolvedEntity(String name) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setId(new ObjectId());
        entity.setEntityName(name);
        return entity;
    }

    @Test
    @DisplayName("Item nuovo: modello e tipo vengono dalla definizione risolta, non dal payload")
    void new_item_is_bound_to_the_resolved_entity_definition() {
        SinergiaEntity entity = resolvedEntity(ENTITY_NAME);
        Item missing = item(new LinkedHashMap<>());
        service.save(entity, missing);
        ItemDocument saved = savedDocument();
        assertThat(saved.getSinergiaEntityModelId()).isEqualTo(entity.getId());
        assertThat(saved.getType()).isEqualTo("entity");
    }

    @Test
    @DisplayName("Item nuovo: un modello diverso rimandato dal client non viene accettato")
    void new_item_ignores_a_model_sent_by_the_client() {
        SinergiaEntity entity = resolvedEntity(ENTITY_NAME);
        Item request = item(new LinkedHashMap<>());
        request.getItemDTO().setSinergiaEntityModelId(new ObjectId());
        request.getItemDTO().setType("note");
        service.save(entity, request);
        ItemDocument saved = savedDocument();
        assertThat(saved.getSinergiaEntityModelId()).isEqualTo(entity.getId());
        assertThat(saved.getType()).isEqualTo("entity");
    }

    @Test
    @DisplayName("Nota nuova: tipo note")
    void new_note_gets_the_note_type() {
        ItemDocument document = new ItemDocument();
        ItemSaveService.applyEntityModel(document, resolvedEntity("sinergiaNote"));
        assertThat(document.getType()).isEqualTo("note");
    }

    @Test
    @DisplayName("Item nuovo senza definizione risolta: nessuna scrittura")
    void new_item_without_entity_definition_is_not_written() {
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class,
                () -> service.save(new SinergiaEntity(), item(new LinkedHashMap<>())));
        verify(mongoDbOutputPort, never()).save(any(), anyString(), anyString());
    }
}
