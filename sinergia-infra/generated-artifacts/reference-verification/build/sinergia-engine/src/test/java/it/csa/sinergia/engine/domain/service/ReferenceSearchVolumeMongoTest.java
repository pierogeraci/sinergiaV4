package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchType;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantMongoDatabaseFactory;
import it.csa.sinergia.engine.infrastructure.mapper.*;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.*;

import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.EQ;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.VIRTUAL_FIELD_REFERENCE_SEARCH;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Misura della ricerca per referenza senza criteri al crescere delle destinazioni. Opt-in con
 * -Dsinergia.count.mongoUri=... e -Dsinergia.reference.volumes=10000,50000 (destinazioni; le
 * pratiche sono altrettante). Stampa tempi e dimensioni; non è un test di regressione.
 */
@EnabledIfSystemProperty(named = "sinergia.reference.volumes", matches = ".+")
class ReferenceSearchVolumeMongoTest {
    private static final String TARGET = "Soggetto";
    private static final String SOURCE = "Pratica";
    private static final ObjectId TARGET_OLD = new ObjectId();
    private static final Map<String, Object> USER = Map.of(
            CURRENT_USER, "tester", CURRENT_PROFILE, "profile-1", CURRENT_GROUP, "group-1");

    private static SinergiaProperty reference(String name) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(name);
        property.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        Reference reference = new Reference();
        reference.setId(TARGET_OLD);
        property.setEntityReferenceList(new ArrayList<>(List.of(reference)));
        return property;
    }

    private static SinergiaEntity entity(String name, List<SinergiaPolicy> policies, SinergiaProperty... properties) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(name);
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        entity.setPolicies(new ArrayList<>(policies));
        entity.setPermissions(new ArrayList<SinergiaPermission>());
        entity.setStructuredProperties(new ArrayList<>());
        entity.setContents(new ArrayList<>());
        entity.setProperties(new ArrayList<>(List.of(properties)));
        return entity;
    }

    @Test
    void measure() throws Exception {
        for (String raw : System.getProperty("sinergia.reference.volumes").split(","))
            run(Integer.parseInt(raw.trim()));
    }

    private void run(int volume) throws Exception {
        String database = "refvolume_test_" + UUID.randomUUID().toString().replace("-", "");
        try (MongoClient client = MongoClients.create(System.getProperty("sinergia.count.mongoUri"))) {
            MongoTemplate template = new MongoTemplate(new TenantMongoDatabaseFactory(client, database));
            try {
                measure(volume, database, template);
            } finally {
                client.getDatabase(database).drop();
            }
        }
    }

    private void measure(int volume, String database, MongoTemplate template) throws Exception {
        SinergiaPolicy allow = new SinergiaPolicy();
        allow.setId(new ObjectId());
        allow.setName("allowed");
        SinergiaPolicy deny = new SinergiaPolicy();
        deny.setId(new ObjectId());
        deny.setName("denied");
        SinergiaEntity target = entity(TARGET, List.of(allow, deny));
        SinergiaEntity source = entity(SOURCE, List.of(allow), reference("cliente"), reference("fornitore"));
        SinergiaStructuredProperty rows = new SinergiaStructuredProperty();
        rows.setName("righe");
        rows.setProperties(new ArrayList<>(List.of(reference("soggetto"))));
        source.setStructuredProperties(new ArrayList<>(List.of(rows)));
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        when(entities.findByNameLastVersion(TARGET, database)).thenReturn(target);
        when(entities.findByNameLastVersion(SOURCE, database)).thenReturn(source);
        SinergiaEntity named = new SinergiaEntity();
        named.setEntityName(TARGET);
        when(entities.findByIdNotDeleted(TARGET_OLD, database)).thenReturn(named);
        SinergiaPolicyUseCase policies = mock(SinergiaPolicyUseCase.class);
        when(policies.getAceListFromPolicyList(anyList(), eq(USER), eq(database))).thenAnswer(call ->
                call.<List<SinergiaPolicy>>getArgument(0).contains(allow) ? List.of(new SinergiaAce()) : List.of());
        ItemService service = spy(new ItemService(entities,
                new MongoDbAdapter<ItemDocument>(template, new SearchCriteriaMapper(), new SearchCriteriaPageableMapper()),
                mock(RuleUseCase.class), mock(SinergiaSDKUseCase.class), new ItemDocumentMapper(),
                mock(ProfileManagementInterface.class), mock(RoleManagementInterface.class),
                mock(SinergiaApplicationRoleUseCase.class), mock(GroupManagementInterface.class),
                mock(UserManagementInterface.class), policies, mock(SinergiaPropertyUseCase.class)));
        doReturn(List.of(new LinkedHashMap<>(Map.of("key", TARGET))))
                .when(service).getReferenceSearchEntitiesForProfile(USER, database);
        doReturn(List.of(new LinkedHashMap<>(Map.of("key", SOURCE))))
                .when(service).getAllCustomEntitiesForProfile(USER, database);

        List<String> targets = new ArrayList<>();
        List<Document> docs = new ArrayList<>();
        for (int i = 0; i < volume; i++) {
            ObjectId id = new ObjectId();
            targets.add(id.toHexString());
            SinergiaPolicy policy = i % 10 < 7 ? allow : deny;
            docs.add(new Document("_id", id).append("data", new Document("entityName", TARGET).append("name", "s" + i))
                    .append("taskSummary", new Document("taskId", 1L).append("zoonWorkflowNode",
                            new Document("policyId", policy.getId()).append("policyName", policy.getName()))));
            if (docs.size() == 5000) { template.getCollection(TARGET + "Instances").insertMany(docs); docs = new ArrayList<>(); }
        }
        if (!docs.isEmpty()) template.getCollection(TARGET + "Instances").insertMany(docs);
        docs = new ArrayList<>();
        Random random = new Random(volume);
        for (int i = 0; i < volume; i++) {
            Document data = new Document("entityName", SOURCE).append("oggetto", "p" + i)
                    .append("cliente", new Document("itemId", targets.get(random.nextInt(volume))).append("title", "x"));
            if (i % 3 == 0) data.append("righe", List.of(new Document("soggetto",
                    new Document("itemId", targets.get(random.nextInt(volume))))));
            docs.add(new Document("_id", new ObjectId()).append("data", data));
            if (docs.size() == 5000) { template.getCollection(SOURCE + "Instances").insertMany(docs); docs = new ArrayList<>(); }
        }
        if (!docs.isEmpty()) template.getCollection(SOURCE + "Instances").insertMany(docs);

        Runtime rt = Runtime.getRuntime();
        rt.gc();
        long before = rt.totalMemory() - rt.freeMemory();
        long t0 = System.nanoTime();
        List<ObjectId> ids;
        try {
            ids = service.findReferenceTargetIds(TARGET, List.of(), database, USER);
        } catch (ReferenceSearchLimitException e) {
            System.out.printf("VOLUME targets=%d rejected=%s after %d ms%n", volume, e.getMessage(),
                    (System.nanoTime() - t0) / 1_000_000);
            return;
        }
        long t1 = System.nanoTime();
        long heap = rt.totalMemory() - rt.freeMemory() - before;

        SearchCriteriaDTO request = new SearchCriteriaDTO();
        request.setEntityList(new ArrayList<>(List.of(SOURCE)));
        request.setSearchType(SearchType.NORMAL);
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("entityName", TARGET);
        value.put("criteria", List.of());
        request.setFilters(new ArrayList<>(List.of(new SearchFilter(VIRTUAL_FIELD_REFERENCE_SEARCH, EQ, AND, value))));
        request.setPageNumber(0);
        request.setPageSize(10);
        long t2 = System.nanoTime();
        String outcome;
        int rowsFound = -1;
        long counted = -1;
        try {
            rowsFound = service.search(request, database, USER).size();
            long t3 = System.nanoTime();
            SearchCriteriaDTO count = new SearchCriteriaDTO();
            count.setEntityList(new ArrayList<>(List.of(SOURCE)));
            count.setSearchType(SearchType.NORMAL);
            count.setFilters(new ArrayList<>(List.of(new SearchFilter(VIRTUAL_FIELD_REFERENCE_SEARCH, EQ, AND, value))));
            count.setCountOnly(true);
            count.setCountScope(SearchCriteriaDTO.CountScope.SEARCH);
            counted = service.countSearchItemsByEntity(count, database, USER).get(SOURCE);
            long t4 = System.nanoTime();
            outcome = String.format("page %d ms, count %d ms", (t3 - t2) / 1_000_000, (t4 - t3) / 1_000_000);
        } catch (Exception e) {
            outcome = "FAILED " + e.getClass().getSimpleName() + ": " + String.valueOf(e.getMessage()).lines().findFirst().orElse("");
        }
        // Dimensione indicativa del vincolo: un elemento per identificativo per ciascun percorso.
        long constraintBytes = (long) ids.size() * 3 * 36;
        System.out.printf("VOLUME targets=%d visible=%d select=%d ms heap~%d KB constraint~%d KB rows=%d count=%d %s%n",
                volume, ids.size(), (t1 - t0) / 1_000_000, heap / 1024, constraintBytes / 1024, rowsFound, counted, outcome);
    }
}
