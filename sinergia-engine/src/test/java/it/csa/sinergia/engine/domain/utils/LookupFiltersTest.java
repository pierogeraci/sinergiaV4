package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.search.*;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class LookupFiltersTest {
    private Map<String, Object> client(String field, String op, Object value) {
        return Map.of("rsqlPF", field, "operator", op, "rsqlSF", value, "type", "base");
    }

    @Test
    void preservesNestedBooleanGroupsAndMandatoryScope() {
        var expression = LookupFilters.parse(List.of(
                List.of(client("status", "==", "active"), "OR", client("count", "=gt=", 5)),
                "AND", client("enabled", "==", true)));
        SearchCriteria criteria = new SearchCriteria();
        criteria.setFilters(List.of(new SearchFilter("data.entityName", SearchOperationType.EQ,
                SearchLogicalCondition.AND_MANDATORY, "allowed")));
        criteria.setLookupRestrictions(List.of(expression,
                LookupFilters.configured("[{\"fieldName\":\"data.region\",\"operationType\":\"EQ\",\"value\":\"IT\"}]")));
        var query = new SearchCriteriaMapper().domainObj2OutputObject(criteria).getQueryObject();
        assertEquals("{\"$and\": [{\"data.entityName\": \"allowed\"}, {\"$and\": [{\"$or\": [{\"data.status\": \"active\"}, {\"data.count\": {\"$gt\": 5}}]}, {\"data.enabled\": true}]}, {\"data.region\": \"IT\"}]}",
                query.toJson());
    }

    @Test
    void typedFiltersSupportOrAndScalarTypes() {
        var expression = LookupFilters.configured("[{\"fieldName\":\"data.count\",\"operationType\":\"GTE\",\"value\":2},"
                + "{\"fieldName\":\"data.enabled\",\"operationType\":\"EQ\",\"logicalCondition\":\"OR\",\"value\":false}]");
        assertTrue(expression.or());
        assertEquals(2, expression.children().size());
        assertEquals(SearchOperationType.IN, LookupFilters.parse(List.of(client("code", "==", List.of("A", "B"))))
                .children().get(0).filter().getOperationType());
    }

    @Test
    void rejectsMalformedAndUnsafeFilters() {
        List<Object> invalid = List.of("not-an-array", List.of("OR"),
                List.of(client("$where", "==", "x")), List.of(client("x", "=unknown=", 1)),
                List.of(client("x", "=*=", 1)), List.of(client("x", "=in=", "A")),
                List.of(client("x", "==", Map.of("$ne", 1))), List.of(List.of()),
                List.of(client("x", "==", 1), "AND"),
                List.of(Map.of("fieldName", "x", "operationType", "EQ")));
        for (Object input : invalid) assertThrows(IllegalArgumentException.class, () -> LookupFilters.parse(input));
        assertThrows(IllegalArgumentException.class, () -> LookupFilters.configured("broken-json"));
        assertThrows(IllegalArgumentException.class, () -> LookupFilters.parse(null));
    }

    @Test
    void containsIsLiteralNotExecutableRegexAndEmptyTopLevelIsAllowed() {
        var expression = LookupFilters.parse(List.of(client("name", "=*=", ".*")));
        SearchCriteria criteria = new SearchCriteria();
        criteria.setLookupRestrictions(List.of(expression, LookupFilters.parse(List.of())));
        assertTrue(new SearchCriteriaMapper().domainObj2OutputObject(criteria).getQueryObject().toJson().contains("\\\\Q.*\\\\E"));
    }

    @Test
    void totalBudgetCannotBeBypassedWithSmallNestedGroupsOrLargeInLists() {
        var group = Collections.nCopies(90, client("x", "==", 1));
        assertThrows(IllegalArgumentException.class, () ->
                LookupFilters.parse(Collections.nCopies(6, group)));
        assertThrows(IllegalArgumentException.class, () ->
                LookupFilters.parse(List.of(client("x", "=in=", Collections.nCopies(1001, "A")))));
        var first = LookupFilters.parse(List.of(client("x", "=in=", Collections.nCopies(600, "A"))));
        var second = LookupFilters.parse(List.of(client("y", "=in=", Collections.nCopies(600, "B"))));
        assertThrows(IllegalArgumentException.class, () -> LookupFilters.validateCombined(List.of(first, second)));
        LookupFilters.validateCombined(List.of(first, LookupFilters.parse(List.of())));
    }
}
