package it.csa.sinergia.engine.integration;

import com.mongodb.client.*;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.service.ItemService;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantMongoDatabaseFactory;
import it.csa.sinergia.engine.infrastructure.mapper.*;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.*;
import it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.ItemController;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.net.ServerSocket;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Real Mongo queries + HTTP contracts, no Docker and no access to application databases. */
@EnabledIfEnvironmentVariable(named = "LOOKUP_TEST_MONGOD", matches = ".+")
class WeakreferenceMongoContractTest {
    @TempDir Path temp;
    Process database;
    MongoClient client;
    MockMvc http;

    @BeforeEach
    void setup() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        database = new ProcessBuilder(System.getenv("LOOKUP_TEST_MONGOD"), "--dbpath", temp.toString(),
                "--bind_ip", "127.0.0.1", "--port", String.valueOf(port), "--quiet")
                .redirectErrorStream(true).redirectOutput(temp.resolve("mongo.log").toFile()).start();
        client = MongoClients.create("mongodb://127.0.0.1:" + port + "/?serverSelectionTimeoutMS=10000");
        client.getDatabase("lookup_test").runCommand(new Document("ping", 1));
        var entities = mock(SinergiaEntityUseCase.class);
        var policies = mock(SinergiaPolicyUseCase.class);
        SinergiaEntity source = entity("source"), base = entity("base"), child = entity("child"), other = entity("other");
        child.setParentId(base.getId());
        SinergiaProperty link = new SinergiaProperty();
        link.setPropertyName("link");
        link.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        link.setEntityReferenceList(new ArrayList<>(List.of(
                new Reference(base.getId(), "base", "", "", true),
                new Reference(other.getId(), "other", "", "", false))));
        link.setFilters("[{\"fieldName\":\"data.region\",\"operationType\":\"EQ\",\"value\":\"IT\"}]");
        source.setProperties(new ArrayList<>(List.of(link)));
        for (SinergiaEntity e : List.of(source, base, child, other)) {
            when(entities.findById(e.getId(), "lookup_test")).thenReturn(e);
            when(entities.findByNameLastVersion(e.getEntityName(), "lookup_test")).thenReturn(e);
            when(entities.findByNameLastVersionAnyStatus(e.getEntityName(), "lookup_test")).thenReturn(e);
        }
        when(entities.findAllSinergiaEntityModel("lookup_test")).thenReturn(List.of(source, base, child, other));
        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setId(new ObjectId());
        policy.setName("restricted");
        other.setPolicies(new ArrayList<>(List.of(policy)));
        when(policies.getAceListFromPolicyList(anyList(), anyMap(), eq("lookup_test"))).thenReturn(List.of());
        insert(base, "base-ok", "IT", "active", 1, true, null);
        insert(base, "region-excluded", "FR", "active", 20, true, null);
        insert(base, "boolean-excluded", "IT", "active", 20, false, null);
        insert(base, "expression-excluded", "IT", "inactive", 1, true, null);
        insert(base, "wrong-title", "IT", "active", 20, true, null);
        insert(child, "child-ok", "IT", "inactive", 8, true, null);
        insert(other, "ace-denied", "IT", "active", 20, true, policy);
        // A record with another entityName in an allowed collection must never leak.
        client.getDatabase("lookup_test").getCollection("baseInstances").insertOne(
                new Document("data", new Document("entityName", "outside").append("title", "Project")
                        .append("region", "IT").append("status", "active").append("enabled", true)));
        // Same collection in another tenant is not queried.
        client.getDatabase("outside_tenant").getCollection("baseInstances").insertOne(
                new Document("data", new Document("entityName", "base").append("title", "Project")
                        .append("region", "IT").append("status", "active").append("enabled", true)));
        var mongo = new MongoDbAdapter<ItemDocument>(
                new MongoTemplate(new TenantMongoDatabaseFactory(client, "lookup_test")),
                new SearchCriteriaMapper(), new SearchCriteriaPageableMapper());
        var mapper = new ItemDocumentMapper();
        var service = new ItemService(entities, mongo, null, null, mapper,
                null, null, null, null, null, policies, null);
        http = MockMvcBuilders.standaloneSetup(new ItemController(service, null, mapper)).build();
    }

    SinergiaEntity entity(String name) {
        SinergiaEntity e = new SinergiaEntity();
        e.setId(new ObjectId());
        e.setEntityName(name);
        e.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        e.setProperties(new ArrayList<>());
        return e;
    }

    void insert(SinergiaEntity entity, String marker, String region, String status, int count,
            boolean enabled, SinergiaPolicy policy) {
        Document data = new Document("entityName", entity.getEntityName()).append("title",
                marker.equals("wrong-title") ? "Unrelated" : "Project").append("marker", marker)
                .append("region", region).append("status", status).append("count", count).append("enabled", enabled);
        Document item = new Document("data", data).append("sinergiaEntityModelId", entity.getId());
        if (policy != null) item.append("taskSummary", new Document("processInstanceId", 1L).append("taskId", 1L)
                .append("zoonWorkflowNode", new Document("policyId", policy.getId())));
        client.getDatabase("lookup_test").getCollection(entity.getEntityName() + "Instances").insertOne(item);
    }

    MockHttpServletRequestBuilder request(boolean post) {
        return request(post, "Pro");
    }

    MockHttpServletRequestBuilder request(boolean post, String text) {
        var request = post ? post("/ws-impl/search/weakReference") : get("/ws-impl/search/weakReference");
        return request.param("entityType", "source").param("propertyName", "link").param("charactersToSearch", text)
                .header("x-tenant-id", "lookup_test").header("x-group-id", "g").header("x-role-id", "r")
                .header("x-profile-id", "p").header("x-username", "u");
    }

    @Test
    void getHonorsConfiguredFiltersScopeTextAndAceAcrossSubtypes() throws Exception {
        http.perform(request(false)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    void postHonorsNestedAndOrWithoutBypassingMandatoryRestrictions() throws Exception {
        http.perform(request(true).contentType(MediaType.APPLICATION_JSON).content("""
                {"filters":[[{"rsqlPF":"status","operator":"==","rsqlSF":"active"},"OR",
                {"fieldName":"data.count","operationType":"GT","value":5}],"AND",
                {"fieldName":"data.enabled","operationType":"EQ","value":true}]}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].marker").value("base-ok"))
                .andExpect(jsonPath("$.items[1].marker").value("child-ok"));
    }

    @Test
    void advancedLookupIgnoresBrowserTargetsAndAppliesTheSameRestrictions() throws Exception {
        http.perform(post("/ws-impl/item/search/paged").param("collectionName", "outside")
                .header("x-tenant-id", "lookup_test").header("x-group-id", "g")
                .header("x-role-id", "r").header("x-profile-id", "p").header("x-username", "u")
                .contentType(MediaType.APPLICATION_JSON).content("""
                {"entityList":["outside"],"filters":[],
                 "sortOrder":{"fieldName":"data.title","direction":"ASC"},
                 "lookupContext":{"entityType":"source","propertyName":"link","charactersToSearch":"Project",
                 "filters":[[{"rsqlPF":"status","operator":"==","rsqlSF":"active"},"OR",
                 {"fieldName":"data.count","operationType":"GT","value":5}],"AND",
                 {"fieldName":"data.enabled","operationType":"EQ","value":true}]}}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].data.marker").value("base-ok"))
                .andExpect(jsonPath("$[1].data.marker").value("child-ok"));
    }

    @Test
    void advancedLookupRejectsNullAndInvalidContextsThroughJsonBinding() throws Exception {
        for (String context : List.of("null", "{}", """
                {"entityType":"source","propertyName":"missing"}
                """, """
                {"entityType":"source","propertyName":"link","filters":null}
                """, """
                {"entityType":"source","propertyName":"link","includeDescendants":true}
                """)) {
            http.perform(post("/ws-impl/item/search/paged")
                    .header("x-tenant-id", "lookup_test").header("x-group-id", "g")
                    .header("x-role-id", "r").header("x-profile-id", "p").header("x-username", "u")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"lookupContext\":" + context + "}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void invalidHttpInputIs400() throws Exception {
        for (String body : List.of("{\"filters\":null}", "{\"filters\":{}}",
                "{\"filters\":[\"OR\"]}", "{\"filters\":[{\"fieldName\":\"$where\",\"operationType\":\"EQ\",\"value\":\"x\"}]}")) {
            http.perform(request(true).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        }
        http.perform(request(false).with(req -> {
            req.setParameter("propertyName", "missing");
            return req;
        })).andExpect(status().isBadRequest());
    }

    @Test
    void realMongoKeysetPagesPreserveRowsAcrossCollectionsAndGetContinuationHeaders() throws Exception {
        var json = new com.fasterxml.jackson.databind.ObjectMapper();
        String cursor = null;
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            Map<String, Object> body = new HashMap<>();
            body.put("limit", 1);
            if (cursor != null) body.put("cursor", cursor);
            var result = http.perform(request(true).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(body))).andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.lastPage").value(i == 3)).andReturn();
            var page = json.readTree(result.getResponse().getContentAsString());
            assertTrue(seen.add(page.path("items").get(0).path("jcrUUID").asText()));
            cursor = page.path("searchId").isNull() ? null : page.path("searchId").asText();
        }
        assertEquals(4, seen.size());
        assertNull(cursor);
        http.perform(request(false).param("limit", "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(header().string("X-Lookup-Last-Page", "false"))
                .andExpect(header().exists("X-Lookup-Cursor"));
        http.perform(request(false).param("limit", "0")).andExpect(status().isBadRequest());
    }

    @Test
    void realMongoScanBudgetContinuesPastThousandsOfWorkflowRowsWithUnresolvedPolicies() throws Exception {
        List<Document> records = new ArrayList<>();
        for (int i = 0; i < 2303; i++) {
            Document record = new Document("data", new Document("entityName", "base")
                    .append("title", "Delayed").append("region", "IT"));
            // No resolvable policy: must be denied even when the entity has no policies.
            if (i < 2300) record.append("taskSummary", new Document("taskId", 1L));
            records.add(record);
        }
        client.getDatabase("lookup_test").getCollection("baseInstances").insertMany(records);
        var json = new com.fasterxml.jackson.databind.ObjectMapper();
        var first = http.perform(request(true, "Delayed")
                .contentType(MediaType.APPLICATION_JSON).content("{\"limit\":2}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.lastPage").value(false)).andReturn();
        String cursor = json.readTree(first.getResponse().getContentAsString()).path("searchId").asText();
        var second = http.perform(request(true, "Delayed")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("limit", 2, "cursor", cursor))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.lastPage").value(false)).andReturn();
        cursor = json.readTree(second.getResponse().getContentAsString()).path("searchId").asText();
        http.perform(request(true, "Delayed")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("limit", 2, "cursor", cursor))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.lastPage").value(true));
    }

    @AfterEach
    void cleanup() throws Exception {
        if (client != null) client.close();
        if (database != null) {
            database.destroy();
            if (!database.waitFor(10, TimeUnit.SECONDS)) database.destroyForcibly().waitFor();
        }
    }
}
