package it.csa.sinergia.entity.controller;

import it.csa.sinergia.entity.controllers.ItemController;
import it.csa.sinergia.entity.services.ItemService;
import it.csa.sinergia.entity.utils.ConstantsUrl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Test dell'hop "entity" nella catena Client → Core → Entity → Engine.
 *
 * <h2>Perché questo test esiste</h2>
 * <p>L'hop entity è il penultimo prima del motore: il servizio entity deve
 * chiamare l'engine al percorso esatto {@code /ws-impl/tag/favorite}
 * (tramite il path segment {@code /tag/favorite} configurato in
 * {@link ConstantsUrl.Framework#ITEM_ADD_FAVORITE}).
 * Prima della correzione, la costante puntava a un URL errato, causando un
 * 404 → 500 silenzioso lungo tutta la catena.</p>
 *
 * <p>Questo test verifica:</p>
 * <ol>
 *   <li>che il controller deleghi al servizio con {@code itemId} e
 *       {@code collectionName} invariati;</li>
 *   <li>che la costante URL verso l'engine punti al percorso corretto
 *       {@code /tag/favorite} (match con
 *       {@link it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.TagAndFavoriteController}
 *       che mappa {@code /ws-impl/tag/favorite}).</li>
 * </ol>
 *
 * <p>Pattern: plain Mockito, nessun contesto Spring.</p>
 */
class FavoriteEntityHopTest {

    private static final String ITEM_ID         = "64a1b2c3d4e5f6a7b8c9d0e1";
    private static final String COLLECTION_NAME = "Documento";

    private ItemService itemService;
    private ItemController controller;

    @BeforeEach
    void setUp() {
        itemService = Mockito.mock(ItemService.class);
        controller  = new ItemController(itemService);
    }

    // -----------------------------------------------------------------------
    // Controller delegation
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("addFavorite: il controller delega al servizio passando itemId e collectionName invariati")
    void addFavorite_delegatesToService_withCorrectArguments() {
        when(itemService.addFavorite(ITEM_ID, COLLECTION_NAME)).thenReturn(true);

        controller.addFavorite(ITEM_ID, COLLECTION_NAME);

        verify(itemService, times(1)).addFavorite(ITEM_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("addFavorite: la risposta HTTP è 200")
    void addFavorite_returns200() {
        when(itemService.addFavorite(ITEM_ID, COLLECTION_NAME)).thenReturn(true);

        var response = controller.addFavorite(ITEM_ID, COLLECTION_NAME);

        assertThat(response).isNotNull();
        assertThat(response.getStatusCodeValue()).isEqualTo(200);
    }

    @Test
    @DisplayName("removeFavorite: il controller delega al servizio passando itemId e collectionName invariati")
    void removeFavorite_delegatesToService_withCorrectArguments() {
        when(itemService.removeFavorite(ITEM_ID, COLLECTION_NAME)).thenReturn(true);

        controller.removeFavorite(ITEM_ID, COLLECTION_NAME);

        verify(itemService, times(1)).removeFavorite(ITEM_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("addFavorite: collectionName non normalizzato 'Documento' è passato al servizio senza modifiche")
    void addFavorite_passesRawCollectionNameUnchanged() {
        String rawName = "Documento";
        when(itemService.addFavorite(ITEM_ID, rawName)).thenReturn(true);

        controller.addFavorite(ITEM_ID, rawName);

        verify(itemService).addFavorite(eq(ITEM_ID), eq(rawName));
        verifyNoMoreInteractions(itemService);
    }

    // -----------------------------------------------------------------------
    // URL constant — the documented fix
    // -----------------------------------------------------------------------

    /**
     * Verifica che la costante URL verso l'engine punti al percorso corretto.
     *
     * <p>Prima della correzione, la costante usava un percorso errato
     * causando un 404 silenzioso. Il commento nella classe
     * {@link ConstantsUrl} documenta esplicitamente questo difetto e la
     * correzione applicata. Questo test garantisce che una regressione
     * accidentale venga intercettata immediatamente.</p>
     *
     * <p>Il percorso {@code /tag/favorite} in {@code ConstantsUrl.Framework}
     * si compone con la base dell'engine (es. {@code http://localhost:8085/ws-impl})
     * per formare l'URL completo {@code /ws-impl/tag/favorite}, che corrisponde
     * esattamente al mapping di
     * {@code TagAndFavoriteController} nell'engine.</p>
     */
    @Test
    @DisplayName("ConstantsUrl.Framework.ITEM_ADD_FAVORITE punta al percorso /tag/favorite dell'engine")
    void itemAddFavoriteConstant_pointsToCorrectEngineEndpoint() {
        String path = ConstantsUrl.Framework.ITEM_ADD_FAVORITE.getPath();

        assertThat(path)
                .as("La costante deve contenere il percorso corretto verso l'endpoint TagAndFavoriteController")
                .contains("/tag/favorite");

        assertThat(path)
                .as("La costante non deve usare il vecchio percorso /favorite che causava 404 sull'engine")
                .doesNotStartWith("/favorite");
    }

    @Test
    @DisplayName("ConstantsUrl.Framework.ITEM_REMOVE_FAVORITE punta al percorso /tag/favorite dell'engine")
    void itemRemoveFavoriteConstant_pointsToCorrectEngineEndpoint() {
        String path = ConstantsUrl.Framework.ITEM_REMOVE_FAVORITE.getPath();

        assertThat(path)
                .as("La costante per la rimozione deve contenere il percorso corretto verso l'engine")
                .contains("/tag/favorite");
    }
}
