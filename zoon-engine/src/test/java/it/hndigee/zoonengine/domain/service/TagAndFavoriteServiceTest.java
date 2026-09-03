package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.*;
import it.hndigee.zoonengine.infrastructure.mapper.ItemDocumentMapper;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.ItemPermissionsDTO;
import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.model.ZoonProfileModel;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.*;

import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.*;
import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Verifica la logica di add/remove preferito in {@link TagAndFavoriteService}.
 *
 * <p><strong>Perché questi test esistono</strong><br>
 * Due difetti silenziosi erano nella catena reale (risposta 200, nessun effetto):
 * <ol>
 *   <li>Il collectionName non normalizzato ("Documento" invece di "DocumentoInstances")
 *       faceva sì che l'update non trovasse alcun documento — la normalizzazione si trova
 *       in {@link ItemService#updateItemDocument} ed è coperta da
 *       {@link ItemServiceExistingItemTest}.</li>
 *   <li>La rimozione confrontava il wrong field ({@code itemId} dell'item, non del profilo),
 *       per cui non rimuoveva mai nulla.</li>
 * </ol>
 * Questi test verificano che, dato un documento con uno stato {@code data.favorite} noto,
 * il documento passato a {@code ItemUseCase.updateItemDocument} contenga esattamente i
 * riferimenti di profilo attesi — non solo che la risposta sia {@code true}.</p>
 */
@SuppressWarnings("unchecked")
class TagAndFavoriteServiceTest {

    private static final String TENANT = "mockTenant";
    private static final String ENTITY_NAME_RAW = "Documento";

    private static final String PROFILE_A = new ObjectId().toHexString();
    private static final String PROFILE_B = new ObjectId().toHexString();

    private ItemUseCase itemUseCase;
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private ZoonEntityUseCase zoonEntityUseCase;
    private ProfileManagementInterface profileManagementInterface;
    private TagAndFavoriteService favoriteService;

    @BeforeEach
    void setUp() {
        itemUseCase = mock(ItemUseCase.class);
        profileManagementInterface = mock(ProfileManagementInterface.class);

        when(profileManagementInterface.getProfileById(anyString(), anyString()))
                .thenAnswer(inv -> {
                    ZoonProfileModel p = new ZoonProfileModel();
                    p.setId(new ObjectId());
                    p.setLabel(inv.getArgument(0));
                    return p;
                });

        mongoDbOutputPort = mock(MongoDbOutputPort.class);
        zoonEntityUseCase = mock(ZoonEntityUseCase.class);
        favoriteService = new TagAndFavoriteService(
                mongoDbOutputPort,
                zoonEntityUseCase,
                itemUseCase,
                profileManagementInterface,
                mock(ItemValidationUseCase.class),
                new ItemDocumentMapper()
        );
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private ItemDocument itemDocumentWithFavorite(ObjectId id, Object favoriteValue) {
        ItemDocument doc = new ItemDocument();
        doc.setId(id);
        doc.getData().put(PROPERTY_FAVORITE, favoriteValue);
        return doc;
    }

    /**
     * Prepara lo stub su getItemDocument e restituisce l'id generato.
     * Il nome della collection viene passato as-is; la normalizzazione è responsabilità
     * di ItemService ed è verificata in ItemServiceExistingItemTest.
     */
    private ObjectId stubItem(Object favoriteValue) {
        ObjectId itemId = new ObjectId();
        ItemDocument doc = itemDocumentWithFavorite(itemId, favoriteValue);
        when(itemUseCase.getItemDocument(eq(itemId.toHexString()), eq(TENANT), eq(ENTITY_NAME_RAW)))
                .thenReturn(doc);
        return itemId;
    }

    /**
     * Cattura il documento passato a updateItemDocument e verifica che il collectionName
     * trasmesso coincida con quello atteso.
     */
    private ItemDocument captureUpdatedDocument(String expectedCollection) {
        ArgumentCaptor<ItemDocument> docCaptor = ArgumentCaptor.forClass(ItemDocument.class);
        ArgumentCaptor<String> colCaptor = ArgumentCaptor.forClass(String.class);
        verify(itemUseCase).updateItemDocument(docCaptor.capture(), eq(TENANT), colCaptor.capture());
        assertThat(colCaptor.getValue())
                .as("Il collectionName passato a updateItemDocument deve corrispondere a quello ricevuto")
                .isEqualTo(expectedCollection);
        return docCaptor.getValue();
    }

    private Map<String, Object> userInfoFor(String profileId) {
        Map<String, Object> info = new HashMap<>();
        info.put(CURRENT_PROFILE, profileId);
        return info;
    }

    private ItemPermissionsDTO tagAddablePermissions() {
        ItemPermissionsDTO permissions = new ItemPermissionsDTO();
        permissions.addAddable(TAG);
        return permissions;
    }

    private ItemDocument itemWithRetiredEntity(ObjectId itemId, ObjectId retiredEntityId,
            String entityName) {
        ItemDocument item = new ItemDocument();
        item.setId(itemId);
        item.setTenantId(TENANT);
        item.setZoonEntityModelId(retiredEntityId);
        item.getData().put(PROPERTY_ENTITY_NAME, entityName);
        item.getData().put(PROPERTY_TITLE, "Item legacy");
        return item;
    }

    private ZoonEntity currentEntity(String entityName) {
        ZoonEntity entity = new ZoonEntity();
        entity.setEntityName(entityName);
        entity.setLabelSingle(new Multilingual(entityName));
        return entity;
    }

    // -----------------------------------------------------------------------
    // Test: addFavorite — scrittura del riferimento al profilo
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("addFavorite: il riferimento al profilo viene scritto nel documento persistito")
    void addFavorite_writes_profile_reference_to_document() {
        ObjectId itemId = stubItem("0");

        favoriteService.addFavorite(itemId.toHexString(), TENANT, ENTITY_NAME_RAW, userInfoFor(PROFILE_A));

        ItemDocument saved = captureUpdatedDocument(ENTITY_NAME_RAW);
        List<Map<String, Object>> list = (List<Map<String, Object>>) saved.getData().get(PROPERTY_FAVORITE);
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get(PROPERTY_ITEM_ID))
                .as("Il weak reference deve puntare all'id del profilo")
                .isEqualTo(PROFILE_A);
    }

    @Test
    @DisplayName("addFavorite: idempotente — cliccare due volte non duplica il riferimento")
    void addFavorite_is_idempotent_for_same_profile() {
        Map<String, Object> profileARef = new LinkedHashMap<>();
        profileARef.put(PROPERTY_ITEM_ID, PROFILE_A);
        ObjectId itemId = stubItem(new ArrayList<>(List.of(profileARef)));

        favoriteService.addFavorite(itemId.toHexString(), TENANT, ENTITY_NAME_RAW, userInfoFor(PROFILE_A));

        ItemDocument saved = captureUpdatedDocument(ENTITY_NAME_RAW);
        List<Map<String, Object>> list = (List<Map<String, Object>>) saved.getData().get(PROPERTY_FAVORITE);
        assertThat(list)
                .as("Un secondo add dello stesso profilo non deve duplicare il riferimento")
                .hasSize(1);
    }

    // -----------------------------------------------------------------------
    // Test: removeFavorite — rimozione del riferimento al profilo
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("removeFavorite: il riferimento al profilo viene rimosso dal documento persistito")
    void removeFavorite_removes_profile_reference_from_document() {
        Map<String, Object> profileARef = new LinkedHashMap<>();
        profileARef.put(PROPERTY_ITEM_ID, PROFILE_A);
        ObjectId itemId = stubItem(new ArrayList<>(List.of(profileARef)));

        favoriteService.removeFavorite(itemId.toHexString(), TENANT, ENTITY_NAME_RAW, userInfoFor(PROFILE_A));

        ItemDocument saved = captureUpdatedDocument(ENTITY_NAME_RAW);
        List<Map<String, Object>> list = (List<Map<String, Object>>) saved.getData().get(PROPERTY_FAVORITE);
        assertThat(list)
                .as("Dopo la rimozione la lista dei preferiti deve essere vuota")
                .isEmpty();
    }

    @Test
    @DisplayName("removeFavorite: rimuove solo il profilo corrente, il preferito di B sopravvive")
    void removeFavorite_removes_only_the_current_profile() {
        Map<String, Object> profileARef = new LinkedHashMap<>();
        profileARef.put(PROPERTY_ITEM_ID, PROFILE_A);
        Map<String, Object> profileBRef = new LinkedHashMap<>();
        profileBRef.put(PROPERTY_ITEM_ID, PROFILE_B);
        ObjectId itemId = stubItem(new ArrayList<>(List.of(profileARef, profileBRef)));

        favoriteService.removeFavorite(itemId.toHexString(), TENANT, ENTITY_NAME_RAW, userInfoFor(PROFILE_A));

        ItemDocument saved = captureUpdatedDocument(ENTITY_NAME_RAW);
        List<Map<String, Object>> list = (List<Map<String, Object>>) saved.getData().get(PROPERTY_FAVORITE);
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get(PROPERTY_ITEM_ID))
                .as("Il preferito del profilo B deve sopravvivere alla rimozione di A")
                .isEqualTo(PROFILE_B);
    }

    // -----------------------------------------------------------------------
    // Test: il preferito di B sopravvive quando A aggiunge il proprio
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Il preferito di B sopravvive quando A aggiunge il proprio")
    void profileB_favorite_survives_when_profileA_adds_its_own() {
        Map<String, Object> profileBRef = new LinkedHashMap<>();
        profileBRef.put(PROPERTY_ITEM_ID, PROFILE_B);
        ObjectId itemId = stubItem(new ArrayList<>(List.of(profileBRef)));

        favoriteService.addFavorite(itemId.toHexString(), TENANT, ENTITY_NAME_RAW, userInfoFor(PROFILE_A));

        ItemDocument saved = captureUpdatedDocument(ENTITY_NAME_RAW);
        List<Map<String, Object>> list = (List<Map<String, Object>>) saved.getData().get(PROPERTY_FAVORITE);
        assertThat(list).hasSize(2);
        List<Object> ids = list.stream().map(m -> m.get(PROPERTY_ITEM_ID)).toList();
        assertThat(ids).containsExactlyInAnyOrder(PROFILE_A, PROFILE_B);
    }

    // -----------------------------------------------------------------------
    // Test: copertura del caso legacy (scalar "0")
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("addFavorite su item legacy con scalar '0': crea la lista con il profilo")
    void addFavorite_on_legacy_scalar_zero_creates_list() {
        ObjectId itemId = stubItem("0");

        favoriteService.addFavorite(itemId.toHexString(), TENANT, ENTITY_NAME_RAW, userInfoFor(PROFILE_A));

        ItemDocument saved = captureUpdatedDocument(ENTITY_NAME_RAW);
        Object stored = saved.getData().get(PROPERTY_FAVORITE);
        assertThat(stored)
                .as("Un add su scalar '0' deve produrre una lista, non lasciare lo scalare")
                .isInstanceOf(List.class);
        List<Map<String, Object>> list = (List<Map<String, Object>>) stored;
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get(PROPERTY_ITEM_ID)).isEqualTo(PROFILE_A);
    }

    @Test
    @DisplayName("removeFavorite su item legacy con scalar '0': no-op, lista vuota persistita")
    void removeFavorite_on_legacy_scalar_zero_is_a_noop() {
        ObjectId itemId = stubItem("0");

        favoriteService.removeFavorite(itemId.toHexString(), TENANT, ENTITY_NAME_RAW, userInfoFor(PROFILE_A));

        ItemDocument saved = captureUpdatedDocument(ENTITY_NAME_RAW);
        Object stored = saved.getData().get(PROPERTY_FAVORITE);
        assertThat(stored).isInstanceOf(List.class);
        assertThat((List<?>) stored)
                .as("Un remove su scalar '0' deve produrre lista vuota: nessun profilo da rimuovere")
                .isEmpty();
    }

    // -----------------------------------------------------------------------
    // Test: ciclo completo add → remove
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Ciclo completo: add poi remove lascia la lista dei preferiti vuota")
    void full_cycle_add_then_remove_leaves_empty_list() {
        ObjectId itemId = new ObjectId();
        ItemDocument initialDoc = itemDocumentWithFavorite(itemId, "0");
        when(itemUseCase.getItemDocument(eq(itemId.toHexString()), eq(TENANT), eq(ENTITY_NAME_RAW)))
                .thenReturn(initialDoc);

        // Passo 1: addFavorite
        favoriteService.addFavorite(itemId.toHexString(), TENANT, ENTITY_NAME_RAW, userInfoFor(PROFILE_A));

        ArgumentCaptor<ItemDocument> firstCaptor = ArgumentCaptor.forClass(ItemDocument.class);
        verify(itemUseCase, times(1)).updateItemDocument(firstCaptor.capture(), eq(TENANT), eq(ENTITY_NAME_RAW));
        ItemDocument afterAdd = firstCaptor.getValue();
        assertThat(((List<?>) afterAdd.getData().get(PROPERTY_FAVORITE))).hasSize(1);

        // Passo 2: stub aggiornato con il documento risultante dall'add
        reset(itemUseCase);
        when(itemUseCase.getItemDocument(eq(itemId.toHexString()), eq(TENANT), eq(ENTITY_NAME_RAW)))
                .thenReturn(afterAdd);

        favoriteService.removeFavorite(itemId.toHexString(), TENANT, ENTITY_NAME_RAW, userInfoFor(PROFILE_A));

        ArgumentCaptor<ItemDocument> secondCaptor = ArgumentCaptor.forClass(ItemDocument.class);
        verify(itemUseCase, times(1)).updateItemDocument(secondCaptor.capture(), eq(TENANT), eq(ENTITY_NAME_RAW));
        ItemDocument afterRemove = secondCaptor.getValue();
        assertThat(((List<?>) afterRemove.getData().get(PROPERTY_FAVORITE)))
                .as("Dopo add+remove la lista preferiti deve essere vuota")
                .isEmpty();
    }

    // -----------------------------------------------------------------------
    // Test: tag su item creato con una versione ritirata dell'entità
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("createTag: se la versione salvata è ritirata, usa la versione corrente per nome")
    void createTag_fallsBackToCurrentEntityWhenStoredVersionIsRetired() {
        ObjectId itemId = new ObjectId();
        ObjectId retiredEntityId = new ObjectId();
        ItemDocument item = itemWithRetiredEntity(itemId, retiredEntityId, ENTITY_NAME_RAW);
        ZoonEntity currentEntity = currentEntity(ENTITY_NAME_RAW);
        ResourceNotFoundBusinessException originalException = new ResourceNotFoundBusinessException(
                "ZoonEntity not found with id: " + retiredEntityId,
                "RESOURCE_ZOON_ENTITY_NOT_FOUND");

        when(itemUseCase.getEffectiveItemPermissions(
                eq(itemId.toHexString()), eq(TENANT), eq(ENTITY_NAME_RAW), anyMap()))
                .thenReturn(tagAddablePermissions());
        when(itemUseCase.getItemDocument(
                eq(itemId.toHexString()), eq(TENANT), eq(ENTITY_NAME_RAW)))
                .thenReturn(item);
        when(zoonEntityUseCase.findById(eq(retiredEntityId), eq(TENANT)))
                .thenThrow(originalException);
        when(zoonEntityUseCase.findByNameLastVersion(eq(ENTITY_NAME_RAW), eq(TENANT)))
                .thenReturn(currentEntity);

        when(zoonEntityUseCase.findByNameLastVersion(eq(TAG), eq(TENANT)))
                .thenReturn(currentEntity(TAG));
        when(mongoDbOutputPort.save(any(ItemDocument.class), eq(TENANT), eq(TAG + INSTANCES)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LinkedHashMap<String, Object> response = favoriteService.createTag(
                "urgente", itemId.toHexString(), TENANT, userInfoFor(PROFILE_A), ENTITY_NAME_RAW);

        ArgumentCaptor<ItemDocument> tagCaptor = ArgumentCaptor.forClass(ItemDocument.class);
        // Una sola scrittura: il tag deve arrivare su Mongo già completo di data.itemId, altrimenti
        // un errore fra due salvataggi lascerebbe di nuovo un tag orfano senza identificativo.
        verify(mongoDbOutputPort, times(1)).save(tagCaptor.capture(), eq(TENANT), eq(TAG + INSTANCES));

        ItemDocument savedTag = tagCaptor.getValue();
        // Il tag è una risorsa interna: nessun workflow, quindi nessun container/processo.
        assertThat(savedTag.getContainerId()).isNull();
        assertThat(savedTag.getProcessId()).isNull();
        // L'id torna al client come stringa esadecimale, non come ObjectId serializzato.
        assertThat(response).containsEntry(PROPERTY_ITEM_ID, savedTag.getId().toHexString());
        assertThat(savedTag.getData()).containsEntry(PROPERTY_ITEM_ID, savedTag.getId().toHexString());

        List<LinkedHashMap<String, Object>> entries =
                (List<LinkedHashMap<String, Object>>) savedTag.getData().get(PROPERTY_ENTRIES);
        Map<String, Object> taggedEntity =
                (Map<String, Object>) entries.get(0).get(TAGGED_ENTITY);
        assertThat(taggedEntity)
                .containsEntry(PROPERTY_ITEM_ID, itemId.toHexString())
                .containsEntry(PROPERTY_ENTITY_NAME, ENTITY_NAME_RAW);
        assertThat(taggedEntity.get(PROPERTY_ENTITY_LABEL_MULTILINGUAL))
                .isEqualTo(currentEntity.getLabelSingle());
        verify(zoonEntityUseCase).findByNameLastVersion(ENTITY_NAME_RAW, TENANT);
    }

    @Test
    @DisplayName("createTag: se non è risolvibile nemmeno la versione corrente, propaga l'errore originale")
    void createTag_propagatesOriginalErrorWhenCurrentEntityCannotBeResolved() {
        ObjectId itemId = new ObjectId();
        ObjectId retiredEntityId = new ObjectId();
        ItemDocument item = itemWithRetiredEntity(itemId, retiredEntityId, ENTITY_NAME_RAW);
        ResourceNotFoundBusinessException originalException = new ResourceNotFoundBusinessException(
                "ZoonEntity not found with id: " + retiredEntityId,
                "RESOURCE_ZOON_ENTITY_NOT_FOUND");

        when(itemUseCase.getEffectiveItemPermissions(
                eq(itemId.toHexString()), eq(TENANT), eq(ENTITY_NAME_RAW), anyMap()))
                .thenReturn(tagAddablePermissions());
        when(itemUseCase.getItemDocument(
                eq(itemId.toHexString()), eq(TENANT), eq(ENTITY_NAME_RAW)))
                .thenReturn(item);
        when(zoonEntityUseCase.findById(eq(retiredEntityId), eq(TENANT)))
                .thenThrow(originalException);
        when(zoonEntityUseCase.findByNameLastVersion(eq(ENTITY_NAME_RAW), eq(TENANT)))
                .thenThrow(new ResourceNotFoundBusinessException(
                        "ZoonEntity not found with name: " + ENTITY_NAME_RAW,
                        "RESOURCE_ZOON_ENTITY_NOT_FOUND"));

        assertThatThrownBy(() -> favoriteService.createTag(
                "urgente", itemId.toHexString(), TENANT, userInfoFor(PROFILE_A), ENTITY_NAME_RAW))
                .isSameAs(originalException);

        verify(zoonEntityUseCase).findByNameLastVersion(ENTITY_NAME_RAW, TENANT);
        verify(mongoDbOutputPort, never()).save(any(ItemDocument.class), anyString(), anyString());
    }

    @Test
    @DisplayName("createTag: se non può ricavare il nome dell'entità, propaga l'errore originale")
    void createTag_propagatesOriginalErrorWhenEntityNameCannotBeDetermined() {
        ObjectId itemId = new ObjectId();
        ObjectId retiredEntityId = new ObjectId();
        ItemDocument item = itemWithRetiredEntity(itemId, retiredEntityId, null);
        ResourceNotFoundBusinessException originalException = new ResourceNotFoundBusinessException(
                "ZoonEntity not found with id: " + retiredEntityId,
                "RESOURCE_ZOON_ENTITY_NOT_FOUND");

        when(itemUseCase.getEffectiveItemPermissions(
                eq(itemId.toHexString()), eq(TENANT), isNull(), anyMap()))
                .thenReturn(tagAddablePermissions());
        when(itemUseCase.getItemDocument(
                eq(itemId.toHexString()), eq(TENANT), isNull()))
                .thenReturn(item);
        when(zoonEntityUseCase.findById(eq(retiredEntityId), eq(TENANT)))
                .thenThrow(originalException);

        assertThatThrownBy(() -> favoriteService.createTag(
                "urgente", itemId.toHexString(), TENANT, userInfoFor(PROFILE_A), null))
                .isSameAs(originalException);

        verify(zoonEntityUseCase, never()).findByNameLastVersion(anyString(), eq(TENANT));
        verify(mongoDbOutputPort, never()).save(any(ItemDocument.class), anyString(), anyString());
    }
}
