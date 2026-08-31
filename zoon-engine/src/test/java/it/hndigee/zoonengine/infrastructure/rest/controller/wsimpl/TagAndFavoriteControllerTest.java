package it.hndigee.zoonengine.infrastructure.rest.controller.wsimpl;

import it.hndigee.zoonengine.application.inputport.ItemUseCase;
import it.hndigee.zoonengine.application.inputport.ProfileManagementInterface;
import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonSDKUseCase;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.model.ZoonProfileModel;
import it.hndigee.zoonengine.domain.service.TagAndFavoriteService;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import it.hndigee.zoonengine.infrastructure.security.SecurityUtils;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_FAVORITE;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_ITEM_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Verifica la catena reale {@link TagAndFavoriteController} → {@link TagAndFavoriteService}.
 *
 * <p>La catena testata è:</p>
 * <pre>
 *   Controller (header → currentUserInfo)
 *       ↓ chiamata con collectionName grezzo ("Documento")
 *   TagAndFavoriteService (logica add/remove preferiti)
 *       ↓
 *   ItemUseCase (mock) — getItemDocument / updateItemDocument
 * </pre>
 *
 * <p>Questo livello di test cattura la classe di difetti che le sole unit test del
 * servizio non possono intercettare: che il controller traduca correttamente i
 * parametri HTTP (header X-Profile-Id, collectionName) nella chiamata al servizio, e
 * che il documento restituito da updateItemDocument contenga il riferimento al profilo
 * atteso — non solo che la risposta HTTP sia 200/true.</p>
 */
@SuppressWarnings("unchecked")
class TagAndFavoriteControllerTest {

    private static final String TENANT    = "testTenant";
    private static final String GROUP     = "testGroup";
    private static final String ROLE      = "testRole";
    private static final String USERNAME  = "mario.rossi";
    /** Nome entità grezzo come lo manda il client — NON normalizzato. */
    private static final String COLL_RAW  = "Documento";

    private static final String PROFILE_A = new ObjectId().toHexString();
    private static final String PROFILE_B = new ObjectId().toHexString();

    private ItemUseCase itemUseCase;
    private TagAndFavoriteController controller;

    @BeforeEach
    void setUp() {
        itemUseCase = mock(ItemUseCase.class);

        ProfileManagementInterface profiles = mock(ProfileManagementInterface.class);
        when(profiles.getProfileById(anyString(), anyString()))
                .thenAnswer(inv -> {
                    ZoonProfileModel p = new ZoonProfileModel();
                    p.setId(new ObjectId());
                    p.setLabel(inv.getArgument(0));
                    return p;
                });

        TagAndFavoriteService service = new TagAndFavoriteService(
                mock(ZoonSDKUseCase.class),
                mock(MongoDbOutputPort.class),
                mock(ZoonEntityUseCase.class),
                itemUseCase,
                profiles
        );

        controller = new TagAndFavoriteController(service, mock(SecurityUtils.class));
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private ObjectId stubItem(Object favoriteValue) {
        ObjectId id = new ObjectId();
        ItemDocument doc = new ItemDocument();
        doc.setId(id);
        doc.getData().put(PROPERTY_FAVORITE, favoriteValue);
        when(itemUseCase.getItemDocument(eq(id.toHexString()), eq(TENANT), eq(COLL_RAW)))
                .thenReturn(doc);
        return id;
    }

    private ItemDocument captureUpdate() {
        ArgumentCaptor<ItemDocument> docCap = ArgumentCaptor.forClass(ItemDocument.class);
        ArgumentCaptor<String>       colCap = ArgumentCaptor.forClass(String.class);
        verify(itemUseCase).updateItemDocument(docCap.capture(), eq(TENANT), colCap.capture());
        assertThat(colCap.getValue())
                .as("Il collectionName propagato al servizio deve essere quello ricevuto dal controller")
                .isEqualTo(COLL_RAW);
        return docCap.getValue();
    }

    // -----------------------------------------------------------------------
    // addFavorite: verifica che il riferimento al profilo sia scritto
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("addFavorite via controller: il profilo indicato nell'header è scritto nel documento persistito")
    void addFavorite_writes_profile_from_header_to_persisted_document() {
        ObjectId itemId = stubItem("0");

        Boolean result = controller.addFavorite(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME,
                itemId.toHexString(), COLL_RAW);

        assertThat(result).isTrue();

        ItemDocument saved = captureUpdate();
        List<Map<String, Object>> favorites =
                (List<Map<String, Object>>) saved.getData().get(PROPERTY_FAVORITE);
        assertThat(favorites).hasSize(1);
        assertThat(favorites.get(0).get(PROPERTY_ITEM_ID))
                .as("Il weak reference deve puntare al profilo passato nell'header X-Profile-Id")
                .isEqualTo(PROFILE_A);
    }

    // -----------------------------------------------------------------------
    // removeFavorite: verifica che il riferimento al profilo sia rimosso
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("removeFavorite via controller: il profilo indicato nell'header è rimosso dal documento persistito")
    void removeFavorite_removes_profile_from_header_from_persisted_document() {
        Map<String, Object> refA = new LinkedHashMap<>();
        refA.put(PROPERTY_ITEM_ID, PROFILE_A);
        ObjectId itemId = stubItem(new ArrayList<>(List.of(refA)));

        Boolean result = controller.removeFavorite(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME,
                itemId.toHexString(), COLL_RAW);

        assertThat(result).isTrue();

        ItemDocument saved = captureUpdate();
        List<Map<String, Object>> favorites =
                (List<Map<String, Object>>) saved.getData().get(PROPERTY_FAVORITE);
        assertThat(favorites)
                .as("Dopo la rimozione la lista preferiti deve essere vuota")
                .isEmpty();
    }

    // -----------------------------------------------------------------------
    // Isolamento dei profili: B sopravvive quando A rimuove il proprio
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Il preferito di B sopravvive quando A rimuove il proprio via controller")
    void removeFavorite_does_not_touch_other_profiles() {
        Map<String, Object> refA = new LinkedHashMap<>();
        refA.put(PROPERTY_ITEM_ID, PROFILE_A);
        Map<String, Object> refB = new LinkedHashMap<>();
        refB.put(PROPERTY_ITEM_ID, PROFILE_B);
        ObjectId itemId = stubItem(new ArrayList<>(List.of(refA, refB)));

        controller.removeFavorite(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME,
                itemId.toHexString(), COLL_RAW);

        ItemDocument saved = captureUpdate();
        List<Map<String, Object>> favorites =
                (List<Map<String, Object>>) saved.getData().get(PROPERTY_FAVORITE);
        assertThat(favorites).hasSize(1);
        assertThat(favorites.get(0).get(PROPERTY_ITEM_ID))
                .as("Il preferito del profilo B deve sopravvivere alla rimozione di A")
                .isEqualTo(PROFILE_B);
    }

    // -----------------------------------------------------------------------
    // Copertura legacy: item con scalar "0" — add crea la lista
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("addFavorite via controller su item legacy (scalar '0'): il preferito viene creato correttamente")
    void addFavorite_on_legacy_scalar_zero_creates_list_via_controller() {
        ObjectId itemId = stubItem("0");

        controller.addFavorite(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME,
                itemId.toHexString(), COLL_RAW);

        ItemDocument saved = captureUpdate();
        Object stored = saved.getData().get(PROPERTY_FAVORITE);
        assertThat(stored).isInstanceOf(List.class);
        List<Map<String, Object>> list = (List<Map<String, Object>>) stored;
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get(PROPERTY_ITEM_ID)).isEqualTo(PROFILE_A);
    }

    // -----------------------------------------------------------------------
    // Verifica header: profile diversi → documenti diversi aggiornati
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Due profili distinti aggiungono i propri preferiti su due item distinti")
    void two_profiles_can_independently_favorite_different_items() {
        ObjectId itemIdA = stubItem("0");
        ObjectId itemIdB = stubItem("0");

        controller.addFavorite(TENANT, GROUP, ROLE, PROFILE_A, USERNAME,
                itemIdA.toHexString(), COLL_RAW);
        controller.addFavorite(TENANT, GROUP, ROLE, PROFILE_B, USERNAME,
                itemIdB.toHexString(), COLL_RAW);

        ArgumentCaptor<ItemDocument> docCap = ArgumentCaptor.forClass(ItemDocument.class);
        verify(itemUseCase, times(2)).updateItemDocument(docCap.capture(), eq(TENANT), eq(COLL_RAW));

        List<ItemDocument> allUpdated = docCap.getAllValues();
        // Primo update: profilo A
        List<Map<String, Object>> favA = (List<Map<String, Object>>)
                allUpdated.get(0).getData().get(PROPERTY_FAVORITE);
        assertThat(favA).extracting(m -> m.get(PROPERTY_ITEM_ID))
                .containsExactly(PROFILE_A);
        // Secondo update: profilo B
        List<Map<String, Object>> favB = (List<Map<String, Object>>)
                allUpdated.get(1).getData().get(PROPERTY_FAVORITE);
        assertThat(favB).extracting(m -> m.get(PROPERTY_ITEM_ID))
                .containsExactly(PROFILE_B);
    }
}
