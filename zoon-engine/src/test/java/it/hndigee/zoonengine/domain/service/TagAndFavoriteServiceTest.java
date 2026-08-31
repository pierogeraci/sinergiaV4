package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.*;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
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

        favoriteService = new TagAndFavoriteService(
                mock(ZoonSDKUseCase.class),
                mock(MongoDbOutputPort.class),
                mock(ZoonEntityUseCase.class),
                itemUseCase,
                profileManagementInterface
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
}
