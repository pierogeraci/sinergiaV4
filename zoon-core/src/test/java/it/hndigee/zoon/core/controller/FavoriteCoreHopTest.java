package it.hndigee.zoon.core.controller;

import it.hndigee.zoon.core.controllers.JcrEntityManagerController;
import it.hndigee.zoon.core.services.JcrEntityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Test dell'hop "core" nella catena Client → Core → Entity → Engine.
 *
 * <p>Verifica che {@link JcrEntityManagerController} estragga correttamente
 * {@code itemId} e {@code collectionName} dall'header della richiesta e li
 * passi invariati al servizio ({@link JcrEntityService}) che li propagherà
 * verso il livello entity. La propagazione degli header di autenticazione
 * (es. {@code x-profile-id}) verso il livello inferiore è gestita dalla
 * {@code RestTemplateB2B} attraverso il meccanismo {@code copyHeaderIfPresent}
 * configurato in {@code application.yml} — non occorre testarla qui poiché
 * non dipende da questa classe di servizio.</p>
 *
 * <p>Pattern: plain Mockito, nessun contesto Spring.</p>
 */
class FavoriteCoreHopTest {

    private static final String ITEM_ID         = "64a1b2c3d4e5f6a7b8c9d0e1";
    private static final String COLLECTION_NAME = "Documento";

    private JcrEntityService service;
    private JcrEntityManagerController controller;

    @BeforeEach
    void setUp() {
        service    = Mockito.mock(JcrEntityService.class);
        controller = new JcrEntityManagerController(service);
    }

    @Test
    @DisplayName("addFavorite: il controller delega al servizio passando itemId e collectionName invariati")
    void saveItemUserProfileFavorite_delegatesToService_withCorrectArguments() {
        when(service.addFavorite(ITEM_ID, COLLECTION_NAME)).thenReturn(Boolean.TRUE);

        controller.saveItemUserProfileFavorite(ITEM_ID, COLLECTION_NAME);

        verify(service, times(1)).addFavorite(ITEM_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("addFavorite: la risposta HTTP è 200")
    void saveItemUserProfileFavorite_returns200() {
        when(service.addFavorite(ITEM_ID, COLLECTION_NAME)).thenReturn(Boolean.TRUE);

        var response = controller.saveItemUserProfileFavorite(ITEM_ID, COLLECTION_NAME);

        assertThat(response).isNotNull();
        assertThat(response.getStatusCodeValue()).isEqualTo(200);
    }

    @Test
    @DisplayName("removeFavorite: il controller delega al servizio passando itemId e collectionName invariati")
    void deleteItemUserProfileFavorite_delegatesToService_withCorrectArguments() {
        when(service.removeFavorite(ITEM_ID, COLLECTION_NAME)).thenReturn(Boolean.TRUE);

        controller.deleteItemUserProfileFavorite(ITEM_ID, COLLECTION_NAME);

        verify(service, times(1)).removeFavorite(ITEM_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("addFavorite: collectionName non normalizzato 'Documento' è passato al servizio senza modifiche")
    void saveItemUserProfileFavorite_passesRawCollectionNameUnchanged() {
        // La normalizzazione avviene nell'engine; ogni hop intermedio deve
        // trasmettere il valore grezzo senza modifiche.
        String rawName = "Documento";
        when(service.addFavorite(ITEM_ID, rawName)).thenReturn(Boolean.TRUE);

        controller.saveItemUserProfileFavorite(ITEM_ID, rawName);

        verify(service).addFavorite(eq(ITEM_ID), eq(rawName));
        verifyNoMoreInteractions(service);
    }
}
