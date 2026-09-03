package it.hndigee.zoonengine.infrastructure.rest.controller.wsimpl;

import it.hndigee.zoonengine.application.inputport.ItemUseCase;
import it.hndigee.zoonengine.application.inputport.ItemValidationUseCase;
import it.hndigee.zoonengine.application.inputport.ProfileManagementInterface;
import it.hndigee.zoonengine.infrastructure.mapper.ItemDocumentMapper;
import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonSDKUseCase;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.exception.AccessDeniedBusinessException;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.ItemPermissionsDTO;
import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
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

import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.INSTANCES;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_ENTITY_NAME;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_ENTRIES;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_FAVORITE;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_ITEM_ID;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.TAG;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.TAGGED_ENTITY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
    private ZoonSDKUseCase zoonSDKUseCase;
    private ZoonEntityUseCase zoonEntityUseCase;
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private TagAndFavoriteController controller;

    @BeforeEach
    void setUp() {
        itemUseCase = mock(ItemUseCase.class);
        zoonSDKUseCase = mock(ZoonSDKUseCase.class);
        zoonEntityUseCase = mock(ZoonEntityUseCase.class);
        mongoDbOutputPort = mock(MongoDbOutputPort.class);

        ProfileManagementInterface profiles = mock(ProfileManagementInterface.class);
        when(profiles.getProfileById(anyString(), anyString()))
                .thenAnswer(inv -> {
                    ZoonProfileModel p = new ZoonProfileModel();
                    p.setId(new ObjectId());
                    p.setLabel(inv.getArgument(0));
                    return p;
                });

        TagAndFavoriteService service = new TagAndFavoriteService(
                mongoDbOutputPort,
                zoonEntityUseCase,
                itemUseCase,
                profiles,
                mock(ItemValidationUseCase.class),
                new ItemDocumentMapper()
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
    // Autorizzazione dei tag: il permesso virtuale "tag" deve essere verificato
    // lato server, non solo disabilitando il comando nel Client UI.
    // -----------------------------------------------------------------------

    private static final String TAG_COLLECTION = TAG + INSTANCES;

    /** Permessi effettivi restituiti per l'item taggato, sulla collection indicata. */
    /**
     * Il tag è una risorsa interna scritta direttamente su Mongo, senza workflow: servono la
     * definizione dell'entità "tag" e un salvataggio che restituisca il documento ricevuto.
     */
    private void stubTagEntity() {
        ZoonEntity tagEntity = new ZoonEntity();
        tagEntity.setId(new ObjectId());
        tagEntity.setEntityName(TAG);
        tagEntity.setLabelSingle(new Multilingual(TAG));
        when(zoonEntityUseCase.findByNameLastVersion(eq(TAG), eq(TENANT))).thenReturn(tagEntity);
        when(mongoDbOutputPort.save(any(ItemDocument.class), eq(TENANT), eq(TAG + INSTANCES)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void stubEffectivePermissions(String itemId, String collectionName,
            boolean addable, boolean removable) {
        ItemPermissionsDTO permissions = new ItemPermissionsDTO();
        if (addable || removable) permissions.addVisible(TAG);
        if (addable) permissions.addAddable(TAG);
        if (removable) permissions.addRemovable(TAG);
        when(itemUseCase.getEffectiveItemPermissions(eq(itemId), eq(TENANT), eq(collectionName), anyMap()))
                .thenReturn(permissions);
    }

    /** Item taggabile: documento + entità, necessari a costruire il riferimento debole. */
    private void stubTaggedItem(String itemId) {
        ItemDocument doc = new ItemDocument();
        doc.setId(new ObjectId(itemId));
        doc.setTenantId(TENANT);
        doc.setZoonEntityModelId(new ObjectId());
        when(itemUseCase.getItemDocument(eq(itemId), eq(TENANT), eq(COLL_RAW))).thenReturn(doc);

        ZoonEntity entity = new ZoonEntity();
        entity.setEntityName(COLL_RAW);
        entity.setLabelSingle(new Multilingual(COLL_RAW));
        when(zoonEntityUseCase.findById(any(ObjectId.class), eq(TENANT))).thenReturn(entity);
    }

    /** Tag già esistente, con una associazione verso l'item indicato. */
    private String stubTagWithAssociationTo(String itemId) {
        String tagId = new ObjectId().toHexString();
        LinkedHashMap<String, Object> taggedEntity = new LinkedHashMap<>();
        taggedEntity.put(PROPERTY_ITEM_ID, itemId);
        taggedEntity.put(PROPERTY_ENTITY_NAME, COLL_RAW);
        LinkedHashMap<String, Object> entry = new LinkedHashMap<>();
        entry.put(TAGGED_ENTITY, taggedEntity);

        ItemDocument tagDoc = new ItemDocument();
        tagDoc.setId(new ObjectId(tagId));
        tagDoc.getData().put(PROPERTY_ENTRIES, new ArrayList<>(List.of(entry)));
        when(itemUseCase.getItemDocument(eq(tagId), eq(TENANT), eq(TAG_COLLECTION))).thenReturn(tagDoc);
        return tagId;
    }

    /** Tag esistente senza associazioni: usato per l'associazione di un tag già creato. */
    private String stubEmptyTag() {
        String tagId = new ObjectId().toHexString();
        ItemDocument tagDoc = new ItemDocument();
        tagDoc.setId(new ObjectId(tagId));
        tagDoc.getData().put(PROPERTY_ENTRIES, new ArrayList<LinkedHashMap<String, Object>>());
        when(itemUseCase.getItemDocument(eq(tagId), eq(TENANT), eq(TAG_COLLECTION))).thenReturn(tagDoc);
        return tagId;
    }

    @Test
    @DisplayName("createTag: utente senza permesso di aggiunta riceve 403 e nessun tag viene creato")
    void createTag_denied_without_addable_permission() {
        String itemId = new ObjectId().toHexString();
        stubTaggedItem(itemId);
        stubEffectivePermissions(itemId, COLL_RAW, false, true); // può solo rimuovere

        assertThatThrownBy(() -> controller.createTag(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME, "urgente", itemId, COLL_RAW))
                .isInstanceOf(AccessDeniedBusinessException.class);

        verify(mongoDbOutputPort, never()).save(any(ItemDocument.class), anyString(), eq(TAG + INSTANCES));
    }

    @Test
    @DisplayName("createTag: utente con permesso di aggiunta crea il tag")
    void createTag_allowed_with_addable_permission() {
        String itemId = new ObjectId().toHexString();
        stubTaggedItem(itemId);
        stubEffectivePermissions(itemId, COLL_RAW, true, false);
        stubTagEntity();

        LinkedHashMap<String, Object> response = controller.createTag(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME, "urgente", itemId, COLL_RAW);

        ArgumentCaptor<ItemDocument> tagCaptor = ArgumentCaptor.forClass(ItemDocument.class);
        verify(mongoDbOutputPort, times(1)).save(tagCaptor.capture(), eq(TENANT), eq(TAG + INSTANCES));

        ItemDocument savedTag = tagCaptor.getValue();
        // L'id deve tornare come stringa esadecimale: il client lo rimanda come header per
        // associare o rimuovere il tag, e un ObjectId serializzato non è utilizzabile.
        assertThat(response.get(PROPERTY_ITEM_ID)).isEqualTo(savedTag.getId().toHexString());
    }

    @Test
    @DisplayName("associateTagItem: utente con il solo permesso di rimozione riceve 403 e nulla viene scritto")
    void associateTag_denied_for_remove_only_user() {
        String itemId = new ObjectId().toHexString();
        stubTaggedItem(itemId);
        String tagId = stubEmptyTag();
        stubEffectivePermissions(itemId, COLL_RAW, false, true);

        assertThatThrownBy(() -> controller.associateTagItem(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME, tagId, itemId, COLL_RAW))
                .isInstanceOf(AccessDeniedBusinessException.class);

        verify(mongoDbOutputPort, never()).update(any(), anyString(), anyString());
    }

    @Test
    @DisplayName("associateTagItem: utente con permesso di aggiunta associa il tag all'item")
    void associateTag_allowed_for_add_only_user() {
        String itemId = new ObjectId().toHexString();
        stubTaggedItem(itemId);
        String tagId = stubEmptyTag();
        stubEffectivePermissions(itemId, COLL_RAW, true, false);

        Boolean result = controller.associateTagItem(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME, tagId, itemId, COLL_RAW);

        assertThat(result).isTrue();
        verify(mongoDbOutputPort).update(any(), eq(TENANT), eq(TAG_COLLECTION));
    }

    @Test
    @DisplayName("removeAssociationTagItem: utente con il solo permesso di aggiunta riceve 403 e l'associazione resta")
    void removeTag_denied_for_add_only_user() {
        String itemId = new ObjectId().toHexString();
        String tagId = stubTagWithAssociationTo(itemId);
        // La collection dell'item si ricava dal riferimento debole dell'associazione.
        stubEffectivePermissions(itemId, COLL_RAW + INSTANCES, true, false);

        assertThatThrownBy(() -> controller.removeAssociationTagItem(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME, tagId, itemId))
                .isInstanceOf(AccessDeniedBusinessException.class);

        verify(mongoDbOutputPort, never()).update(any(), anyString(), anyString());
    }

    @Test
    @DisplayName("removeAssociationTagItem: utente con permesso di rimozione elimina l'associazione")
    void removeTag_allowed_for_remove_only_user() {
        String itemId = new ObjectId().toHexString();
        String tagId = stubTagWithAssociationTo(itemId);
        stubEffectivePermissions(itemId, COLL_RAW + INSTANCES, false, true);

        Boolean result = controller.removeAssociationTagItem(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME, tagId, itemId);

        assertThat(result).isTrue();
        ArgumentCaptor<ItemDocument> docCap = ArgumentCaptor.forClass(ItemDocument.class);
        verify(mongoDbOutputPort).update(docCap.capture(), eq(TENANT), eq(TAG_COLLECTION));
        assertThat((List<?>) docCap.getValue().getData().get(PROPERTY_ENTRIES))
                .as("L'associazione rimossa non deve più comparire nel tag")
                .isEmpty();
    }

    @Test
    @DisplayName("Permessi non risolvibili: la scrittura sui tag è negata (fail-closed)")
    void tag_write_denied_when_permissions_cannot_be_resolved() {
        String itemId = new ObjectId().toHexString();
        stubTaggedItem(itemId);
        // Nessuno stub sui permessi effettivi: il servizio riceve permessi vuoti.
        when(itemUseCase.getEffectiveItemPermissions(anyString(), anyString(), anyString(), anyMap()))
                .thenReturn(new ItemPermissionsDTO());

        assertThatThrownBy(() -> controller.createTag(
                TENANT, GROUP, ROLE, PROFILE_A, USERNAME, "urgente", itemId, COLL_RAW))
                .isInstanceOf(AccessDeniedBusinessException.class);

        verify(mongoDbOutputPort, never()).save(any(ItemDocument.class), anyString(), eq(TAG + INSTANCES));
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
