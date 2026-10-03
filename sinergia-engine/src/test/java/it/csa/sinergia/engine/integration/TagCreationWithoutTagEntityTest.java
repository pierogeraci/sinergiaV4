package it.csa.sinergia.engine.integration;

import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantContext;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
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
import org.springframework.test.web.servlet.MvcResult;

import java.util.LinkedHashMap;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test di integrazione Spring Boot che conferma la creazione di un tag funziona
 * anche in assenza di una definizione SinergiaEntity con {@code entityName: "tag"} in MongoDB.
 *
 * <h2>Perché questo test esiste</h2>
 * <p>Il refactoring ha rimosso la dipendenza da {@code SinergiaEntity "tag"}: il tag è ora
 * una risorsa tecnica interna salvata direttamente in {@code tagInstances}, senza passare
 * per il flusso di business (workflow KIE, container). Il test unitario copre il service,
 * ma non il path completo HTTP → controller → service → MongoDB.</p>
 *
 * <p>Questo test verifica end-to-end che:</p>
 * <ol>
 *   <li>La collection {@code SinergiaEntityModel} non contiene alcun documento con
 *       {@code entityName: "tag"}.</li>
 *   <li>La chiamata HTTP {@code POST /ws-impl/tag} restituisce 200 con
 *       {@code data.itemId} valorizzato.</li>
 *   <li>Il documento è effettivamente persistito in {@code tagInstances}.</li>
 *   <li>Nessuna eccezione viene sollevata nella catena.</li>
 * </ol>
 *
 * <h2>Struttura del seed</h2>
 * <p>Il permesso virtuale {@code tag} viene iniettato automaticamente da
 * {@code injectEntityFlagPermissions} quando l'entità ha {@code sinergiaTag: true},
 * senza richiedere policy/ACE configurate esplicitamente. Il seed è perciò minimale:</p>
 * <ul>
 *   <li>{@code SinergiaEntityDocument} "Documento" con {@code sinergiaTag=true, latestVersion=true}</li>
 *   <li>Un {@code ItemDocument} in {@code DocumentoInstances} referenziato nell'entità</li>
 *   <li>Un {@code ProfileDocument} in {@code ProfileCollection}</li>
 * </ul>
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "de.flapdoodle.mongodb.embedded.version=7.0.4",
                "mongock.enabled=false",
        })
@AutoConfigureMockMvc
class TagCreationWithoutTagEntityTest {

    // -----------------------------------------------------------------------
    // Costanti del test
    // -----------------------------------------------------------------------

    private static final String ENTITY_NAME       = "Documento";
    private static final String COLLECTION_ITEMS  = ENTITY_NAME + "Instances";
    private static final String COLLECTION_TAGS   = "tagInstances";
    private static final String COLLECTION_ENTITY = "SinergiaEntityModel";
    private static final String COLLECTION_PROFILE = "ProfileCollection";

    private static final String TENANT   = "master";
    private static final String GROUP    = "testGroup";
    private static final String ROLE     = "testRole";
    private static final String USERNAME = "test.user";

    // -----------------------------------------------------------------------
    // Injection
    // -----------------------------------------------------------------------

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;

    @Autowired
    private MongoTemplate mongoTemplate;

    // -----------------------------------------------------------------------
    // Stato per-test
    // -----------------------------------------------------------------------

    private ObjectId profileId;
    private ObjectId entityId;
    private ObjectId testItemId;
    private ObjectId savedTagId;   // popolato dopo la chiamata, per il cleanup

    @BeforeEach
    void setUp() {
        profileId  = new ObjectId();
        entityId   = new ObjectId();
        testItemId = new ObjectId();

        seedProfile(profileId);
        seedEntity(entityId);
        seedItem(testItemId, entityId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.setDatabase(TENANT);
        try {
            mongoTemplate.remove(Query.query(Criteria.where("_id").is(testItemId)), COLLECTION_ITEMS);
            mongoTemplate.remove(Query.query(Criteria.where("_id").is(entityId)),   COLLECTION_ENTITY);
            mongoTemplate.remove(Query.query(Criteria.where("_id").is(profileId)),  COLLECTION_PROFILE);
            if (savedTagId != null) {
                mongoTemplate.remove(Query.query(Criteria.where("_id").is(savedTagId)), COLLECTION_TAGS);
            }
        } finally {
            TenantContext.clear();
        }
    }

    // -----------------------------------------------------------------------
    // Seed helpers
    // -----------------------------------------------------------------------

    private void seedProfile(ObjectId id) {
        ProfileDocument p = new ProfileDocument();
        p.setId(id);
        p.setName("Test profile");
        p.setLabel("Test Profile Label");
        p.setEnabled(true);
        p.setSearchable(false);
        TenantContext.setDatabase(TENANT);
        try {
            mongoTemplate.save(p, COLLECTION_PROFILE);
        } finally {
            TenantContext.clear();
        }
    }

    /**
     * Definizione dell'entità "Documento" con {@code sinergiaTag=true} e {@code latestVersion=true}.
     * Non ha policy né workflow: l'assenza di policy lascia la lista dei job vuota e
     * {@code injectEntityFlagPermissions} inietta il permesso TAG dal flag {@code sinergiaTag}.
     */
    private void seedEntity(ObjectId id) {
        SinergiaEntityDocument entity = new SinergiaEntityDocument();
        entity.setId(id);
        entity.setEntityName(ENTITY_NAME);
        entity.setLabelSingleIT(ENTITY_NAME);
        entity.setLabelSingleEN(ENTITY_NAME);
        entity.setSinergiaTag(true);
        entity.setLatestVersion(true);
        entity.setSearchable(true);
        entity.setCreatable(true);
        entity.setTenantId(TENANT);
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        TenantContext.setDatabase(TENANT);
        try {
            mongoTemplate.save(entity, COLLECTION_ENTITY);
        } finally {
            TenantContext.clear();
        }
    }

    /**
     * Item di test nella collection dell'entità. Il campo {@code data.entityName} è usato
     * da {@code getLatestEntity} per risolvere la definizione corrente; {@code sinergiaEntityModelId}
     * è usato da {@code resolveEntityForItem} per la prima lookup per id.
     */
    private void seedItem(ObjectId id, ObjectId entityDocId) {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("entityName", ENTITY_NAME);
        data.put("title", "Item di test creazione tag");
        data.put("favorite", "0");

        ItemDocument item = new ItemDocument();
        item.setId(id);
        item.setTenantId(TENANT);
        item.setSinergiaEntityModelId(entityDocId);
        item.setData(data);

        mongoDbOutputPort.save(item, TENANT, COLLECTION_ITEMS);
    }

    // -----------------------------------------------------------------------
    // Test
    // -----------------------------------------------------------------------

    /**
     * Pre-condizione: la collection {@code SinergiaEntityModel} non deve contenere
     * alcun documento con {@code entityName: "tag"}.
     *
     * <p>Il refactoring ha rimosso il seed dello script {@code seed-tag-entity.js}:
     * questo assert verifica che la pre-condizione regga anche nell'ambiente di test
     * con DB embedded e mongock disabilitato (nessuna migrazione, nessun seed).</p>
     */
    private void assertNoTagEntityInMongo() {
        TenantContext.setDatabase(TENANT);
        try {
            long count = mongoTemplate.count(
                    Query.query(Criteria.where("entityName").is("tag")),
                    COLLECTION_ENTITY);
            assertThat(count)
                    .as("SinergiaEntityModel non deve contenere alcun documento con entityName='tag': "
                            + "il tag è una risorsa tecnica interna e non richiede una definizione")
                    .isZero();
        } finally {
            TenantContext.clear();
        }
    }

    @Test
    @DisplayName("createTag: restituisce 200 con itemId valorizzato in assenza di SinergiaEntity 'tag' in Mongo")
    void createTag_succeedsWithoutTagEntityDefinitionInMongo() throws Exception {
        // Pre-condizione esplicita: nessuna SinergiaEntity "tag" nel DB.
        assertNoTagEntityInMongo();

        // Chiama l'endpoint reale via MockMvc.
        MvcResult result = mockMvc.perform(
                        post("/ws-impl/tag")
                                .param("tag",            "urgente")
                                .param("itemId",         testItemId.toHexString())
                                .param("collectionName", ENTITY_NAME)
                                .header("x-tenant-id",   TENANT)
                                .header("x-group-id",    GROUP)
                                .header("x-role-id",     ROLE)
                                .header("x-profile-id",  profileId.toHexString())
                                .header("x-username",    USERNAME))
                .andExpect(status().isOk())
                .andReturn();

        // Estrae l'itemId dalla risposta JSON.
        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody)
                .as("La risposta deve contenere il campo itemId")
                .contains("itemId");

        // Ricava il valore di itemId dal JSON grezzo (es. {"itemId":"<hex>"}).
        String tagItemId = extractItemId(responseBody);
        assertThat(tagItemId)
                .as("data.itemId deve essere una stringa hex non vuota")
                .isNotBlank()
                .matches("[0-9a-f]{24}");

        savedTagId = new ObjectId(tagItemId);

        // Verifica che il documento sia stato effettivamente persisto in tagInstances.
        Optional<ItemDocument> savedTag =
                mongoDbOutputPort.findById(savedTagId, TENANT, COLLECTION_TAGS, ItemDocument.class);
        assertThat(savedTag)
                .as("Il documento tag deve esistere in tagInstances dopo la creazione")
                .isPresent();

        // Verifica che data.itemId coincida con l'_id del documento stesso.
        Object persistedItemId = savedTag.get().getData().get("itemId");
        assertThat(persistedItemId)
                .as("data.itemId deve coincidere con l'_id del documento tag persistito")
                .isEqualTo(tagItemId);

        // Post-condizione: la creazione del tag non ha aggiunto SinergiaEntity "tag".
        assertNoTagEntityInMongo();
    }

    /**
     * Estrae il valore del campo {@code itemId} dal JSON restituito dall'endpoint.
     * Il payload è sempre nella forma {@code {"itemId":"<hex>"}}: si evita di
     * aggiungere una dipendenza Jackson solo per questo.
     */
    private static String extractItemId(String json) {
        int keyIdx = json.indexOf("\"itemId\"");
        assertThat(keyIdx).as("Il campo itemId deve essere presente nel JSON di risposta").isNotNegative();
        int colonIdx = json.indexOf(':', keyIdx);
        int startQuote = json.indexOf('"', colonIdx);
        int endQuote = json.indexOf('"', startQuote + 1);
        return json.substring(startQuote + 1, endQuote);
    }
}
