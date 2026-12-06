package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchSortDirection;
import it.csa.sinergia.engine.domain.model.search.SearchSortOrder;
import it.csa.sinergia.engine.domain.model.search.SearchType;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantMongoDatabaseFactory;
import it.csa.sinergia.engine.infrastructure.mapper.*;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.csa.sinergia.engine.domain.utils.ItemCollaborators;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.*;

import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.*;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.*;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.FIELD_ZOON_ANCESTORS;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.VIRTUAL_FIELD_REFERENCE_SEARCH;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Ricerca inversa su Mongo reale, senza dati applicativi: pratiche che referenziano istanze
 * visibili della destinazione. Opt-in con -Dsinergia.count.mongoUri=mongodb://127.0.0.1:PORT;
 * crea e cancella solo database casuali.
 */
@EnabledIfSystemProperty(named = "sinergia.count.mongoUri", matches = ".+")
class ReferenceReverseSearchMongoTest {
    private static final String TARGET = "Soggetto";
    private static final String SOURCE = "Pratica";
    private static final int SUBJECTS = 10;
    private static final int PRATICHE = 60;
    private static final Map<String, Object> USER = Map.of(
            CURRENT_USER, "tester", CURRENT_PROFILE, "profile-1", CURRENT_GROUP, "group-1");
    /** Versioni storiche referenziate dalle definizioni: risolte per nome. */
    private static final ObjectId TARGET_OLD = new ObjectId();
    private static final ObjectId ROOT_OLD = new ObjectId();
    private static final ObjectId OFFICE_OLD = new ObjectId();
    private MongoClient client;
    private String database;
    private MongoTemplate template;
    private ItemService service;
    private SinergiaPolicy allow;
    private SinergiaPolicy deny;
    private final List<String> subjects = new ArrayList<>();
    /** Per ogni pratica: soggetti referenziati tramite percorsi validi. */
    private java.util.function.Consumer<String> stubTenant;
    private final Map<String, Set<Integer>> references = new LinkedHashMap<>();
    private final Map<String, Boolean> praticaVisible = new HashMap<>();
    private final Map<String, String> praticaText = new HashMap<>();

    private static SinergiaProperty property(String name, SinergiaProperty.ZoonPropertyType type) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(name);
        property.setType(type);
        property.setSearchable(true);
        return property;
    }

    private static SinergiaProperty reference(String name, ObjectId target, boolean descendants) {
        SinergiaProperty property = property(name, SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        Reference reference = new Reference();
        reference.setId(target);
        reference.setIncludeDescendants(descendants);
        property.setEntityReferenceList(new ArrayList<>(List.of(reference)));
        return property;
    }

    private static SinergiaEntity entity(String name, List<SinergiaPolicy> policies, List<SinergiaPermission> permissions,
                                         SinergiaProperty... properties) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(name);
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        entity.setPolicies(new ArrayList<>(policies));
        entity.setPermissions(new ArrayList<>(permissions));
        entity.setStructuredProperties(new ArrayList<>());
        entity.setContents(new ArrayList<>());
        entity.setProperties(new ArrayList<>(List.of(properties)));
        return entity;
    }

    private static SinergiaEntity named(String name) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(name);
        return entity;
    }

    @BeforeEach
    void setup() {
        database = "refreverse_test_" + UUID.randomUUID().toString().replace("-", "");
        client = MongoClients.create(System.getProperty("sinergia.count.mongoUri"));
        template = new MongoTemplate(new TenantMongoDatabaseFactory(client, database));
        MongoDbAdapter<ItemDocument> adapter =
                new MongoDbAdapter<>(template, new SearchCriteriaMapper(), new SearchCriteriaPageableMapper());
        allow = new SinergiaPolicy();
        allow.setId(new ObjectId());
        allow.setName("allowed");
        deny = new SinergiaPolicy();
        deny.setId(new ObjectId());
        deny.setName("denied");
        SinergiaPermission full = new SinergiaPermission();
        full.setId(new ObjectId());
        full.setName("full");
        full.setReadableComponent(List.of(new Component(null, null, false, true, false, "name", null, null, null)));

        SinergiaEntity target = entity(TARGET, List.of(allow, deny), List.of(full),
                property("name", SinergiaProperty.ZoonPropertyType.STRING));
        target.setParentId(ROOT_OLD);
        SinergiaEntity root = entity("Persona", List.of(), List.of());
        SinergiaProperty flatCopy = reference("soggetto", TARGET_OLD, false);
        flatCopy.setStructuredId(new ObjectId());
        SinergiaEntity source = entity(SOURCE, List.of(allow, deny), List.of(),
                property("oggetto", SinergiaProperty.ZoonPropertyType.STRING),
                reference("cliente", TARGET_OLD, false),
                reference("ufficio", OFFICE_OLD, false),
                reference("referente", ROOT_OLD, true),
                flatCopy);
        SinergiaStructuredProperty rows = new SinergiaStructuredProperty();
        rows.setName("righe");
        rows.setProperties(new ArrayList<>(List.of(reference("soggetto", TARGET_OLD, false))));
        source.setStructuredProperties(new ArrayList<>(List.of(rows)));

        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        SinergiaPolicyUseCase policies = mock(SinergiaPolicyUseCase.class);
        stubTenant = db -> {
        when(entities.findByNameLastVersion(TARGET, db)).thenReturn(target);
        when(entities.findByNameLastVersion(SOURCE, db)).thenReturn(source);
        when(entities.findByNameLastVersion("Persona", db)).thenReturn(root);
        when(entities.findByIdNotDeleted(TARGET_OLD, db)).thenReturn(named(TARGET));
        when(entities.findByIdNotDeleted(ROOT_OLD, db)).thenReturn(named("Persona"));
        when(entities.findByIdNotDeleted(OFFICE_OLD, db)).thenReturn(named("Ufficio"));
        when(policies.getAceListFromPolicyList(anyList(), eq(USER), eq(db))).thenAnswer(call ->
                call.<List<SinergiaPolicy>>getArgument(0).contains(allow) ? List.of(new SinergiaAce()) : List.of());
        when(policies.getJobListFromPolicyList(anyList(), eq(USER), eq(db))).thenAnswer(call ->
                call.<List<SinergiaPolicy>>getArgument(0).stream().map(p -> {
                    SinergiaJob job = new SinergiaJob();
                    job.setJobName(p.getName());
                    return job;
                }).toList());
        when(policies.resolveJobsAgainstEntityDefinition(anyList(), any())).thenAnswer(call -> call.getArgument(0));
        when(policies.getPermissionListFromJobList(anyList())).thenAnswer(call ->
                call.<List<SinergiaJob>>getArgument(0).stream().anyMatch(j -> "allowed".equals(j.getJobName()))
                        ? List.of(full) : List.of());
        };
        stubTenant.accept(database);
        service = spy(new ItemService(entities, adapter, mock(RuleUseCase.class),
                mock(SinergiaSDKUseCase.class), new ItemDocumentMapper(), mock(ProfileManagementInterface.class),
                mock(RoleManagementInterface.class), mock(SinergiaApplicationRoleUseCase.class),
                mock(GroupManagementInterface.class), mock(UserManagementInterface.class), policies,
                mock(SinergiaPropertyUseCase.class)));
        doReturn(List.of(new LinkedHashMap<>(Map.of("key", TARGET))))
                .when(service).getReferenceSearchEntitiesForProfile(USER, database);
        doReturn(List.of(new LinkedHashMap<>(Map.of("key", SOURCE)), new LinkedHashMap<>(Map.of("key", TARGET))))
                .when(service).getAllCustomEntitiesForProfile(USER, database);
        seed();
    }

    @AfterEach
    void cleanup() {
        if (client != null) {
            client.getDatabase(database).drop();
            client.close();
        }
    }

    private static Document workflow(SinergiaPolicy policy) {
        return new Document("taskId", 1L).append("processInstanceId", 1L).append("zoonWorkflowNode",
                new Document("policyId", policy.getId()).append("policyName", policy.getName()));
    }

    /** Soggetti 0-6 visibili; 7-8 negati dal workflow; 9 ritirato. */
    private static boolean subjectVisible(int s) {
        return s <= 6;
    }

    private Document ref(int s, String staleTitle) {
        return new Document("itemId", subjects.get(s)).append("entityName", TARGET).append("title", staleTitle);
    }

    private void seed() {
        List<Document> rows = new ArrayList<>();
        for (int s = 0; s < SUBJECTS; s++) {
            ObjectId id = new ObjectId();
            subjects.add(id.toHexString());
            Document doc = new Document("_id", id).append("data",
                    new Document("entityName", TARGET).append("name", "s" + s));
            if (s == 7 || s == 8) doc.append("taskSummary", workflow(deny));
            if (s == 9) doc.append("endDate", new Date());
            rows.add(doc);
        }
        template.getCollection(TARGET + "Instances").insertMany(rows);
        rows = new ArrayList<>();
        for (int i = 0; i < PRATICHE; i++) {
            ObjectId id = new ObjectId();
            int a = i % SUBJECTS;
            int b = (i * 3 + 1) % SUBJECTS;
            Document data = new Document("entityName", SOURCE).append("oggetto", i % 2 == 0 ? "alpha" : "beta");
            Set<Integer> valid = new TreeSet<>();
            // Il titolo copiato nel riferimento è sempre di un altro soggetto: non deve contare.
            switch (i % 6) {
                case 0 -> { data.append("cliente", ref(a, "s" + b)); valid.add(a); }
                case 1 -> { data.append("cliente", List.of(ref(a, "x"), ref(b, "x"))); valid.add(a); valid.add(b); }
                case 2 -> {
                    data.append("righe", List.of(new Document("soggetto", ref(a, "x")),
                            new Document("soggetto", List.of(ref(b, "x")))));
                    valid.add(a); valid.add(b);
                }
                // Campo verso un'altra entità e copia piatta obsoleta: mai percorsi validi.
                case 3 -> data.append("ufficio", ref(a, "x")).append("soggetto", ref(b, "x"));
                case 4 -> { data.append("referente", List.of(ref(a, "x"))); valid.add(a); }
                // Più campi verso lo stesso soggetto: una sola riga nei risultati.
                default -> {
                    data.append("cliente", ref(a, "x")).append("referente", ref(a, "x"));
                    valid.add(a);
                }
            }
            Document doc = new Document("_id", id).append("data", data);
            boolean visible = i % 7 != 3;
            if (!visible) doc.append("taskSummary", workflow(deny));
            if (i % 13 == 12) {
                doc.append("endDate", new Date());
                visible = false;
            }
            rows.add(doc);
            references.put(id.toHexString(), valid);
            praticaVisible.put(id.toHexString(), visible);
            praticaText.put(id.toHexString(), (String) data.get("oggetto"));
        }
        Collections.reverse(rows);
        template.getCollection(SOURCE + "Instances").insertMany(rows);
    }

    private SearchFilter referenceFilter(Object criteria) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("entityName", TARGET);
        value.put("criteria", criteria);
        return new SearchFilter(VIRTUAL_FIELD_REFERENCE_SEARCH, EQ, AND, value);
    }

    private SearchCriteriaDTO request(String entity, int page, List<SearchFilter> filters) {
        SearchCriteriaDTO request = new SearchCriteriaDTO();
        request.setEntityList(new ArrayList<>(List.of(entity)));
        request.setSearchType(SearchType.NORMAL);
        request.setFilters(new ArrayList<>(filters));
        request.setPageNumber(page);
        request.setPageSize(7);
        request.setSortOrder(new SearchSortOrder("_id", SearchSortDirection.ASC));
        return request;
    }

    private List<String> searchAll(String entity, List<SearchFilter> filters) throws Exception {
        List<String> ids = new ArrayList<>();
        // Non fermarsi a una pagina corta: le pagine candidate sono paginate prima delle ACL.
        for (int page = 0; page <= PRATICHE / 7 + 1; page++) {
            for (ItemDTO dto : service.search(request(entity, page, filters), database, USER))
                ids.add(String.valueOf(dto.getData().get("itemId")));
        }
        return ids;
    }

    private long count(List<SearchFilter> filters) throws Exception {
        SearchCriteriaDTO request = request(SOURCE, 0, filters);
        request.setCountOnly(true);
        request.setCountScope(SearchCriteriaDTO.CountScope.SEARCH);
        return service.countSearchItemsByEntity(request, database, USER).get(SOURCE);
    }

    private Set<String> expected(Set<Integer> targets, String text) {
        Set<String> result = new HashSet<>();
        references.forEach((id, valid) -> {
            if (praticaVisible.get(id) && valid.stream().anyMatch(targets::contains)
                    && (text == null || text.equals(praticaText.get(id)))) result.add(id);
        });
        return result;
    }

    private void assertSearch(List<SearchFilter> filters, Set<String> expected) throws Exception {
        List<String> rows = searchAll(SOURCE, filters);
        assertThat(rows).doesNotHaveDuplicates();
        assertThat(new HashSet<>(rows)).isEqualTo(expected);
        assertThat(count(filters)).isEqualTo(expected.size());
    }

    @Test
    void emptyCriteriaMatchEveryVisibleTargetThroughDeclaredFieldsOnly() throws Exception {
        Set<String> expected = expected(Set.of(0, 1, 2, 3, 4, 5, 6), null);
        assertThat(expected).isNotEmpty();
        assertSearch(List.of(referenceFilter(List.of())), expected);
        assertSearch(List.of(referenceFilter(null)), expected);
    }

    @Test
    void criteriaSelectTargetsByTheirOwnFieldsAndHiddenTargetsNeverMatch() throws Exception {
        SearchFilter criterion = new SearchFilter("data.name", IN, AND, List.of("s1", "s2", "s7", "s9"));
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("fieldName", "data.name");
        raw.put("operationType", "IN");
        raw.put("value", List.of("s1", "s2", "s7", "s9"));
        Set<String> expected = expected(Set.of(1, 2), null);
        assertThat(expected).isNotEmpty();
        assertSearch(List.of(referenceFilter(List.of(raw))), expected);
        // Destinazioni solo negate o ritirate: nessun risultato, mai "nessun filtro".
        raw.put("value", List.of("s7", "s8", "s9"));
        assertSearch(List.of(referenceFilter(List.of(raw))), Set.of());
        assertThat(criterion.getFieldName()).isEqualTo("data.name");
    }

    @Test
    void otherFiltersStayIndependentAndLegacyOrCannotBypassTheReference() throws Exception {
        SearchFilter text = new SearchFilter(SearchType.ZOON_GENERAL_SEARCH.getCode(), CONTAINS, OR_GROUPED, "alpha");
        assertSearch(List.of(referenceFilter(List.of()), text), expected(Set.of(0, 1, 2, 3, 4, 5, 6), "alpha"));
        // Semantica legacy AND∪OR invariata (il ramo OR si unisce al blocco AND, es. endDate):
        // qualunque cosa riporti dentro, il vincolo di referenza resta obbligatorio.
        SearchFilter legacyOr = new SearchFilter("data.oggetto", EQ, OR, "beta");
        SearchFilter retired = new SearchFilter("endDate", NE, AND, null);
        List<SearchFilter> filters = List.of(legacyOr, retired, referenceFilter(List.of()));
        Set<String> referencing = new HashSet<>();
        references.forEach((id, valid) -> {
            if (valid.stream().anyMatch(s -> subjectVisible(s))) referencing.add(id);
        });
        List<String> rows = searchAll(SOURCE, filters);
        assertThat(rows).isNotEmpty().doesNotHaveDuplicates();
        assertThat(referencing).containsAll(rows);
        assertThat(rows).containsAll(expected(Set.of(0, 1, 2, 3, 4, 5, 6), "beta"));
        assertThat(count(filters)).isEqualTo(rows.size());
    }

    @Test
    void resultEntitiesWithoutFieldsTowardsTheTargetReturnNothing() throws Exception {
        assertThat(searchAll(TARGET, List.of(referenceFilter(List.of())))).isEmpty();
    }

    @Test
    void limitsRejectTheWholeRequestWithExplicitCodes() throws Exception {
        Set<String> all = expected(Set.of(0, 1, 2, 3, 4, 5, 6), null);
        // 7 destinazioni visibili, 3 percorsi verso la destinazione nella pratica = 21 valori.
        service.setReferenceSearchLimits(7, 1000, 21);
        assertSearch(List.of(referenceFilter(List.of())), all);
        service.setReferenceSearchLimits(6, 1000, 1000);
        assertThatThrownBy(() -> searchAll(SOURCE, List.of(referenceFilter(List.of()))))
                .isInstanceOf(ReferenceSearchLimitException.class).hasMessage(ReferenceSearchLimitException.TOO_MANY_TARGETS);
        assertThatThrownBy(() -> count(List.of(referenceFilter(List.of()))))
                .isInstanceOf(ReferenceSearchLimitException.class).hasMessage(ReferenceSearchLimitException.TOO_MANY_TARGETS);
        service.setReferenceSearchLimits(1000, 1000, 20);
        assertThatThrownBy(() -> searchAll(SOURCE, List.of(referenceFilter(List.of()))))
                .isInstanceOf(ReferenceSearchLimitException.class).hasMessage(ReferenceSearchLimitException.CONSTRAINT_TOO_LARGE);
        assertThatThrownBy(() -> count(List.of(referenceFilter(List.of()))))
                .isInstanceOf(ReferenceSearchLimitException.class).hasMessage(ReferenceSearchLimitException.CONSTRAINT_TOO_LARGE);
        // Con criteri più stretti la stessa richiesta rientra nei limiti.
        Map<String, Object> raw = new LinkedHashMap<>(Map.of("fieldName", "data.name", "operationType", "IN",
                "value", List.of("s1", "s2")));
        assertSearch(List.of(referenceFilter(List.of(raw))), expected(Set.of(1, 2), null));
        // Un'entità risultato senza percorsi verso la destinazione non genera vincoli da limitare.
        assertThat(searchAll(TARGET, List.of(referenceFilter(List.of())))).isEmpty();
    }

    private String pratica(int index) {
        return new ArrayList<>(references.keySet()).get(index);
    }

    private void setWorkflow(String collection, String id, SinergiaPolicy policy) {
        template.getCollection(collection + "Instances").updateOne(new Document("_id", new ObjectId(id)),
                new Document("$set", new Document("taskSummary", workflow(policy))));
    }

    private boolean retired(int index) {
        return index % 13 == 12;
    }

    @Test
    void rowsAndTotalsAgreeAcrossEmptyCandidatePagesWorkflowGroupsAndSharing() throws Exception {
        // Lungo tratto di pratiche negate consecutive: più pagine candidate interamente vuote.
        for (int i = 10; i <= 44; i++) {
            setWorkflow(SOURCE, pratica(i), deny);
            praticaVisible.put(pratica(i), false);
        }
        // Condivise con il profilo dentro il tratto negato: la 20 referenzia soggetti visibili,
        // la 21 nessuno (non deve entrare né nelle righe né nel totale).
        assertThat(references.get(pratica(20))).isNotEmpty().allMatch(ReferenceReverseSearchMongoTest::subjectVisible);
        assertThat(references.get(pratica(21))).isEmpty();
        for (int i : List.of(20, 21)) {
            template.getCollection(SOURCE + "Instances").updateOne(new Document("_id", new ObjectId(pratica(i))),
                    new Document("$set", new Document("data." + ItemCollaborators.PROPERTY_COLLABORATORS,
                            List.of(new Document(ItemCollaborators.FIELD_PROFILE_ID, "profile-1")
                                    .append(ItemCollaborators.FIELD_PERMISSION, ItemCollaborators.READ)))));
            praticaVisible.put(pratica(i), true);
        }
        // Pratiche in workflow con policy concessa: visibili tramite un gruppo di visibilità diverso.
        for (int i = 46; i <= 52; i++) {
            setWorkflow(SOURCE, pratica(i), allow);
            praticaVisible.put(pratica(i), !retired(i));
        }
        List<SearchFilter> filters = List.of(referenceFilter(List.of()));
        Set<String> expected = expected(Set.of(0, 1, 2, 3, 4, 5, 6), null);
        assertThat(expected).contains(pratica(20)).doesNotContain(pratica(21));

        List<List<String>> pages = new ArrayList<>();
        for (int page = 0; page <= PRATICHE / 7 + 1; page++) {
            List<String> rows = new ArrayList<>();
            for (ItemDTO dto : service.search(request(SOURCE, page, filters), database, USER))
                rows.add(String.valueOf(dto.getData().get("itemId")));
            pages.add(rows);
        }
        int firstEmpty = -1;
        int lastFilled = -1;
        for (int page = 0; page < pages.size(); page++) {
            if (pages.get(page).isEmpty() && firstEmpty < 0) firstEmpty = page;
            if (!pages.get(page).isEmpty()) lastFilled = page;
        }
        // Una pagina vuota non è la fine: solo il totale autorizzato lo dice.
        assertThat(firstEmpty).isGreaterThanOrEqualTo(0).isLessThan(lastFilled);
        List<String> rows = pages.stream().flatMap(List::stream).toList();
        assertThat(rows).doesNotHaveDuplicates();
        assertThat(new HashSet<>(rows)).isEqualTo(expected);
        assertThat(count(filters)).isEqualTo(expected.size());

        // Con criteri e testo libero vale la stessa uguaglianza.
        Map<String, Object> raw = new LinkedHashMap<>(Map.of("fieldName", "data.name", "operationType", "IN",
                "value", List.of("s0", "s1", "s2")));
        SearchFilter text = new SearchFilter(SearchType.ZOON_GENERAL_SEARCH.getCode(), CONTAINS, OR_GROUPED, "alpha");
        assertSearch(List.of(referenceFilter(List.of(raw)), text), expected(Set.of(0, 1, 2), "alpha"));
    }

    @Test
    void everyRequestRevalidatesTargetsAndResults() throws Exception {
        List<SearchFilter> filters = List.of(referenceFilter(List.of()));
        Set<String> before = expected(Set.of(0, 1, 2, 3, 4, 5, 6), null);
        List<ItemDTO> firstPage = service.search(request(SOURCE, 0, filters), database, USER);
        assertThat(firstPage).isNotEmpty();
        assertThat(count(filters)).isEqualTo(before.size());

        // Fra una richiesta e l'altra l'utente perde l'accesso a quattro destinazioni: pagine
        // successive e totali le escludono subito, senza elenchi conservati dalla prima richiesta.
        for (int s = 0; s <= 3; s++) setWorkflow(TARGET, subjects.get(s), deny);
        Set<String> after = expected(Set.of(4, 5, 6), null);
        assertThat(after).isNotEmpty().hasSizeLessThan(before.size());
        assertSearch(filters, after);

        // Anche una pratica risultato negata dopo la prima richiesta sparisce da righe e totale.
        String lost = after.iterator().next();
        setWorkflow(SOURCE, lost, deny);
        praticaVisible.put(lost, false);
        Set<String> last = expected(Set.of(4, 5, 6), null);
        assertThat(last).hasSize(after.size() - 1);
        assertSearch(filters, last);

        // Accesso restituito alle destinazioni: tornano a contare.
        for (int s = 0; s <= 3; s++)
            template.getCollection(TARGET + "Instances").updateOne(new Document("_id", new ObjectId(subjects.get(s))),
                    new Document("$unset", new Document("taskSummary", "")));
        assertSearch(filters, expected(Set.of(0, 1, 2, 3, 4, 5, 6), null));
    }

    @Test
    void totalsPerEntityMatchRowsPerEntity() throws Exception {
        List<SearchFilter> filters = List.of(referenceFilter(List.of()));
        SearchCriteriaDTO request = request(SOURCE, 0, filters);
        request.setEntityList(new ArrayList<>(List.of(SOURCE, TARGET)));
        request.setCountOnly(true);
        request.setCountScope(SearchCriteriaDTO.CountScope.SEARCH);
        Map<String, Long> totals = service.countSearchItemsByEntity(request, database, USER);
        assertThat(totals).containsOnlyKeys(SOURCE, TARGET);
        assertThat(totals.get(SOURCE)).isEqualTo((long) searchAll(SOURCE, filters).size()).isPositive();
        assertThat(totals.get(TARGET)).isEqualTo((long) searchAll(TARGET, filters).size()).isZero();
    }

    @Test
    void invalidReferenceFiltersFailExplicitly() {
        Map<String, Object> outside = new LinkedHashMap<>(Map.of("entityName", "Ufficio"));
        Map<String, Object> unknownKey = new LinkedHashMap<>(Map.of("entityName", TARGET, "ids", List.of()));
        Map<String, Object> badCriterion = new LinkedHashMap<>(Map.of("entityName", TARGET,
                "criteria", List.of(Map.of("fieldName", "data.name", "operationType", "REGEX", "value", "x"))));
        Map<String, Object> hiddenPath = new LinkedHashMap<>(Map.of("entityName", TARGET,
                "criteria", List.of(Map.of("fieldName", "data.cliente.title", "operationType", "EQ", "value", "x"))));
        for (Object value : List.of(outside, unknownKey, badCriterion, hiddenPath, "Soggetto"))
            assertThatThrownBy(() -> service.search(request(SOURCE, 0,
                    List.of(new SearchFilter(VIRTUAL_FIELD_REFERENCE_SEARCH, EQ, AND, value))), database, USER))
                    .as(String.valueOf(value)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search(request(SOURCE, 0,
                List.of(referenceFilter(List.of()), referenceFilter(List.of()))), database, USER))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void referenceCombinesWithMandatoryFolderConstraintAndWorkflowState() throws Exception {
        ObjectId folder = new ObjectId();
        Set<String> inFolder = new HashSet<>();
        for (int i = 0; i < PRATICHE; i += 5) {
            template.getCollection(SOURCE + "Instances").updateOne(new Document("_id", new ObjectId(pratica(i))),
                    new Document("$set", new Document(FIELD_ZOON_ANCESTORS, List.of(folder))));
            inFolder.add(pratica(i));
        }
        // Stesso vincolo obbligatorio sugli antenati che l'ambito cartelle aggiunge dopo la sua validazione.
        SearchFilter scope = new SearchFilter(FIELD_ZOON_ANCESTORS, IN, AND_MANDATORY, List.of(folder));
        Set<String> expected = new HashSet<>(expected(Set.of(0, 1, 2, 3, 4, 5, 6), null));
        expected.retainAll(inFolder);
        assertThat(expected).isNotEmpty().hasSizeLessThan(expected(Set.of(0, 1, 2, 3, 4, 5, 6), null).size());
        assertSearch(List.of(referenceFilter(List.of()), scope), expected);
        // Cartella senza pratiche che referenziano: zero risultati, non "nessun filtro".
        SearchFilter other = new SearchFilter(FIELD_ZOON_ANCESTORS, IN, AND_MANDATORY, List.of(new ObjectId()));
        assertSearch(List.of(referenceFilter(List.of()), other), Set.of());

        // Stato del workflow: pratiche con policy concessa, alcune concluse.
        Set<String> completed = new HashSet<>();
        for (int i = 46; i <= 52; i++) {
            setWorkflow(SOURCE, pratica(i), allow);
            praticaVisible.put(pratica(i), !retired(i));
            if (i <= 49) {
                template.getCollection(SOURCE + "Instances").updateOne(new Document("_id", new ObjectId(pratica(i))),
                        new Document("$set", new Document("taskSummary.status", "Completed")));
                completed.add(pratica(i));
            }
        }
        Set<String> all = expected(Set.of(0, 1, 2, 3, 4, 5, 6), null);
        Set<String> done = new HashSet<>(all);
        done.retainAll(completed);
        Set<String> open = new HashSet<>(all);
        open.removeAll(completed);
        assertThat(done).isNotEmpty();
        SearchFilter closed = new SearchFilter("taskSummary.status", IN, AND_MANDATORY, List.of("Completed", "Aborted"));
        SearchFilter notClosed = new SearchFilter("taskSummary.status", NIN, AND_MANDATORY, List.of("Completed", "Aborted"));
        assertSearch(List.of(referenceFilter(List.of()), closed), done);
        assertSearch(List.of(referenceFilter(List.of()), notClosed), open);
    }

    @Test
    void anotherTenantNeverSeesTargetsOrResultsOfThisOne() throws Exception {
        String other = database + "_other";
        try {
            // Altro tenant: stesse pratiche, ma nessuna destinazione. Gli id sono identici a quelli
            // del primo: nulla di ciò che è stato risolto nel primo tenant può valere nel secondo.
            List<Document> rows = new ArrayList<>();
            template.getCollection(SOURCE + "Instances").find().forEach(rows::add);
            stubTenant.accept(other);
            doReturn(List.of(new LinkedHashMap<>(Map.of("key", TARGET)))).when(service)
                    .getReferenceSearchEntitiesForProfile(USER, other);
            doReturn(List.of(new LinkedHashMap<>(Map.of("key", SOURCE)), new LinkedHashMap<>(Map.of("key", TARGET))))
                    .when(service).getAllCustomEntitiesForProfile(USER, other);
            client.getDatabase(other).getCollection(SOURCE + "Instances").insertMany(rows);
            List<SearchFilter> filters = List.of(referenceFilter(List.of()));
            assertThat(searchAll(SOURCE, filters)).isNotEmpty();
            // Il tenant è l'argomento esplicito della richiesta: stesse pratiche, nessuna destinazione.
            for (int page = 0; page <= PRATICHE / 7 + 1; page++)
                assertThat(service.search(request(SOURCE, page, filters), other, USER)).isEmpty();
            SearchCriteriaDTO counting = request(SOURCE, 0, filters);
            counting.setCountOnly(true);
            counting.setCountScope(SearchCriteriaDTO.CountScope.SEARCH);
            assertThat(service.countSearchItemsByEntity(counting, other, USER).get(SOURCE)).isZero();
            // Tornati al primo tenant nulla è cambiato: nessuna risoluzione conservata fra richieste.
            assertSearch(filters, expected(Set.of(0, 1, 2, 3, 4, 5, 6), null));
        } finally {
            client.getDatabase(other).drop();
        }
    }
}
