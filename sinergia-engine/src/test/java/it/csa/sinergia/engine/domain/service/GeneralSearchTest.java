package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;
import it.csa.sinergia.engine.domain.model.search.LookupFilterExpression;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GeneralSearchTest {

    @Test
    void splitsTextIntoDistinctTermsKeepingQuotedPhrases() {
        assertThat(GeneralSearch.terms("  rossi  Mario ROSSI \"via roma\" ")).containsExactly("rossi", "Mario", "via roma");
        assertThat(GeneralSearch.terms("\"aperta")).containsExactly("aperta");
        assertThat(GeneralSearch.terms("   ")).isEmpty();
        assertThat(GeneralSearch.terms("a b c d e f g h i j k l")).hasSize(GeneralSearch.MAX_TERMS);
    }

    @Test
    void usesNestedPathsForGroupsAndSkipsNonSearchableBooleanAndInvalidNames() {
        List<String> paths = GeneralSearch.fields(entity()).stream().map(GeneralSearch.SearchField::path).toList();

        assertThat(paths).containsExactly("oggetto", "importo", "scadenza",
                "cliente.title", "cliente.repr.it", "cliente.repr.en", "title",
                "indirizzi.citta", "indirizzi.contatto.title", "indirizzi.contatto.repr.it", "indirizzi.contatto.repr.en");
        // La visibilità si decide sulla proprietà, non sul percorso.
        assertThat(GeneralSearch.fields(entity()).stream().map(f -> f.label().visibilityKey()).distinct())
                .containsExactly("oggetto", "importo", "scadenza", "cliente", "title", "citta", "contatto");
    }

    @Test
    void comparesNumbersAndDatesOnlyWithTermsThatCanBeOne() {
        List<GeneralSearch.SearchField> fields = GeneralSearch.fields(entity());

        assertThat(operations(GeneralSearch.fieldAlternatives(fields, "rossi")))
                .containsOnly(SearchOperationType.CONTAINS);
        List<LookupFilterExpression> number = GeneralSearch.fieldAlternatives(fields, "1.500,50");
        assertThat(number).anySatisfy(e -> {
            assertThat(e.filter().getFieldName()).isEqualTo("data.importo");
            assertThat(e.filter().getOperationType()).isEqualTo(SearchOperationType.SCALAR_CONTAINS);
            assertThat(e.filter().getValue()).isEqualTo("1.500.50");
        });
        assertThat(operations(number)).doesNotContain(SearchOperationType.DATE_CONTAINS);
        assertThat(GeneralSearch.fieldAlternatives(fields, "14/10/2026")).anySatisfy(e -> {
            assertThat(e.filter().getFieldName()).isEqualTo("data.scadenza");
            assertThat(e.filter().getOperationType()).isEqualTo(SearchOperationType.DATE_CONTAINS);
        });
        assertThat(operations(GeneralSearch.fieldAlternatives(fields, "2026")))
                .contains(SearchOperationType.SCALAR_CONTAINS, SearchOperationType.DATE_CONTAINS);
    }

    private static List<SearchOperationType> operations(List<LookupFilterExpression> expressions) {
        return expressions.stream().map(e -> e.filter().getOperationType()).toList();
    }

    private static SinergiaEntity entity() {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setProperties(new ArrayList<>(List.of(
                property("oggetto", SinergiaProperty.ZoonPropertyType.STRING, true),
                property("importo", SinergiaProperty.ZoonPropertyType.DOUBLE, true),
                property("scadenza", SinergiaProperty.ZoonPropertyType.DATE, true),
                property("cliente", SinergiaProperty.ZoonPropertyType.WEAKREFERENCE, true),
                property("attivo", SinergiaProperty.ZoonPropertyType.BOOLEAN, true),
                property("nascosto", SinergiaProperty.ZoonPropertyType.STRING, false),
                property("$bad.name", SinergiaProperty.ZoonPropertyType.STRING, true))));
        SinergiaStructuredProperty group = new SinergiaStructuredProperty();
        group.setName("indirizzi");
        group.setProperties(new ArrayList<>(List.of(
                property("citta", SinergiaProperty.ZoonPropertyType.STRING, true),
                property("contatto", SinergiaProperty.ZoonPropertyType.WEAKREFERENCE, true))));
        entity.setStructuredProperties(new ArrayList<>(List.of(group)));
        return entity;
    }

    private static SinergiaProperty property(String name, SinergiaProperty.ZoonPropertyType type, boolean searchable) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(name);
        property.setType(type);
        property.setSearchable(searchable);
        return property;
    }
}
