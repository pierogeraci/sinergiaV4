package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantMongoDatabaseFactory;
import it.csa.sinergia.engine.infrastructure.mapper.*;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.*;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Selezione delle istanze destinazione su Mongo reale, senza dati applicativi. Opt-in con
 * -Dsinergia.count.mongoUri=mongodb://127.0.0.1:PORT; crea e cancella solo database casuali.
 */
@EnabledIfSystemProperty(named = "sinergia.count.mongoUri", matches = ".+")
class ReferenceTargetsMongoTest {
    private static final String ENTITY = "Soggetto";
    private static final int TOTAL = 1300;
    private static final String CITY_A = new ObjectId().toHexString();
    private static final String CITY_B = new ObjectId().toHexString();
    private static final Map<String, Object> USER = Map.of(
            CURRENT_USER, "tester", CURRENT_PROFILE, "profile-1", CURRENT_GROUP, "group-1");
    private MongoClient client;
    private String database;
    private MongoTemplate template;
    private ItemService service;
    private SinergiaPolicy allow;
    private SinergiaPolicy partial;
    private SinergiaPolicy deny;
    private final List<ObjectId> ids = new ArrayList<>();

    private static SinergiaProperty property(String name, SinergiaProperty.ZoonPropertyType type) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(name);
        property.setType(type);
        property.setSearchable(true);
        return property;
    }

    private static SinergiaPolicy policy(String name) {
        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setId(new ObjectId());
        policy.setName(name);
        return policy;
    }

    private static SinergiaPermission permission(String name, String... readable) {
        SinergiaPermission permission = new SinergiaPermission();
        permission.setId(new ObjectId());
        permission.setName(name);
        permission.setReadableComponent(Arrays.stream(readable).map(field -> {
            Component component = new Component();
            component.setName(field);
            return component;
        }).toList());
        return permission;
    }

    @BeforeEach
    void setup() {
        database = "reftarget_test_" + UUID.randomUUID().toString().replace("-", "");
        client = MongoClients.create(System.getProperty("sinergia.count.mongoUri"));
        template = new MongoTemplate(new TenantMongoDatabaseFactory(client, database));
        MongoDbAdapter<ItemDocument> adapter =
                new MongoDbAdapter<>(template, new SearchCriteriaMapper(), new SearchCriteriaPageableMapper());
        allow = policy("allowed");
        partial = policy("partial");
        deny = policy("denied");
        SinergiaPermission full = permission("full", "name", "secret", "code", "active", "city");
        SinergiaPermission nameOnly = permission("nameOnly", "name");
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY);
        entity.setPolicies(new ArrayList<>(List.of(allow, partial, deny)));
        entity.setPermissions(new ArrayList<>(List.of(full, nameOnly)));
        entity.setStructuredProperties(new ArrayList<>());
        entity.setContents(new ArrayList<>());
        entity.setProperties(new ArrayList<>(List.of(
                property("name", SinergiaProperty.ZoonPropertyType.STRING),
                property("secret", SinergiaProperty.ZoonPropertyType.STRING),
                property("code", SinergiaProperty.ZoonPropertyType.LONG),
                property("active", SinergiaProperty.ZoonPropertyType.BOOLEAN),
                property("city", SinergiaProperty.ZoonPropertyType.WEAKREFERENCE))));
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        when(entities.findByNameLastVersion(ENTITY, database)).thenReturn(entity);
        SinergiaPolicyUseCase policies = mock(SinergiaPolicyUseCase.class);
        when(policies.getAceListFromPolicyList(anyList(), eq(USER), eq(database))).thenAnswer(call ->
                call.<List<SinergiaPolicy>>getArgument(0).stream().anyMatch(p -> p == allow || p == partial)
                        ? List.of(new SinergiaAce()) : List.of());
        when(policies.getJobListFromPolicyList(anyList(), eq(USER), eq(database))).thenAnswer(call ->
                call.<List<SinergiaPolicy>>getArgument(0).stream().map(p -> {
                    SinergiaJob job = new SinergiaJob();
                    job.setJobName(p.getName());
                    return job;
                }).toList());
        when(policies.resolveJobsAgainstEntityDefinition(anyList(), same(entity)))
                .thenAnswer(call -> call.getArgument(0));
        when(policies.getPermissionListFromJobList(anyList())).thenAnswer(call ->
                call.<List<SinergiaJob>>getArgument(0).stream().flatMap(job -> switch (job.getJobName()) {
                    case "allowed" -> java.util.stream.Stream.of(full);
                    case "partial" -> java.util.stream.Stream.of(nameOnly);
                    default -> java.util.stream.Stream.<SinergiaPermission>empty();
                }).toList());
        service = spy(new ItemService(entities, adapter, mock(RuleUseCase.class),
                mock(SinergiaSDKUseCase.class), new ItemDocumentMapper(), mock(ProfileManagementInterface.class),
                mock(RoleManagementInterface.class), mock(SinergiaApplicationRoleUseCase.class),
                mock(GroupManagementInterface.class), mock(UserManagementInterface.class), policies,
                mock(SinergiaPropertyUseCase.class)));
        doReturn(List.of(new LinkedHashMap<>(Map.of("key", ENTITY))))
                .when(service).getReferenceSearchEntitiesForProfile(USER, database);
        seed();
    }

    @AfterEach
    void cleanup() {
        if (client != null) {
            client.getDatabase(database).drop();
            client.close();
        }
    }

    /** 0-699 negati (i primi blocchi interi), 700-999 ammessi, 1000-1199 parziali, poi senza workflow. */
    private static SinergiaPolicy policyOf(int i, ReferenceTargetsMongoTest t) {
        return i < 700 ? t.deny : i < 1000 ? t.allow : i < 1200 ? t.partial : null;
    }

    private static boolean shared(int i) {
        return i < 700 && i % 100 == 7;
    }

    private static boolean otherEntity(int i) {
        return i % 50 == 1;
    }

    private static boolean retired(int i) {
        return i % 97 == 0;
    }

    private void seed() {
        List<Document> rows = new ArrayList<>();
        for (int i = 0; i < TOTAL; i++) {
            ObjectId id = new ObjectId();
            ids.add(id);
            Document data = new Document("entityName", otherEntity(i) ? "Altro" : ENTITY)
                    .append("name", "n" + (i % 10))
                    .append("secret", i % 2 == 0 ? "s" : "x")
                    .append("code", (long) i)
                    .append("active", i % 3 == 0)
                    .append("city", new Document("itemId", i % 4 == 0 ? CITY_A : CITY_B)
                            .append("title", i % 4 == 0 ? "stale-B" : "stale-A"));
            if (shared(i))
                data.append("collaborators", List.of(new Document("profileId", "profile-1").append("permission", "read")));
            Document doc = new Document("_id", id).append("data", data);
            SinergiaPolicy policy = policyOf(i, this);
            if (policy != null)
                doc.append("taskSummary", new Document("taskId", (long) i)
                        .append("zoonWorkflowNode", new Document("policyId", policy.getId()).append("policyName", policy.getName())));
            if (retired(i)) doc.append("endDate", new Date());
            rows.add(doc);
        }
        // Inserimento in ordine inverso: l'ordine naturale non deve sostituire il cursore su _id.
        Collections.reverse(rows);
        template.getCollection(ENTITY + "Instances").insertMany(rows);
    }

    private boolean visible(int i) {
        return !otherEntity(i) && !retired(i) && (policyOf(i, this) != deny || shared(i));
    }

    /** Campi leggibili: tutti con la policy completa, senza workflow (tutte le policy) o se condiviso. */
    private boolean readsAll(int i) {
        return policyOf(i, this) != partial;
    }

    private List<ObjectId> expected(IntPredicate match) {
        return IntStream.range(0, TOTAL).filter(i -> visible(i) && match.test(i)).mapToObj(ids::get).toList();
    }

    private List<ObjectId> find(SearchFilter... criteria) {
        return service.findReferenceTargetIds(ENTITY, List.of(criteria), database, USER);
    }

    @Test
    void emptyCriteriaReturnEveryAuthorizedInstancePastDeniedBatches() {
        List<ObjectId> result = find();
        assertThat(result).isEqualTo(expected(i -> true)).doesNotHaveDuplicates().isSorted();
        assertThat(result).hasSizeGreaterThan(ItemService.REFERENCE_TARGET_BATCH)
                .anySatisfy(id -> assertThat(ids.indexOf(id)).isLessThan(700));
    }

    @Test
    void allCriteriaMustHoldOnTheSameReadableInstance() {
        assertThat(find(new SearchFilter("data.name", CONTAINS, AND, "N3")))
                .isEqualTo(expected(i -> i % 10 == 3));
        assertThat(find(new SearchFilter("data.secret", EQ, AND, "s")))
                .isEqualTo(expected(i -> i % 2 == 0 && readsAll(i)));
        assertThat(find(new SearchFilter("data.city.itemId", EQ, AND, CITY_A),
                new SearchFilter("data.code", GTE, AND, 650),
                new SearchFilter("data.code", LT, AND, 1250),
                new SearchFilter("data.active", EQ, AND, true)))
                .isEqualTo(expected(i -> i % 4 == 0 && i >= 650 && i < 1250 && i % 3 == 0 && readsAll(i)));
        assertThat(find(new SearchFilter("data.city.itemId", IN, AND, List.of(CITY_A, CITY_B))))
                .isEqualTo(expected(this::readsAll));
        assertThat(find(new SearchFilter("data.name", EQ, AND, "missing"))).isEmpty();
    }

    @Test
    void limitsStopTheScanWithExplicitCodesInsteadOfPartialLists() {
        int visible = expected(i -> true).size();
        service.setReferenceSearchLimits(visible, TOTAL, 1);
        assertThat(find()).hasSize(visible);
        service.setReferenceSearchLimits(visible - 1, TOTAL, 1);
        assertThatThrownBy(this::find).isInstanceOf(ReferenceSearchLimitException.class)
                .hasMessage(ReferenceSearchLimitException.TOO_MANY_TARGETS);
        // Scansione a blocchi di 500: dopo 1000 istanze esaminate resta un terzo blocco.
        service.setReferenceSearchLimits(TOTAL, 1000, 1);
        assertThatThrownBy(this::find).isInstanceOf(ReferenceSearchLimitException.class)
                .hasMessage(ReferenceSearchLimitException.TOO_MANY_CANDIDATES);
        // Con criteri la scansione legge solo le istanze che li soddisfano.
        assertThat(find(new SearchFilter("data.name", EQ, AND, "n3"))).isEqualTo(expected(i -> i % 10 == 3));
    }

    @Test
    void unavailableEntitiesAndInvalidCriteriaFailExplicitly() {
        assertThatThrownBy(() -> service.findReferenceTargetIds("Altro", List.of(), database, USER))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> find(new SearchFilter("data.city.title", CONTAINS, AND, "stale")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> find(new SearchFilter("data.code", CONTAINS, AND, "1")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
