package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class FolderInsertSearchTest {
    static SinergiaProperty property(String name, SinergiaProperty.ZoonPropertyType type, boolean searchable) {
        SinergiaProperty p = mock(SinergiaProperty.class);
        when(p.getPropertyName()).thenReturn(name);
        when(p.getType()).thenReturn(type);
        when(p.isSearchable()).thenReturn(searchable);
        return p;
    }

    @Test
    void onlyConfiguredSearchableFieldsAndReferenceRepresentationAreIncluded() {
        SinergiaEntity e = new SinergiaEntity();
        e.setProperties(new ArrayList<>(List.of(property("subject", SinergiaProperty.ZoonPropertyType.STRING, true),
                property("number", SinergiaProperty.ZoonPropertyType.LONG, true),
                property("amount", SinergiaProperty.ZoonPropertyType.DOUBLE, true),
                property("date", SinergiaProperty.ZoonPropertyType.DATE, true),
                property("sender", SinergiaProperty.ZoonPropertyType.WEAKREFERENCE, true),
                property("secret", SinergiaProperty.ZoonPropertyType.STRING, false))));
        SinergiaStructuredProperty structured = new SinergiaStructuredProperty();
        structured.setProperties(List.of(property("nested.code", SinergiaProperty.ZoonPropertyType.LONG, true)));
        e.setStructuredProperties(new ArrayList<>(List.of(structured)));
        List<SearchFilter> filters = FolderInsertSearch.filters(e, "12,5");
        assertThat(filters).allMatch(f -> f.getLogicalCondition() == SearchLogicalCondition.OR_GROUPED);
        assertThat(filters).anyMatch(f -> f.getFieldName().equals("data.number")
                && f.getOperationType() == SearchOperationType.SCALAR_CONTAINS && f.getValue().equals("12.5"));
        assertThat(filters).anyMatch(f -> f.getFieldName().equals("data.date")
                && f.getOperationType() == SearchOperationType.DATE_CONTAINS);
        assertThat(filters).extracting(SearchFilter::getFieldName)
                .contains("data.title", "data.subject", "data.sender.title", "data.sender.repr.it",
                        "data.sender.itemId", "data.nested.code")
                .doesNotContain("data.secret", "data.sender.secret", "data.sender.value");
    }

    @Test
    void missingPropertyListsStillRequireTitleMatch() {
        assertThat(FolderInsertSearch.filters(new SinergiaEntity(), "missing"))
                .singleElement().satisfies(f -> assertThat(f.getFieldName()).isEqualTo("data.title"));
    }
}
