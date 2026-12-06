package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.MongoClients;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyType;
import it.csa.sinergia.engine.domain.model.search.*;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.net.ServerSocket;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static it.csa.sinergia.engine.domain.service.FolderInsertSearchTest.property;

/** Mongo isolato, nessuna modifica ai dati dell'applicazione. */
@EnabledIfEnvironmentVariable(named = "WORKFLOW_TEST_MONGOD", matches = ".+")
class FolderInsertSearchMongoTest {
    @TempDir Path temp;

    @Test
    void searchesRealBsonNumbersDatesReferencesAndLegacyValuesWithoutLeakingOtherFields() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Process database = new ProcessBuilder(System.getenv("WORKFLOW_TEST_MONGOD"),
                "--dbpath", temp.toString(), "--bind_ip", "127.0.0.1", "--port", String.valueOf(port),
                "--quiet", "--wiredTigerCacheSizeGB", "0.25")
                .redirectErrorStream(true).redirectOutput(temp.resolve("mongo.log").toFile()).start();
        try (var client = MongoClients.create("mongodb://127.0.0.1:" + port + "/?serverSelectionTimeoutMS=10000")) {
            var collection = client.getDatabase("folder_search_test").getCollection("documents");
            client.getDatabase("folder_search_test").runCommand(new Document("ping", 1));
            SinergiaEntity entity = new SinergiaEntity();
            entity.setProperties(new ArrayList<>(List.of(property("number", ZoonPropertyType.LONG, true),
                    property("amount", ZoonPropertyType.DOUBLE, true),
                    property("date", ZoonPropertyType.DATE, true),
                    property("ref", ZoonPropertyType.WEAKREFERENCE, true),
                    property("hidden", ZoonPropertyType.STRING, false),
                    property("codes", ZoonPropertyType.LONG, true))));
            collection.insertMany(List.of(
                    item("native-number", new Document("number", 1234L)),
                    item("legacy-number", new Document("number", "12345")),
                    item("decimal", new Document("amount", 12.5)),
                    item("native-date", new Document("date", Date.from(java.time.Instant.parse("2026-11-10T00:00:00Z")))),
                    item("legacy-date", new Document("date", "2026-11-10T00:00:00.000Z")),
                    item("reference", new Document("ref", List.of(new Document("title", "EMAIL")
                            .append("itemId", "abcdef012345678901234567").append("secret", "privateword")))),
                    item("reference-object", new Document("ref", new Document("repr", new Document("it", "Referente")))),
                    item("array", new Document("codes", List.of(8123L, 99L))),
                    item("nested-array", new Document("codes", List.of(List.of(7123L)))),
                    item("missing", new Document("hidden", "privateword")),
                    item("malformed", new Document("date", new Document("secret", "privateword"))
                            .append("number", new Document("secret", "privateword")))));
            assertMatches(collection, entity, "123", "native-number", "legacy-number", "array", "nested-array",
                    "reference");
            assertMatches(collection, entity, "12,5", "decimal");
            assertMatches(collection, entity, "10/11/2026", "native-date", "legacy-date");
            assertMatches(collection, entity, "10-11-2026", "native-date", "legacy-date");
            assertMatches(collection, entity, "2026-11-10", "native-date", "legacy-date");
            assertMatches(collection, entity, "email", "reference");
            assertMatches(collection, entity, "referente", "reference-object");
            assertMatches(collection, entity, "privateword");
            assertMatches(collection, entity, ".*");
            assertMatches(collection, entity, "nonexistent");
            // Il vincolo obbligatorio rimane in AND con tutte le alternative.
            SearchCriteria scoped = criteria(entity, "123");
            scoped.getFilters().add(new SearchFilter("_id", SearchOperationType.EQ,
                    SearchLogicalCondition.AND_MANDATORY, "native-number"));
            assertThat(collection.countDocuments(new SearchCriteriaMapper().domainObj2OutputObject(scoped)
                    .getQueryObject())).isEqualTo(1);
        } finally {
            database.destroy();
            if (!database.waitFor(15, TimeUnit.SECONDS)) database.destroyForcibly();
        }
    }

    private static Document item(String id, Document data) { return new Document("_id", id).append("data", data); }

    private static SearchCriteria criteria(SinergiaEntity entity, String text) {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setFilters(new ArrayList<>(FolderInsertSearch.filters(entity, text)));
        return criteria;
    }

    private static void assertMatches(com.mongodb.client.MongoCollection<Document> collection,
                                      SinergiaEntity entity, String text, String... expected) {
        Document query = new SearchCriteriaMapper().domainObj2OutputObject(criteria(entity, text)).getQueryObject();
        List<String> actual = new ArrayList<>();
        collection.find(query).forEach(d -> actual.add(d.getString("_id")));
        assertThat(actual).as("query %s", text).containsExactlyInAnyOrder(expected);
    }
}
