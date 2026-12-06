package it.csa.sinergia.engine.infrastructure.persistence;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantMongoDatabaseFactory;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaPageableMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lo storico delle policy deve trovare anche le versioni chiuse (endDate valorizzata), che gli
 * altri metodi di lettura escludono. Mongo reale, opt-in con
 * -Dsinergia.count.mongoUri=mongodb://127.0.0.1:PORT; usa e cancella un database casuale.
 */
@EnabledIfSystemProperty(named = "sinergia.count.mongoUri", matches = ".+")
class HistoricalPolicyQueryMongoTest {

    private static final String COLLECTION = "SinergiaEntityModel";
    private MongoClient client;
    private String database;
    private MongoDbAdapter<SinergiaEntityDocument> adapter;

    @BeforeEach
    void setup() {
        database = "policy_history_test_" + UUID.randomUUID().toString().replace("-", "");
        client = MongoClients.create(System.getProperty("sinergia.count.mongoUri"));
        MongoTemplate template = new MongoTemplate(new TenantMongoDatabaseFactory(client, database));
        adapter = new MongoDbAdapter<>(template, new SearchCriteriaMapper(), new SearchCriteriaPageableMapper());
    }

    @AfterEach
    void cleanup() {
        if (client != null) {
            client.getDatabase(database).drop();
            client.close();
        }
    }

    private static Document version(String entityName, ObjectId policyId, String policyName, Date endDate) {
        return new Document("_id", new ObjectId())
                .append("entityName", entityName)
                .append("endDate", endDate)
                .append("policies", List.of(new Document("_id", policyId).append("name", policyName)
                        .append("aces", List.of())));
    }

    @Test
    void findsPolicyIdInClosedVersionsOfTheSameEntityOnly() {
        ObjectId oldId = new ObjectId("6b0d632d4e1f422352d86e5b");
        ObjectId currentId = new ObjectId();
        client.getDatabase(database).getCollection(COLLECTION).insertMany(List.of(
                version("folder", oldId, "policy_cartella", new Date()),
                version("folder", currentId, "policy_cartella", null),
                version("altra", oldId, "omonima", new Date())));

        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("entityName", "folder");
        filter.put("policies._id", oldId);
        List<SinergiaEntityDocument> found = adapter.findAllVersionsByFieldsEqualTo(
                filter, database, COLLECTION, SinergiaEntityDocument.class, "entityName", "policies");

        assertThat(found).hasSize(1);
        assertThat(found.get(0).getEntityName()).isEqualTo("folder");
        assertThat(found.get(0).getPolicies()).singleElement().satisfies(policy -> {
            assertThat(policy.getId()).isEqualTo(oldId);
            assertThat(policy.getName()).isEqualTo("policy_cartella");
            assertThat(policy.getKey()).isNull();
        });

        filter.put("policies._id", new ObjectId());
        assertThat(adapter.findAllVersionsByFieldsEqualTo(
                filter, database, COLLECTION, SinergiaEntityDocument.class, "entityName", "policies")).isEmpty();
    }
}
