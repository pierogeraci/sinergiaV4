package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyType;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND;
import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND_MANDATORY;
import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.OR;
import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.OR_GROUPED;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Validazione dei criteri sull'entità destinazione della ricerca per referenza. */
class ReferenceTargetCriteriaTest {

    private static SinergiaProperty property(String name, ZoonPropertyType type, boolean searchable) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(name);
        property.setType(type);
        property.setSearchable(searchable);
        return property;
    }

    private static SinergiaEntity entity() {
        SinergiaProperty password = property("pin", ZoonPropertyType.STRING, true);
        password.setWidget(SinergiaProperty.ZoonPropertyWidget.PASSWORD);
        SinergiaProperty flatCopy = property("street", ZoonPropertyType.STRING, true);
        flatCopy.setStructuredId(new ObjectId());
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName("Soggetto");
        entity.setProperties(new ArrayList<>(List.of(
                property("name", ZoonPropertyType.STRING, true),
                property("code", ZoonPropertyType.LONG, true),
                property("active", ZoonPropertyType.BOOLEAN, true),
                property("born", ZoonPropertyType.DATE, true),
                property("city", ZoonPropertyType.WEAKREFERENCE, true),
                property("internal", ZoonPropertyType.STRING, false),
                password, flatCopy)));
        return entity;
    }

    private static ReferenceTargetCriteria.Validated validate(SearchFilter... criteria) {
        return ReferenceTargetCriteria.validate(entity(), List.of(criteria));
    }

    @Test
    void noCriteriaMeansAnyAccessibleInstance() {
        assertThat(ReferenceTargetCriteria.validate(entity(), null).empty()).isTrue();
        assertThat(ReferenceTargetCriteria.validate(entity(), List.of()).empty()).isTrue();
    }

    @Test
    void acceptedCriteriaBecomeMandatoryConstraintsOnTheSameInstance() {
        String city = new ObjectId().toHexString();
        var validated = validate(
                new SearchFilter("data.name", CONTAINS, AND, "Ros"),
                new SearchFilter("data.code", GTE, null, 10),
                new SearchFilter("data.code", LT, AND_MANDATORY, 20.5),
                new SearchFilter("data.active", EQ, AND, true),
                new SearchFilter("data.born", LTE, AND, "2026-01-01T00:00:00.000Z"),
                new SearchFilter("data.city.itemId", IN, AND, List.of(city)));
        assertThat(validated.filters()).hasSize(6)
                .allSatisfy(f -> assertThat(f.getLogicalCondition()).isEqualTo(AND_MANDATORY));
        assertThat(validated.fieldNames()).containsExactlyInAnyOrder("name", "code", "active", "born", "city");
    }

    @Test
    void onlyCurrentSearchableTopLevelFieldsAreAllowed() {
        for (String field : List.of("data.unknown", "data.internal", "data.pin", "data.street", "name",
                "data.name.it", "data.$where", "data.city", "data.name.itemId", "taskSummary.status", "data.title"))
            assertThatThrownBy(() -> validate(new SearchFilter(field, EQ, AND, "x")))
                    .as(field).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void operatorsAndValuesAreCheckedByFieldType() {
        List<SearchFilter> invalid = List.of(
                new SearchFilter("data.name", CONTAINS, AND, " "),
                new SearchFilter("data.name", NE, AND, "x"),
                new SearchFilter("data.name", EQ, AND, null),
                new SearchFilter("data.name", IN, AND, List.of()),
                new SearchFilter("data.code", CONTAINS, AND, "1"),
                new SearchFilter("data.code", EQ, AND, "1"),
                new SearchFilter("data.active", EQ, AND, "true"),
                new SearchFilter("data.born", EQ, AND, "2026-01-01"),
                new SearchFilter("data.city.itemId", EQ, AND, "not-an-id"),
                new SearchFilter("data.city.itemId", CONTAINS, AND, new ObjectId().toHexString()),
                new SearchFilter("data.name", EQ, AND, java.util.Map.of("$ne", "x")));
        for (SearchFilter criterion : invalid)
            assertThatThrownBy(() -> validate(criterion)).as(criterion.toString())
                    .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void criteriaCannotBecomeAlternativesOrUnboundedLists() {
        assertThatThrownBy(() -> validate(new SearchFilter("data.name", EQ, OR, "x")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> validate(new SearchFilter("data.name", EQ, OR_GROUPED, "x")))
                .isInstanceOf(IllegalArgumentException.class);
        List<SearchFilter> tooMany = Collections.nCopies(ReferenceTargetCriteria.MAX_CRITERIA + 1,
                new SearchFilter("data.name", EQ, AND, "x"));
        assertThatThrownBy(() -> ReferenceTargetCriteria.validate(entity(), tooMany))
                .isInstanceOf(IllegalArgumentException.class);
        List<String> values = Collections.nCopies(ReferenceTargetCriteria.MAX_VALUES + 1, "x");
        assertThatThrownBy(() -> validate(new SearchFilter("data.name", IN, AND, values)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
