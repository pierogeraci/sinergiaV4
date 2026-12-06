package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.query.Query;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pure unit tests for SearchCriteriaMapper – no Spring context, no Docker, no Testcontainers.
 * Covers:
 *   - coerceDate: ISO-8601 strings → java.util.Date for GT/GTE/LT/LTE; EQ/NE pass through unchanged.
 *   - AND-only, OR-only, OR_GROUPED-only, AND+OR, AND+OR_GROUPED, AND+OR+OR_GROUPED combinations.
 *   - OTHER_ITEMS pattern (IN + AND).
 *   - Text search (CONTAINS + OR_GROUPED).
 *   - Date range (GTE + LTE + AND) simulating TODAY/YESTERDAY/LASTWEEK frontend presets.
 *   - Empty / null criteria.
 */
class SearchCriteriaMapperTest {

    private SearchCriteriaMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new SearchCriteriaMapper();
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private SearchFilter and(String field, SearchOperationType op, Object value) {
        return new SearchFilter(field, op, SearchLogicalCondition.AND, value);
    }

    private SearchFilter or(String field, SearchOperationType op, Object value) {
        return new SearchFilter(field, op, SearchLogicalCondition.OR, value);
    }

    private SearchFilter orGrouped(String field, SearchOperationType op, Object value) {
        return new SearchFilter(field, op, SearchLogicalCondition.OR_GROUPED, value);
    }

    private Document queryDoc(List<SearchFilter> filters) {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setFilters(filters);
        Query q = mapper.domainObj2OutputObject(criteria);
        return q.getQueryObject();
    }

    // -----------------------------------------------------------------------
    // Empty / null
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("null SearchCriteria → empty query")
    void nullCriteria_producesEmptyQuery() {
        Query q = mapper.domainObj2OutputObject(null);
        assertThat(q.getQueryObject()).isEmpty();
    }

    @Test
    @DisplayName("empty filter list → empty query")
    void emptyFilters_producesEmptyQuery() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setFilters(List.of());
        Query q = mapper.domainObj2OutputObject(criteria);
        assertThat(q.getQueryObject()).isEmpty();
    }

    // -----------------------------------------------------------------------
    // AND-only
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("single AND filter → field added directly to query")
    void singleAndFilter_addedDirectly() {
        Document doc = queryDoc(List.of(and("assignee", SearchOperationType.EQ, "user1")));
        assertThat(doc).containsKey("assignee");
        assertThat(doc).doesNotContainKey("$and");
        assertThat(doc).doesNotContainKey("$or");
    }

    @Test
    @DisplayName("multiple AND filters → $and operator")
    void multipleAndFilters_producesAndOperator() {
        Document doc = queryDoc(List.of(
                and("assignee", SearchOperationType.EQ, "user1"),
                and("status",   SearchOperationType.EQ, "OPEN")
        ));
        assertThat(doc).containsKey("$and");
        assertThat(doc).doesNotContainKey("$or");
    }

    // -----------------------------------------------------------------------
    // OR-only (legacy union)
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("single OR filter → $or operator (legacy: always wrapped)")
    void singleOrFilter_producesOrOperator() {
        Document doc = queryDoc(List.of(or("title", SearchOperationType.CONTAINS, "report")));
        assertThat(doc).containsKey("$or");
    }

    @Test
    @DisplayName("multiple OR filters → single $or with all alternatives")
    void multipleOrFilters_produceSingleOrBlock() {
        Document doc = queryDoc(List.of(
                or("title",       SearchOperationType.CONTAINS, "report"),
                or("description", SearchOperationType.CONTAINS, "report")
        ));
        assertThat(doc).containsKey("$or");
        assertThat(doc).doesNotContainKey("$and");
    }

    // -----------------------------------------------------------------------
    // AND + OR (legacy union semantics: andBlock ∪ orBlock → outer $or)
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("AND + OR → outer $or unioning both blocks (legacy semantics)")
    void andPlusOr_legacyUnion() {
        Document doc = queryDoc(List.of(
                and("status", SearchOperationType.EQ, "OPEN"),
                or("title",   SearchOperationType.CONTAINS, "invoice")
        ));
        // The outer wrapper must be $or (union)
        assertThat(doc).containsKey("$or");
    }

    // -----------------------------------------------------------------------
    // OR_GROUPED – must be combined in $and with the rest
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("OR_GROUPED only → produces $or (the group itself)")
    void orGroupedOnly_producesOrBlock() {
        Document doc = queryDoc(List.of(
                orGrouped("title",       SearchOperationType.CONTAINS, "report"),
                orGrouped("description", SearchOperationType.CONTAINS, "report")
        ));
        assertThat(doc).containsKey("$or");
        assertThat(doc).doesNotContainKey("$and");
    }

    @Test
    @DisplayName("AND + OR_GROUPED → $and combining the two blocks")
    void andPlusOrGrouped_producesAndBlock() {
        Document doc = queryDoc(List.of(
                and("endDate",    SearchOperationType.EQ,       null),
                orGrouped("title",       SearchOperationType.CONTAINS, "report"),
                orGrouped("description", SearchOperationType.CONTAINS, "report")
        ));
        // outer must be $and (OR_GROUPED is a mandatory constraint)
        assertThat(doc).containsKey("$and");
    }

    @Test
    @DisplayName("AND + OR + OR_GROUPED → all three blocks combined correctly")
    void andPlusOrPlusOrGrouped_allCombined() {
        Document doc = queryDoc(List.of(
                and("status",     SearchOperationType.EQ,       "OPEN"),
                or("tag",         SearchOperationType.EQ,       "urgent"),
                orGrouped("title",       SearchOperationType.CONTAINS, "budget"),
                orGrouped("description", SearchOperationType.CONTAINS, "budget")
        ));
        // $and wraps (legacyBlock, orGroupedBlock)
        assertThat(doc).containsKey("$and");
    }

    // -----------------------------------------------------------------------
    // OTHER_ITEMS pattern: IN + AND
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("OTHER_ITEMS: assignee IN [team] → IN stays in AND, not spread as OR")
    void otherItems_inAndCombination() {
        List<String> teamIds = List.of("user1", "user2", "user3");
        Document doc = queryDoc(List.of(
                SearchFilter.searchFilterOtherItems(teamIds)
        ));
        // ASSIGNEE constant = "taskSummary.actualOwner"
        // Single AND filter: added directly with $in operator
        assertThat(doc).containsKey("taskSummary.actualOwner");
        Document assigneeDoc = doc.get("taskSummary.actualOwner", Document.class);
        assertThat(assigneeDoc).containsKey("$in");
    }

    @Test
    @DisplayName("OTHER_ITEMS + text search → IN in AND, text in OR_GROUPED, combined with $and")
    void otherItemsPlusTextSearch_combinedCorrectly() {
        List<String> teamIds = List.of("user1", "user2");
        List<SearchFilter> filters = new java.util.ArrayList<>();
        filters.add(SearchFilter.searchFilterOtherItems(teamIds));
        filters.addAll(SearchFilter.searchFilterSinergiaGeneralSearch(
                List.of("title", "description"), "budget"));

        Document doc = queryDoc(filters);
        // IN + AND gives andBlock; OR_GROUPED gives orGroupedBlock → outer $and
        assertThat(doc).containsKey("$and");
    }

    // -----------------------------------------------------------------------
    // Text search: CONTAINS + OR_GROUPED (sinergiaGeneralSearch pattern)
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("sinergiaGeneralSearch filters → all CONTAINS in OR_GROUPED")
    void generalSearch_containsOrGrouped() {
        List<SearchFilter> filters = SearchFilter.searchFilterSinergiaGeneralSearch(
                List.of("title", "description", "notes"), "quarterly");
        Document doc = queryDoc(filters);
        // Only OR_GROUPED → single $or block
        assertThat(doc).containsKey("$or");
        assertThat(doc).doesNotContainKey("$and");
        List<?> orList = doc.getList("$or", Document.class);
        assertThat(orList).hasSize(3);
    }

    // -----------------------------------------------------------------------
    // coerceDate: ISO-8601 → java.util.Date for range operators
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("coerceDate – GTE with ISO-8601 string → value becomes java.util.Date in query")
    void coerceDateGte_isoString_becomesDate() {
        String isoDate = "2026-08-17T00:00:00.000Z";
        Document doc = queryDoc(List.of(and("creationDate", SearchOperationType.GTE, isoDate)));
        Document creationDateDoc = doc.get("creationDate", Document.class);
        assertThat(creationDateDoc).containsKey("$gte");
        assertThat(creationDateDoc.get("$gte")).isInstanceOf(Date.class);
    }

    @Test
    @DisplayName("coerceDate – GT with ISO-8601 string → value becomes java.util.Date in query")
    void coerceDateGt_isoString_becomesDate() {
        String isoDate = "2026-01-01T00:00:00.000Z";
        Document doc = queryDoc(List.of(and("modificationDate", SearchOperationType.GT, isoDate)));
        Document field = doc.get("modificationDate", Document.class);
        assertThat(field).containsKey("$gt");
        assertThat(field.get("$gt")).isInstanceOf(Date.class);
    }

    @Test
    @DisplayName("coerceDate – LT with ISO-8601 string → value becomes java.util.Date in query")
    void coerceDateLt_isoString_becomesDate() {
        String isoDate = "2026-08-18T00:00:00.000Z";
        Document doc = queryDoc(List.of(and("creationDate", SearchOperationType.LT, isoDate)));
        Document field = doc.get("creationDate", Document.class);
        assertThat(field).containsKey("$lt");
        assertThat(field.get("$lt")).isInstanceOf(Date.class);
    }

    @Test
    @DisplayName("coerceDate – LTE with ISO-8601 string → value becomes java.util.Date in query")
    void coerceDateLte_isoString_becomesDate() {
        String isoDate = "2026-08-17T23:59:59.999Z";
        Document doc = queryDoc(List.of(and("creationDate", SearchOperationType.LTE, isoDate)));
        Document field = doc.get("creationDate", Document.class);
        assertThat(field).containsKey("$lte");
        assertThat(field.get("$lte")).isInstanceOf(Date.class);
    }

    @Test
    @DisplayName("coerceDate – EQ with ISO-8601 string → value stays String (not converted)")
    void coerceDateEq_isoString_staysString() {
        String isoDate = "2026-08-17T00:00:00.000Z";
        Document doc = queryDoc(List.of(and("creationDate", SearchOperationType.EQ, isoDate)));
        // EQ → Criteria.is() → stored under the field name directly
        assertThat(doc.get("creationDate")).isInstanceOf(String.class);
        assertThat(doc.get("creationDate")).isEqualTo(isoDate);
    }

    @Test
    @DisplayName("coerceDate – NE with ISO-8601 string → value stays String (not converted)")
    void coerceDateNe_isoString_staysString() {
        String isoDate = "2026-08-17T00:00:00.000Z";
        Document doc = queryDoc(List.of(and("creationDate", SearchOperationType.NE, isoDate)));
        Document field = doc.get("creationDate", Document.class);
        assertThat(field).containsKey("$ne");
        assertThat(field.get("$ne")).isInstanceOf(String.class);
    }

    @Test
    @DisplayName("coerceDate – GTE with non-ISO string → value stays String (no conversion)")
    void coerceDateGte_nonIsoString_staysString() {
        String plainString = "not-a-date";
        Document doc = queryDoc(List.of(and("someField", SearchOperationType.GTE, plainString)));
        Document field = doc.get("someField", Document.class);
        assertThat(field).containsKey("$gte");
        assertThat(field.get("$gte")).isInstanceOf(String.class);
    }

    @Test
    @DisplayName("coerceDate – GTE with ISO date-only (no time) → stays String (pattern requires full datetime)")
    void coerceDateGte_dateOnlyString_staysString() {
        String dateOnly = "2026-08-17"; // no time component
        Document doc = queryDoc(List.of(and("creationDate", SearchOperationType.GTE, dateOnly)));
        Document field = doc.get("creationDate", Document.class);
        assertThat(field.get("$gte")).isInstanceOf(String.class);
    }

    // -----------------------------------------------------------------------
    // Date range scenarios simulating TODAY / YESTERDAY / LASTWEEK presets
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("TODAY preset: single GTE(startOfToday) filter → Date in query")
    void todayPreset_singleGte() {
        // Simulate what the frontend sends for TODAY: GTE startOfDay(0)
        String startOfToday = java.time.LocalDate.now()
                .atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toString()
                .replaceAll("Z$", ".000Z");
        // The service sends as ISO string with Z suffix (toISOString())
        // We use OffsetDateTime format directly
        String iso = java.time.OffsetDateTime.now()
                .toLocalDate().atStartOfDay().atOffset(java.time.ZoneOffset.UTC)
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"));

        Document doc = queryDoc(List.of(and("creationDate", SearchOperationType.GTE, iso)));
        Document field = doc.get("creationDate", Document.class);
        assertThat(field.get("$gte")).isInstanceOf(Date.class);
    }

    @Test
    @DisplayName("YESTERDAY preset: GTE(startOfYesterday) + LT(startOfToday) → both become Date")
    void yesterdayPreset_gteAndLt() {
        String startOfToday     = isoStartOfDay(0);
        String startOfYesterday = isoStartOfDay(1);

        Document doc = queryDoc(List.of(
                and("creationDate", SearchOperationType.GTE, startOfYesterday),
                and("creationDate", SearchOperationType.LT,  startOfToday)
        ));
        // Two AND filters → $and
        assertThat(doc).containsKey("$and");
        List<Document> andList = doc.getList("$and", Document.class);
        // Each sub-doc must carry a Date value
        for (Document sub : andList) {
            Document dateSub = sub.get("creationDate", Document.class);
            assertThat(dateSub).isNotNull();
            Object val = dateSub.containsKey("$gte") ? dateSub.get("$gte") : dateSub.get("$lt");
            assertThat(val).isInstanceOf(Date.class);
        }
    }

    @Test
    @DisplayName("LASTWEEK preset: single GTE(startOf7DaysAgo) → Date in query")
    void lastWeekPreset_singleGte() {
        String startOf7DaysAgo = isoStartOfDay(7);
        Document doc = queryDoc(List.of(and("creationDate", SearchOperationType.GTE, startOf7DaysAgo)));
        Document field = doc.get("creationDate", Document.class);
        assertThat(field.get("$gte")).isInstanceOf(Date.class);
    }

    @Test
    @DisplayName("custom date range: GTE + LTE on creationDate → both become Date")
    void customDateRange_gteAndLte() {
        String from = "2026-03-29T00:00:00.000Z"; // DST boundary in Europe
        String to   = "2026-03-30T23:59:59.999Z";

        Document doc = queryDoc(List.of(
                and("creationDate", SearchOperationType.GTE, from),
                and("creationDate", SearchOperationType.LTE, to)
        ));
        assertThat(doc).containsKey("$and");
        List<Document> andList = doc.getList("$and", Document.class);
        for (Document sub : andList) {
            Document dateSub = sub.get("creationDate", Document.class);
            Object val = dateSub.containsKey("$gte") ? dateSub.get("$gte") : dateSub.get("$lte");
            assertThat(val).isInstanceOf(Date.class);
        }
    }

    @Test
    @DisplayName("DST boundary (spring-forward): date straddling 2026-03-29 02:00 Europe/Rome → coerced correctly")
    void dstBoundarySpringForward_dateCoercedCorrectly() {
        // 2026-03-29 is the DST spring-forward day in Europe (clocks advance 1 hour).
        // Using UTC ISO strings avoids any ambiguity: the mapper must parse these correctly.
        String beforeDst = "2026-03-29T00:00:00.000Z";
        String afterDst  = "2026-03-30T00:00:00.000Z";

        Document doc = queryDoc(List.of(
                and("creationDate", SearchOperationType.GTE, beforeDst),
                and("creationDate", SearchOperationType.LTE, afterDst)
        ));
        List<Document> andList = doc.getList("$and", Document.class);
        for (Document sub : andList) {
            Document dateSub = sub.get("creationDate", Document.class);
            assertThat(dateSub).isNotNull();
            Object val = dateSub.containsKey("$gte") ? dateSub.get("$gte") : dateSub.get("$lte");
            assertThat(val).isInstanceOf(Date.class);
        }
    }

    // -----------------------------------------------------------------------
    // IN and NIN operators
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("IN with Collection → $in in query")
    void inOperator_withCollection() {
        Document doc = queryDoc(List.of(
                and("status", SearchOperationType.IN, List.of("OPEN", "IN_PROGRESS"))
        ));
        Document field = doc.get("status", Document.class);
        assertThat(field).containsKey("$in");
    }

    @Test
    @DisplayName("NIN with Collection → $nin in query")
    void ninOperator_withCollection() {
        Document doc = queryDoc(List.of(
                and("status", SearchOperationType.NIN, List.of("CLOSED", "DELETED"))
        ));
        Document field = doc.get("status", Document.class);
        assertThat(field).containsKey("$nin");
    }

    // -----------------------------------------------------------------------
    // CONTAINS operator
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("CONTAINS with String → regex in query")
    void containsOperator_producesRegex() {
        Document doc = queryDoc(List.of(and("title", SearchOperationType.CONTAINS, "invoice")));
        // Spring Data stores regex as Pattern → check the field exists
        assertThat(doc).containsKey("title");
    }

    @Test
    @DisplayName("CONTAINS with non-String → throws IllegalArgumentException")
    void containsOperator_nonString_throwsException() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setFilters(List.of(and("title", SearchOperationType.CONTAINS, 42)));
        assertThatThrownBy(() -> mapper.domainObj2OutputObject(criteria))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("CONTAINS");
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /** Returns the ISO-8601 UTC string for the start of the day {@code daysAgo} days ago,
     *  mirroring the frontend's {@code startOfDayAgo(days)} implementation. */
    private static String isoStartOfDay(int daysAgo) {
        java.time.LocalDate date = java.time.LocalDate.now().minusDays(daysAgo);
        return date.atStartOfDay(java.time.ZoneOffset.UTC)
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"));
    }

    @Test
    @DisplayName("Contenuto cartella: padre principale OPPURE collegamento, non aggirabile da un OR del chiamante")
    void folderMembership_isMandatoryOrGroup() {
        org.bson.types.ObjectId folder = new org.bson.types.ObjectId();
        SearchCriteria criteria = new SearchCriteria();
        criteria.setFilters(List.of(
                and("endDate", SearchOperationType.EQ, null),
                or("data.titolo", SearchOperationType.EQ, "x")));
        criteria.setLookupRestrictions(List.of(
                it.csa.sinergia.engine.domain.model.search.LookupFilterExpression.group(true, List.of(
                        it.csa.sinergia.engine.domain.model.search.LookupFilterExpression.leaf(new SearchFilter(
                                "sinergiaParentId", SearchOperationType.EQ, SearchLogicalCondition.AND_MANDATORY, folder)),
                        it.csa.sinergia.engine.domain.model.search.LookupFilterExpression.leaf(new SearchFilter(
                                "sinergiaLinkedFolderIds", SearchOperationType.EQ, SearchLogicalCondition.AND_MANDATORY, folder))))));

        Document doc = mapper.domainObj2OutputObject(criteria).getQueryObject();

        @SuppressWarnings("unchecked")
        List<Document> and = (List<Document>) doc.get("$and");
        assertThat(and).hasSize(2);
        @SuppressWarnings("unchecked")
        List<Document> membership = (List<Document>) and.get(1).get("$or");
        assertThat(membership).containsExactly(
                new Document("sinergiaParentId", folder),
                new Document("sinergiaLinkedFolderIds", folder));
    }
}
