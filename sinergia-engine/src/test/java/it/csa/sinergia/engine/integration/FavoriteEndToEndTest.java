package it.csa.sinergia.engine.integration;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Test di integrazione end-to-end per la funzionalità preferiti.
 *
 * <p><strong>Perché questo test esiste</strong><br>
 * Due difetti silenziosi erano nascosti nella catena reale (risposta 200, nessun effetto):
 * <ol>
 *   <li>Il collectionName "Documento" non veniva normalizzato in "DocumentoInstances"
 *       prima della scrittura su MongoDB → l'update non trovava il documento.</li>
 *   <li>La rimozione confrontava l'id sbagliato, quindi non rimuoveva mai nulla.</li>
 * </ol>
 * Questo test usa la catena reale completa:
 * <pre>
 *   HTTP POST/DELETE → TagAndFavoriteController → TagAndFavoriteService
 *       → ItemService.updateItemDocument (normalizzazione collection)
 *       → MongoDB reale (DocumentoInstances)
 * </pre>
 * e verifica il documento persistito tramite lettura diretta su MongoDB,
 * non solo che la risposta HTTP sia {@code true}.</p>
 *
 * <p><strong>Pre-requisiti</strong><br>
 * Il test richiede che lo zoon-engine sia in esecuzione su {@code localhost:8085}
 * con {@code AUTH_MODE=local} e che MongoDB sia raggiungibile su
 * {@code localhost:27017/master}. Se uno dei due non è disponibile, il test
 * viene saltato automaticamente ({@code assumeTrue}).</p>
 *
 * <p>Lanciare con:
 * <pre>
 *   mvn test -Dgroups=live -pl zoon-engine
 * </pre>
 * </p>
 */
@Tag("live")
class FavoriteEndToEndTest {

    private static final String ENGINE_BASE_URL = "http://localhost:8085";
    private static final String MONGO_URI       = "mongodb://localhost:27017";
    private static final String DB_NAME         = "master";
    private static final String COLLECTION      = "DocumentoInstances";

    /** Nome entità grezzo come lo manda il client Angular. */
    private static final String ENTITY_NAME_RAW = "Documento";
    private static final String TENANT          = "master";
    private static final String GROUP           = "testGroup";
    private static final String ROLE            = "testRole";
    private static final String PROFILE_A       = new ObjectId().toHexString();
    private static final String PROFILE_B       = new ObjectId().toHexString();
    private static final String USERNAME        = "test.user";

    private MongoClient mongoClient;
    private MongoCollection<Document> itemCollection;
    private RestTemplate http;
    private ObjectId testItemId;

    @BeforeEach
    void setUp() {
        // Salta il test se MongoDB non è raggiungibile.
        try {
            mongoClient = MongoClients.create(MONGO_URI);
            MongoDatabase db = mongoClient.getDatabase(DB_NAME);
            db.runCommand(new Document("ping", 1));
            itemCollection = db.getCollection(COLLECTION);
        } catch (Exception e) {
            assumeTrue(false, "MongoDB non disponibile su " + MONGO_URI + " — test saltato: " + e.getMessage());
        }

        // Salta il test se lo zoon-engine non è in ascolto.
        try {
            new RestTemplate().getForEntity(ENGINE_BASE_URL + "/actuator/health", String.class);
        } catch (Exception e) {
            assumeTrue(false, "Zoon-engine non disponibile su " + ENGINE_BASE_URL + " — test saltato: " + e.getMessage());
        }

        http = new RestTemplate();

        // Inserisce un item di test direttamente in MongoDB, con favorite = "0" (legacy scalar).
        testItemId = new ObjectId();
        Document itemDoc = new Document("_id", testItemId)
                .append("data", new Document()
                        .append("entityName", ENTITY_NAME_RAW)
                        .append("favorite", "0")
                        .append("title", "Item di test preferiti E2E"));
        itemCollection.insertOne(itemDoc);
    }

    @AfterEach
    void tearDown() {
        // Pulizia: rimuove l'item di test indipendentemente dall'esito.
        if (itemCollection != null && testItemId != null) {
            itemCollection.deleteOne(new Document("_id", testItemId));
        }
        if (mongoClient != null) {
            mongoClient.close();
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private HttpHeaders headers(String profileId) {
        HttpHeaders h = new HttpHeaders();
        h.set("x-tenant-id",  TENANT);
        h.set("x-group-id",   GROUP);
        h.set("x-role-id",    ROLE);
        h.set("x-profile-id", profileId);
        h.set("x-username",   USERNAME);
        return h;
    }

    private URI favoriteUri(String itemId, String collectionName) {
        return UriComponentsBuilder.fromHttpUrl(ENGINE_BASE_URL + "/ws-impl/tag/favorite")
                .queryParam("itemId", itemId)
                .queryParam("collectionName", collectionName)
                .build().toUri();
    }

    private Document readPersistedItem() {
        return itemCollection.find(new Document("_id", testItemId)).first();
    }

    @SuppressWarnings("unchecked")
    private List<Document> readFavoriteList() {
        Document doc = readPersistedItem();
        assertThat(doc).as("Il documento di test deve esistere in MongoDB").isNotNull();
        Object favorite = doc.get("data", Document.class).get("favorite");
        if (!(favorite instanceof List)) {
            return List.of();
        }
        return (List<Document>) favorite;
    }

    // -----------------------------------------------------------------------
    // Test 1: addFavorite con collectionName non normalizzato
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("addFavorite: il riferimento al profilo è persisto in MongoDB usando il nome entità grezzo")
    void addFavorite_persists_profile_reference_in_mongodb() {
        // Chiama l'endpoint reale con collectionName = "Documento" (non normalizzato).
        ResponseEntity<Boolean> response = http.exchange(
                favoriteUri(testItemId.toHexString(), ENTITY_NAME_RAW),
                HttpMethod.POST,
                new HttpEntity<>(headers(PROFILE_A)),
                Boolean.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isTrue();

        // Legge il documento direttamente da MongoDB e verifica il riferimento al profilo.
        List<Document> favorites = readFavoriteList();
        assertThat(favorites)
                .as("La lista preferiti deve contenere esattamente un riferimento dopo add")
                .hasSize(1);
        assertThat(favorites.get(0).getString("itemId"))
                .as("Il riferimento deve puntare all'id del profilo passato nell'header X-Profile-Id")
                .isEqualTo(PROFILE_A);
    }

    // -----------------------------------------------------------------------
    // Test 2: removeFavorite — rimozione effettiva da MongoDB
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("removeFavorite: il riferimento al profilo è rimosso da MongoDB")
    void removeFavorite_removes_profile_reference_from_mongodb() {
        // Pre-condizione: aggiungi prima il preferito.
        http.exchange(favoriteUri(testItemId.toHexString(), ENTITY_NAME_RAW),
                HttpMethod.POST, new HttpEntity<>(headers(PROFILE_A)), Boolean.class);
        assertThat(readFavoriteList()).hasSize(1);

        // Rimuovi il preferito via endpoint DELETE.
        ResponseEntity<Boolean> response = http.exchange(
                favoriteUri(testItemId.toHexString(), ENTITY_NAME_RAW),
                HttpMethod.DELETE,
                new HttpEntity<>(headers(PROFILE_A)),
                Boolean.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();

        // Verifica la rimozione leggendo direttamente da MongoDB.
        List<Document> favorites = readFavoriteList();
        assertThat(favorites)
                .as("La lista preferiti deve essere vuota dopo la rimozione")
                .isEmpty();
    }

    // -----------------------------------------------------------------------
    // Test 3: il preferito di B sopravvive quando A rimuove il proprio
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Il preferito di B sopravvive in MongoDB quando A rimuove il proprio")
    void profileB_favorite_survives_after_profileA_removes_its_own() {
        // Aggiungi preferiti per A e B.
        http.exchange(favoriteUri(testItemId.toHexString(), ENTITY_NAME_RAW),
                HttpMethod.POST, new HttpEntity<>(headers(PROFILE_A)), Boolean.class);
        http.exchange(favoriteUri(testItemId.toHexString(), ENTITY_NAME_RAW),
                HttpMethod.POST, new HttpEntity<>(headers(PROFILE_B)), Boolean.class);
        assertThat(readFavoriteList()).hasSize(2);

        // Solo A rimuove il proprio preferito.
        http.exchange(favoriteUri(testItemId.toHexString(), ENTITY_NAME_RAW),
                HttpMethod.DELETE, new HttpEntity<>(headers(PROFILE_A)), Boolean.class);

        // Verifica che B sia ancora presente in MongoDB.
        List<Document> favorites = readFavoriteList();
        assertThat(favorites).hasSize(1);
        assertThat(favorites.get(0).getString("itemId"))
                .as("Il riferimento residuo deve essere quello del profilo B")
                .isEqualTo(PROFILE_B);
    }

    // -----------------------------------------------------------------------
    // Test 4: ciclo completo add → remove — MongoDB torna allo stato iniziale
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Ciclo add+remove: MongoDB torna alla lista vuota")
    void full_cycle_leaves_mongodb_with_empty_favorite_list() {
        http.exchange(favoriteUri(testItemId.toHexString(), ENTITY_NAME_RAW),
                HttpMethod.POST, new HttpEntity<>(headers(PROFILE_A)), Boolean.class);
        List<Document> afterAdd = readFavoriteList();
        assertThat(afterAdd).as("Dopo add: un preferito").hasSize(1);

        http.exchange(favoriteUri(testItemId.toHexString(), ENTITY_NAME_RAW),
                HttpMethod.DELETE, new HttpEntity<>(headers(PROFILE_A)), Boolean.class);
        List<Document> afterRemove = readFavoriteList();
        assertThat(afterRemove).as("Dopo remove: nessun preferito").isEmpty();
    }
}
