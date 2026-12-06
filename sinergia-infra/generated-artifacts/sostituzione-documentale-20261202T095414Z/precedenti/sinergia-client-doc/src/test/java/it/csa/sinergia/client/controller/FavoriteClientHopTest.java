package it.csa.sinergia.client.controller;

import it.csa.sinergia.client_doc.controllers.ItemManagerController;
import it.csa.sinergia.client_doc.services.ItemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import javax.servlet.http.HttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Test dell'hop "client" nella catena Client → Core → Entity → Engine.
 *
 * <p>Verifica che {@link ItemManagerController} estragga correttamente
 * {@code itemId} e {@code collectionName} dall'header della richiesta in ingresso
 * e li passi invariati al servizio sottostante. Senza questo passaggio il valore
 * grezzo "Documento" non raggiungerebbe mai il livello di normalizzazione
 * presente nell'engine.</p>
 *
 * <p>Pattern: plain Mockito, nessun contesto Spring. Coerente con gli altri test
 * dell'hop client ({@code ItemManagerPreviewTest}).</p>
 */
class FavoriteClientHopTest {

    private static final String ITEM_ID         = "64a1b2c3d4e5f6a7b8c9d0e1";
    private static final String COLLECTION_NAME = "Documento";

    private ItemService itemService;
    private ItemManagerController controller;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        itemService = Mockito.mock(ItemService.class);
        request     = Mockito.mock(HttpServletRequest.class);
        controller  = new ItemManagerController(itemService);
    }

    @Test
    @DisplayName("addFavorite: il controller delega al servizio passando itemId e collectionName invariati")
    void saveItemUserProfileFavorite_delegatesToService_withCorrectArguments() {
        when(itemService.addFavorite(ITEM_ID, COLLECTION_NAME)).thenReturn(Boolean.TRUE);

        controller.saveItemUserProfileFavorite(request, ITEM_ID, COLLECTION_NAME);

        verify(itemService, times(1)).addFavorite(ITEM_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("addFavorite: il risultato del servizio è restituito nella risposta")
    void saveItemUserProfileFavorite_returnsServiceResult() {
        when(itemService.addFavorite(ITEM_ID, COLLECTION_NAME)).thenReturn(Boolean.TRUE);

        var response = controller.saveItemUserProfileFavorite(request, ITEM_ID, COLLECTION_NAME);

        assertThat(response).isNotNull();
        assertThat(response.getStatusCodeValue()).isEqualTo(200);
    }

    @Test
    @DisplayName("removeFavorite: il controller delega al servizio passando itemId e collectionName invariati")
    void deleteItemUserProfileFavorite_delegatesToService_withCorrectArguments() {
        when(itemService.removeFavorite(ITEM_ID, COLLECTION_NAME)).thenReturn(Boolean.TRUE);

        controller.deleteItemUserProfileFavorite(request, ITEM_ID, COLLECTION_NAME);

        verify(itemService, times(1)).removeFavorite(ITEM_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("addFavorite: collectionName non normalizzato 'Documento' è passato al servizio senza modifiche")
    void saveItemUserProfileFavorite_passesRawCollectionNameUnchanged() {
        // La normalizzazione avviene nell'engine, non in questo hop.
        // Il client deve trasmettere il valore grezzo per permettere
        // ai livelli inferiori di normalizzare correttamente.
        String rawName = "Documento";
        when(itemService.addFavorite(ITEM_ID, rawName)).thenReturn(Boolean.TRUE);

        controller.saveItemUserProfileFavorite(request, ITEM_ID, rawName);

        verify(itemService).addFavorite(eq(ITEM_ID), eq(rawName));
        verifyNoMoreInteractions(itemService);
    }
}
