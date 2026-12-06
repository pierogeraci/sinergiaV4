package it.csa.sinergia.engine.infrastructure.persistence;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.domain.model.search.*;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@Component
@Slf4j
class PaginatedSearchTest extends TestContainersManagerLight {

    private static final String DATABASE_NAME = "testdb";
    private static final String COLLECTION_NAME = "testCollection";

    @Autowired
    private MongoDbAdapter<TaskDocument> mongoDbAdapter;

    @BeforeEach
    void setUp() {

        for (int i = 0; i < 30; i++) {
            TaskDocument doc = new TaskDocument();
            doc.setJbpmId((long) i);
            doc.setName("Task " + i);
            doc.setSubject("Subject " + i);
            doc.setDescription("Description " + i);
            doc.setStatus(i % 2 == 0 ? "New" : "In Progress");
            doc.setPriority(i % 5);
            doc.setSkippable(i % 2 == 0);
            doc.setActualOwner("user" + (i % 3));
            doc.setActivationTime(Date.from(Instant.now()));
            doc.setExpirationTime(Date.from(Instant.now().plusSeconds(60 * i)));
            doc.setProcessInstanceId(100L + i);
            doc.setProcessId("process-" + i);
            doc.setContainerId("container-" + i);
            doc.setParentId("parent-" + i);
            doc.setCorrelationKey("correlation-key-" + i);
            doc.setProcessType((long) (i % 2));
            doc.setCreationDate(Date.from(Instant.now()));
            doc.setCreationUser("user" + (i % 3));
            doc.setTenantId("tenant-" + i);

            mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        }
    }

    @AfterEach
    void clearCollection() {
        mongoDbAdapter.dropCollection(DATABASE_NAME, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Ricerca paginata: IllegalArgumentException for blank database name")
    void testPagedSearch_withBlankDatabaseNameShouldReturnIllegalArgumentException() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Nessun filtro
        criteria.setFilters(Collections.emptyList());

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.search(criteria, "", COLLECTION_NAME, TaskDocument.class);
        });
    }

    @Test
    @DisplayName("Ricerca paginata: IllegalArgumentException for blank collection name")
    void testPagedSearch_withBlankCollectionNameShouldReturnIllegalArgumentException() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Nessun filtro
        criteria.setFilters(Collections.emptyList());

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));


        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.search(criteria, DATABASE_NAME, "", TaskDocument.class);
        });

    }

    @Test
    @DisplayName("Ricerca paginata: prima pagina di 10 elementi ordinata per jbpmId asc")
    void testPagedSearch_firstPage() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Nessun filtro
        criteria.setFilters(Collections.emptyList());

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        assertThat(results.getItems()).hasSize(10);
        assertThat(results.getPageNumber()).isZero();
        assertThat(results.getPageSize()).isEqualTo(10);
        assertThat(results.getTotalElements()).isEqualTo(30);
        assertThat(results.getTotalPages()).isEqualTo(3);

        List<Long> jbpmIds = results.getItems().stream().map(TaskDocument::getJbpmId).toList();
        assertThat(jbpmIds).containsExactlyElementsOf(IntStream.range(0, 10).mapToObj(Long::valueOf).toList());
    }

    @Test
    @DisplayName("Ricerca paginata: seconda pagina di 10 elementi ordinata per jbpmId asc")
    void testPagedSearch_secondPage() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(1);
        criteria.setPageSize(10);

        // Nessun filtro
        criteria.setFilters(Collections.emptyList());

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        assertThat(results.getItems()).hasSize(10);
        assertThat(results.getPageNumber()).isEqualTo(1);
        assertThat(results.getPageSize()).isEqualTo(10);
        assertThat(results.getTotalElements()).isEqualTo(30);
        assertThat(results.getTotalPages()).isEqualTo(3);

        List<Long> jbpmIds = results.getItems().stream().map(TaskDocument::getJbpmId).toList();
        assertThat(jbpmIds).containsExactlyElementsOf(IntStream.range(10, 20).mapToObj(Long::valueOf).toList());
    }

    @Test
    @DisplayName("Ricerca paginata: prima pagina di 5 elementi ordinata per jbpmId desc")
    void testPagedSearch_firstPageDesc() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(5);

        // Nessun filtro
        criteria.setFilters(Collections.emptyList());

        // Ordinamento per jbpmId decrescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.DESC));

        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        assertThat(results.getItems()).hasSize(5);
        assertThat(results.getPageNumber()).isZero();
        assertThat(results.getPageSize()).isEqualTo(5);
        assertThat(results.getTotalElements()).isEqualTo(30);
        assertThat(results.getTotalPages()).isEqualTo(6);

        List<Long> jbpmIds = results.getItems().stream().map(TaskDocument::getJbpmId).toList();
        List<Long> targetList = new ArrayList<>(IntStream.rangeClosed(25, 29).mapToObj(Long::valueOf).toList());
        Collections.reverse(targetList);
        assertThat(jbpmIds).containsExactlyElementsOf(targetList);
    }

    @Test
    @DisplayName("Ricerca paginata: ultima pagina con una paginazione di 7 elementi ordinata per jbpmId asc")
    void testPagedSearch_lastPage() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(4);
        criteria.setPageSize(7);

        // Nessun filtro
        criteria.setFilters(Collections.emptyList());

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        assertThat(results.getItems()).hasSize(2);
        assertThat(results.getTotalPages()).isEqualTo(5);

        List<Long> jbpmIds = results.getItems().stream().map(TaskDocument::getJbpmId).toList();
        assertThat(jbpmIds).containsExactlyElementsOf(IntStream.range(28, 30).mapToObj(Long::valueOf).toList());
    }

    @Test
    @DisplayName("Ricerca filtrata: solo status 'New' e ordinamento desc per priority")
    void testFilteredSearch() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Filtro per status 'New'
        criteria.setFilters(List.of(new SearchFilter("status", SearchOperationType.EQ, SearchLogicalCondition.AND, "New")));

        // Ordinamento per priority decrescente
        criteria.setSortOrder(new SearchSortOrder("priority", SearchSortDirection.DESC));

        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        assertThat(results.getPageNumber()).isZero();
        assertThat(results.getPageSize()).isEqualTo(10);
        assertThat(results.getTotalElements()).isEqualTo(15); // 15 tasks with status 'New'

        List<Integer> priorities = results.getItems().stream().map(TaskDocument::getPriority).toList();
        List<Integer> sortedPriorities = new ArrayList<>(priorities);
        sortedPriorities.sort(Comparator.reverseOrder());
        assertThat(priorities).isEqualTo(sortedPriorities); // sorted desc
    }

    @Test
    @DisplayName("Ricerca filtrata multipla: status 'In Progress' e priority >= 2")
    void testMultipleFilteredSearch() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Filtro per status 'In Progress' e priority >= 2
        criteria.setFilters(List.of(
                new SearchFilter("status", SearchOperationType.EQ, SearchLogicalCondition.AND, "In Progress"),
                new SearchFilter("priority", SearchOperationType.GTE, SearchLogicalCondition.AND, 2)
        ));

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        List<TaskDocument> expected = IntStream.range(0, 30)
                .filter(i -> i % 2 == 1 && (i % 5) >= 2)
                .mapToObj(i -> new TaskDocument()).toList();


        assertThat(results.getTotalElements()).isEqualTo(expected.size());
        assertThat(results.getItems().stream().allMatch(doc -> doc.getStatus().equals("In Progress"))).isTrue();
        assertThat(results.getItems().stream().allMatch(doc -> doc.getPriority() >= 2)).isTrue();
    }

    @Test
    @DisplayName(("Ricerca filtrata: scadenza > now + 20 minuti"))
    void testFilteredSearchExpirationTime() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Filtro per expirationTime > now + 20 minuti
        Date now = Date.from(Instant.now());
        Date futureDate = Date.from(now.toInstant().plusSeconds(20 * 60));
        criteria.setFilters(List.of(new SearchFilter("expirationTime", SearchOperationType.GT, SearchLogicalCondition.AND, futureDate)));

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        assertThat(results.getItems()).hasSize(9);
        assertThat(results.getItems()).allMatch(doc -> doc.getExpirationTime().after(futureDate));
    }

    @Test
    @DisplayName("Ricerca filtrata: scadenza tra due date")
    void testFilteredSearchExpirationTimeBetween() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Filtro per expirationTime tra due date
        Date now = Date.from(Instant.now());
        Date futureDate = Date.from(now.toInstant().plusSeconds(5 * 60));
        Date futureDate2 = Date.from(now.toInstant().plusSeconds(10 * 60));
        criteria.setFilters(List.of(new SearchFilter("expirationTime", SearchOperationType.GTE, SearchLogicalCondition.AND, futureDate),
                new SearchFilter("expirationTime", SearchOperationType.LTE, SearchLogicalCondition.AND, futureDate2)));

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        assertThat(results.getItems()).hasSize(5);
        assertThat(results.getItems()).allMatch(doc -> doc.getExpirationTime().after(futureDate) && doc.getExpirationTime().before(futureDate2));
    }

    @Test
    @DisplayName("Ricerca filtrata: scadenza <= now + 10 minuti order by expirationDate desc")
    void testFilteredSearchExpirationTimeLessThanEqual() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Filtro per expirationTime <= now + 10 minuti
        Date now = Date.from(Instant.now());
        Date futureDate = Date.from(now.toInstant().plusSeconds(10 * 60));
        criteria.setFilters(List.of(new SearchFilter("expirationTime", SearchOperationType.LTE, SearchLogicalCondition.AND, futureDate)));

        // Ordinamento per expirationTime decrescente
        criteria.setSortOrder(new SearchSortOrder("expirationTime", SearchSortDirection.DESC));

        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        assertThat(results.getItems()).hasSize(10); // Assuming there are 10 tasks with expirationTime <= now + 10 minutes
        assertThat(results.getItems().stream().allMatch(doc -> doc.getExpirationTime().before(futureDate) || doc.getExpirationTime().equals(futureDate))).isTrue();
        for (int i = 0; i < results.getItems().size() - 1; i++) {
            assertThat(results.getItems().get(i).getExpirationTime()).isAfterOrEqualTo(results.getItems().get(i + 1).getExpirationTime());
        }
    }

    @Test
    @DisplayName("Ricerca filtrata: ricerca per tenantId")
    void testFilteredSearchByTenantId() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Filtro per tenantId
        criteria.setFilters(List.of(new SearchFilter("tenantId", SearchOperationType.EQ, SearchLogicalCondition.AND, "tenant-4")));

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        assertThat(results.getItems()).hasSize(1); // Assuming there are 10 tasks with tenantId "tenant-1"
        assertThat(results.getItems().stream().allMatch(doc -> doc.getTenantId().equals("tenant-4"))).isTrue();
    }

    @Test
    @DisplayName("Ricerca con nome del db null")
    void testSearchWithNullDatabaseName() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Nessun filtro
        criteria.setFilters(Collections.emptyList());

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.search(criteria, null, COLLECTION_NAME, TaskDocument.class);
        });
    }

    @Test
    @DisplayName("Ricerca con nome della collection null")
    void testSearchWithNullCollectionName() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Nessun filtro
        criteria.setFilters(Collections.emptyList());

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.search(criteria, DATABASE_NAME, null, TaskDocument.class);
        });
    }

    @Test
    @DisplayName("Ricerca con nome del db blank")
    void testSearchWithBlankDatabaseName() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Nessun filtro
        criteria.setFilters(Collections.emptyList());

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.search(criteria, "", COLLECTION_NAME, TaskDocument.class);
        });
    }

    @Test
    @DisplayName("Ricerca con nome della collection blank")
    void testSearchWithBlankCollectionName() {

        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Nessun filtro
        criteria.setFilters(Collections.emptyList());

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.search(criteria, DATABASE_NAME, "", TaskDocument.class);        });

    }

    @Test
    void mongoDbAdapterSearch_excludesLogicallyDeleted() {
        // 1) Preparo due documenti con lo stesso jbpmId, uno rimarrà attivo, l'altro verrà "logically deleted"
        TaskDocument active = new TaskDocument();
        active.setJbpmId(999L);
        active.setName("SearchTest");
        active.setCreationDate(Date.from(Instant.now()));
        active.setCreationUser("tester");
        TaskDocument savedActive = mongoDbAdapter.save(active, DATABASE_NAME, COLLECTION_NAME);

        TaskDocument toDelete = new TaskDocument();
        toDelete.setJbpmId(999L);
        toDelete.setName("SearchTest");
        toDelete.setCreationDate(Date.from(Instant.now()));
        toDelete.setCreationUser("tester");
        TaskDocument savedToDelete = mongoDbAdapter.save(toDelete, DATABASE_NAME, COLLECTION_NAME);

        // 2) Cancello logicamente il secondo
        mongoDbAdapter.logicalDelete(savedToDelete.getId(), DATABASE_NAME, COLLECTION_NAME, "tester");


        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNumber(0);
        criteria.setPageSize(10);

        // Filtro per tenantId
        criteria.setFilters(List.of(new SearchFilter("jbpmId", SearchOperationType.EQ, SearchLogicalCondition.AND, 999L)));

        // Ordinamento per jbpmId crescente
        criteria.setSortOrder(new SearchSortOrder("jbpmId", SearchSortDirection.ASC));



        // 4) Eseguo la ricerca
        SearchResults<TaskDocument> results = mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TaskDocument.class);

        // 5) Verifico che venga restituito solo il documento non cancellato
        assertThat(results.getItems())
                .hasSize(1)
                .extracting(TaskDocument::getId)
                .containsExactly(savedActive.getId());

        assertThat(results.getTotalElements()).isEqualTo(1);
        assertThat(results.getTotalPages()).isEqualTo(1);
        assertThat(results.getPageSize()).isEqualTo(10);
        assertThat(results.getPageNumber()).isEqualTo(0);
    }

}
