package it.csa.sinergia.engine.integration;

import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantContext;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.web.servlet.MockMvc;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test di integrazione Spring Boot per la funzionalità preferiti (favourites).
 *
 * <h2>Perché questo test esiste</h2>
 * <p>Due difetti silenziosi si nascondevano nella catena reale — il server rispondeva 200
 * ma non salvava nulla:</p>
 * <ol>
 *   <li>{@code updateItemDocument} veniva chiamato con il nome entità grezzo (es. "Documento")
 *       invece di quello normalizzato ("DocumentoInstances"), quindi l'update non trovava
 *       alcun documento.</li>
 *   <li>La rimozione confrontava l'id sbagliato, lasciando il preferito invariato.</li>
 * </ol>
 * <p>Nessun test precedente intercettava una regressione su questi due punti: la chiamata
 * riusciva, ma il documento persistito non cambiava.</p>
 *
 * <h2>Catena esercitata</h2>
 * <pre>
 *   MockMvc HTTP POST/DELETE  (header reali: x-profile-id, x-tenant-id …)
 *       → TagAndFavoriteController   (controller reale, binding degli header)
 *       → TagAndFavoriteService      (servizio reale)
 *       → ItemService.getItemDocument / updateItemDocument
 *           → normalizeCollectionName("Documento") → "DocumentoInstances"
 *           → MongoDbAdapter.findById / update
 *               → TenantMongoDatabaseFactory (tenant switching reale)
 *                   → Flapdoodle embedded MongoDB (persistenza reale in-process)
 *       ← lettura di ritorno via MongoDbOutputPort.findById
 *           → assert sul documento persistito, non solo sul codice HTTP
 * </pre>
 *
 * <h2>Infrastruttura di test</h2>
 * <p>Flapdoodle spring3x avvia MongoDB embedded in-process (nessun Docker, nessun servizio
 * esterno). Basta impostare {@code de.flapdoodle.mongodb.embedded.version}: la libreria
 * intercetta il {@code MongoClient} Spring e lo reindirizza verso l'istanza embedded.
 * Mongock è disabilitato perché il DB embedded è vuoto.</p>
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                // Flapdoodle spring3x rileva questa proprietà, avvia MongoDB 7.0
                // in-process e reindirizza il MongoClient esistente verso di esso.
                "de.flapdoodle.mongodb.embedded.version=7.0.4",
                // Mongock viene disabilitato: il DB embedded è vuoto.
                "mongock.enabled=false",
                // /ws-impl/** è permitAll (SecurityConfig).
                // In modalità keycloak (default) il LocalJwtDecoder non viene creato
                // e non servono le chiavi RSA locali.
        })
@AutoConfigureMockMvc
class FavoriteSpringIntegrationTest {

    // -----------------------------------------------------------------------
    // Costanti del test
    // -----------------------------------------------------------------------

    /**
     * Nome entità grezzo come lo manda il client Angular — intenzionalmente non normalizzato.
     * Il bug fix consiste esattamente nel normalizzarlo internamente prima di scrivere su Mongo.
     */
    private static final String ENTITY_NAME_RAW  = "Documento";

    /** Collection normalizzata: il bug #1 stava qui. */
    private static final String COLLECTION       = ENTITY_NAME_RAW + "Instances";

    /** Collection dei profili — usata per seed e cleanup. */
    private static final String PROFILE_COLL     = "ProfileCollection";

    /** Il tenant corrisponde al database MongoDB selezionato da TenantContext. */
    private static final String TENANT           = "master";
    private static final String GROUP            = "testGroup";
    private static final String ROLE             = "testRole";
    private static final String USERNAME         = "test.user";

    // -----------------------------------------------------------------------
    // Injection
    // -----------------------------------------------------------------------

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;

    /**
     * MongoTemplate iniettato direttamente per il seed dei profili e per leggere
     * il documento persistito nella verifica finale.
     * Usa TenantContext.setDatabase() per commutare il database, esattamente come
     * fa MongoDbAdapter durante le chiamate di servizio reali.
     */
    @Autowired
    private MongoTemplate mongoTemplate;

    // -----------------------------------------------------------------------
    // Stato per-test
    // -----------------------------------------------------------------------

    /** ID del profilo A: costante per poterlo usare negli assert. */
    private ObjectId profileAId;
    /** ID del profilo B: costante per poterlo usare negli assert. */
    private ObjectId profileBId;
    /** ID dell'item di test inserito prima di ogni test. */
    private ObjectId testItemId;

    @BeforeEach
    void setUp() {
        profileAId = new ObjectId();
        profileBId = new ObjectId();
        testItemId = new ObjectId();

        // Seed del profilo A nel database "master" (stesso database usato da TenantContext).
        seedProfile(profileAId, "Profile A");
        seedProfile(profileBId, "Profile B");

        // Seed dell'item con favorite="0" (valore scalare legacy).
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("entityName", ENTITY_NAME_RAW);
        data.put("title",      "Item di test preferiti E2E");
        data.put("favorite",   "0");
        ItemDocument item = new ItemDocument();
        item.setId(testItemId);
        item.setData(data);
        mongoDbOutputPort.save(item, TENANT, COLLECTION);
    }

    @AfterEach
    void tearDown() {
        // Rimuove i dati di test indipendentemente dall'esito.
        TenantContext.setDatabase(TENANT);
        try {
            mongoTemplate.remove(
                    Query.query(Criteria.where("_id").is(testItemId)), COLLECTION);
            mongoTemplate.remove(
                    Query.query(Criteria.where("_id").is(profileAId)), PROFILE_COLL);
            mongoTemplate.remove(
                    Query.query(Criteria.where("_id").is(profileBId)), PROFILE_COLL);
        } finally {
            TenantContext.clear();
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private void seedProfile(ObjectId profileId, String name) {
        ProfileDocument p = new ProfileDocument();
        p.setId(profileId);
        p.setName(name);
        p.setEnabled(true);
        p.setSearchable(false);
        TenantContext.setDatabase(TENANT);
        try {
            mongoTemplate.save(p, PROFILE_COLL);
        } finally {
            TenantContext.clear();
        }
    }

    private org.springframework.test.web.servlet.ResultActions callAddFavorite(String profileId)
            throws Exception {
        return mockMvc.perform(
                post("/ws-impl/tag/favorite")
                        .param("itemId",         testItemId.toHexString())
                        .param("collectionName", ENTITY_NAME_RAW)
                        .header("x-tenant-id",   TENANT)
                        .header("x-group-id",    GROUP)
                        .header("x-role-id",     ROLE)
                        .header("x-profile-id",  profileId)
                        .header("x-username",    USERNAME));
    }

    private org.springframework.test.web.servlet.ResultActions callRemoveFavorite(String profileId)
            throws Exception {
        return mockMvc.perform(
                delete("/ws-impl/tag/favorite")
                        .param("itemId",         testItemId.toHexString())
                        .param("collectionName", ENTITY_NAME_RAW)
                        .header("x-tenant-id",   TENANT)
                        .header("x-group-id",    GROUP)
                        .header("x-role-id",     ROLE)
                        .header("x-profile-id",  profileId)
                        .header("x-username",    USERNAME));
    }

    /**
     * Legge il documento persistito direttamente da MongoDB e ne restituisce
     * la lista preferiti. Una risposta 200 non è sufficiente: questo metodo
     * è la vera verifica che il dato sia stato scritto.
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> readPersistedFavorites() {
        Optional<ItemDocument> opt = mongoDbOutputPort.findById(
                testItemId, TENANT, COLLECTION, ItemDocument.class);
        assertThat(opt).as("Il documento di test deve esistere in MongoDB").isPresent();
        Object raw = opt.get().getData().get("favorite");
        if (!(raw instanceof List)) {
            return List.of();
        }
        return (List<Map<String, Object>>) raw;
    }

    // -----------------------------------------------------------------------
    // Test 1 — addFavorite persiste anche con nome entità non normalizzato
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("addFavorite: il riferimento al profilo è persistito in MongoDB passando il nome entità grezzo")
    void addFavorite_withRawEntityName_persistsProfileReferenceInMongoDB() throws Exception {
        // Chiama l'endpoint reale via MockMvc con collectionName="Documento" (non normalizzato).
        callAddFavorite(profileAId.toHexString()).andExpect(status().isOk());

        // Verifica che il documento persistito contenga il riferimento al profilo.
        List<Map<String, Object>> favorites = readPersistedFavorites();
        assertThat(favorites)
                .as("Deve esserci esattamente un preferito dopo add")
                .hasSize(1);
        assertThat(favorites.get(0))
                .as("Il riferimento deve puntare al profilo passato nell'header x-profile-id")
                .containsEntry("itemId", profileAId.toHexString());
    }

    // -----------------------------------------------------------------------
    // Test 2 — removeFavorite rimuove il riferimento corretto da MongoDB
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("removeFavorite: il riferimento al profilo è rimosso da MongoDB")
    void removeFavorite_removesProfileReferenceFromMongoDB() throws Exception {
        callAddFavorite(profileAId.toHexString()).andExpect(status().isOk());
        assertThat(readPersistedFavorites()).hasSize(1);

        callRemoveFavorite(profileAId.toHexString()).andExpect(status().isOk());

        assertThat(readPersistedFavorites())
                .as("La lista preferiti deve essere vuota dopo la rimozione")
                .isEmpty();
    }

    // -----------------------------------------------------------------------
    // Test 3 — isolamento: il preferito di B sopravvive quando A rimuove il proprio
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Il preferito di B sopravvive in MongoDB quando A rimuove il proprio")
    void profileB_favorite_survives_after_profileA_removes_its_own() throws Exception {
        callAddFavorite(profileAId.toHexString()).andExpect(status().isOk());
        callAddFavorite(profileBId.toHexString()).andExpect(status().isOk());
        assertThat(readPersistedFavorites()).hasSize(2);

        // Solo A rimuove il proprio preferito.
        callRemoveFavorite(profileAId.toHexString()).andExpect(status().isOk());

        List<Map<String, Object>> remaining = readPersistedFavorites();
        assertThat(remaining)
                .as("Deve restare un solo preferito (quello di B)")
                .hasSize(1);
        assertThat(remaining.get(0))
                .as("Il riferimento residuo deve essere quello del profilo B")
                .containsEntry("itemId", profileBId.toHexString());
    }

    // -----------------------------------------------------------------------
    // Test 4 — legacy scalar "0": il servizio deve convertirlo in lista
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("addFavorite: valore scalare legacy '0' è convertito in lista e il preferito persiste")
    void addFavorite_whenFavoriteIsLegacyScalar_convertsToListAndPersists() throws Exception {
        // Pre-condizione: il campo favorite nell'item è "0" (stringa scalare legacy).
        Object rawBefore = mongoDbOutputPort
                .findById(testItemId, TENANT, COLLECTION, ItemDocument.class)
                .get().getData().get("favorite");
        assertThat(rawBefore).isEqualTo("0");

        callAddFavorite(profileAId.toHexString()).andExpect(status().isOk());

        // Dopo add deve essere una lista con un elemento.
        List<Map<String, Object>> favorites = readPersistedFavorites();
        assertThat(favorites)
                .as("Il valore scalare '0' deve essere convertito in una lista")
                .hasSize(1);
        assertThat(favorites.get(0)).containsEntry("itemId", profileAId.toHexString());
    }

    // -----------------------------------------------------------------------
    // Test 5 — ciclo completo: add → remove → MongoDB torna alla lista vuota
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Ciclo add + remove: MongoDB torna alla lista vuota")
    void fullCycle_leavesMongoDB_withEmptyFavoriteList() throws Exception {
        callAddFavorite(profileAId.toHexString()).andExpect(status().isOk());
        assertThat(readPersistedFavorites())
                .as("Dopo add: un preferito").hasSize(1);

        callRemoveFavorite(profileAId.toHexString()).andExpect(status().isOk());
        assertThat(readPersistedFavorites())
                .as("Dopo remove: lista vuota").isEmpty();
    }
}
